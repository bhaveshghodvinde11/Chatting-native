package com.abgstudios.chattingo;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/** WSS-only signaling transport. It carries negotiation metadata, never chat storage. */
public final class SignalingClient {
    public interface Listener {
        void onConnected();
        void onSignal(JSONObject message);
        void onClosed(String reason);
        void onError(Throwable error);
    }

    private final OkHttpClient client = new OkHttpClient.Builder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build();
    private final Listener listener;
    private WebSocket socket;

    public SignalingClient(Listener listener) { this.listener = listener; }

    public synchronized void connect(String wssUrl, String peerId, String publicKeyFingerprint) {
        close();
        if (wssUrl == null || !wssUrl.startsWith("wss://")) {
            if (listener != null) listener.onError(new IllegalArgumentException("Signaling requires wss://"));
            return;
        }
        Request request = new Request.Builder().url(wssUrl).build();
        socket = client.newWebSocket(request, new WebSocketListener() {
            @Override public void onOpen(WebSocket webSocket, okhttp3.Response response) {
                try {
                    JSONObject hello = new JSONObject();
                    hello.put("op", "hello"); hello.put("peerId", peerId);
                    hello.put("publicKeyFingerprint", publicKeyFingerprint);
                    hello.put("protocolVersion", PeerEnvelope.VERSION);
                    webSocket.send(hello.toString());
                    if (listener != null) listener.onConnected();
                } catch (Exception e) { if (listener != null) listener.onError(e); }
            }
            @Override public void onMessage(WebSocket webSocket, String text) {
                try { if (listener != null) listener.onSignal(new JSONObject(text)); }
                catch (Exception e) { if (listener != null) listener.onError(e); }
            }
            @Override public void onMessage(WebSocket webSocket, ByteString bytes) { }
            @Override public void onClosed(WebSocket webSocket, int code, String reason) {
                if (listener != null) listener.onClosed(reason);
            }
            @Override public void onFailure(WebSocket webSocket, Throwable t, okhttp3.Response response) {
                if (listener != null) listener.onError(t);
            }
        });
    }

    public synchronized boolean send(JSONObject message) {
        return socket != null && socket.send(message.toString());
    }

    public synchronized void close() {
        if (socket != null) socket.close(1000, "client closing");
        socket = null;
    }
}
