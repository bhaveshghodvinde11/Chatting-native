package com.abgstudios.chattingo;

import android.content.Context;

import org.json.JSONObject;
import org.webrtc.AudioSource;
import org.webrtc.DataChannel;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.SessionDescription;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Native WebRTC data-channel transport. Signaling remains separate and untrusted.
 * No audio/video tracks are created; chat payloads travel over a reliable ordered channel.
 */
public final class WebRtcPeerTransport {
    public interface Listener {
        void onLocalDescription(SessionDescription description);
        void onLocalIceCandidate(IceCandidate candidate);
        void onEnvelope(PeerEnvelope envelope);
        void onState(PeerConnection.PeerConnectionState state);
        void onError(Throwable error);
    }

    private final PeerIdentityManager identity;
    private final LocalDataRepository repository;
    private final Listener listener;
    private PeerConnectionFactory factory;
    private PeerConnection connection;
    private DataChannel channel;
    private String remotePeerId;

    public WebRtcPeerTransport(Context context, PeerIdentityManager identity,
                               LocalDataRepository repository, Listener listener) {
        this.identity = identity;
        this.repository = repository;
        this.listener = listener;
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(
                context.getApplicationContext()).createInitializationOptions());
        factory = PeerConnectionFactory.builder().createPeerConnectionFactory();
    }

    public synchronized void createOffer(String remotePeerId) {
        this.remotePeerId = remotePeerId;
        createConnection();
        connection.createOffer(new SdpObserverAdapter() {
            @Override public void onCreateSuccess(SessionDescription description) {
                connection.setLocalDescription(new SdpObserverAdapter(), description);
                if (listener != null) listener.onLocalDescription(description);
            }
            @Override public void onCreateFailure(String error) { fail(new IllegalStateException(error)); }
        }, new MediaConstraints());
    }

    public synchronized void acceptOffer(String remotePeerId, SessionDescription offer) {
        this.remotePeerId = remotePeerId;
        createConnection();
        connection.setRemoteDescription(new SdpObserverAdapter() {
            @Override public void onSetSuccess() {
                connection.createAnswer(new SdpObserverAdapter() {
                    @Override public void onCreateSuccess(SessionDescription description) {
                        connection.setLocalDescription(new SdpObserverAdapter(), description);
                        if (listener != null) listener.onLocalDescription(description);
                    }
                    @Override public void onCreateFailure(String error) { fail(new IllegalStateException(error)); }
                }, new MediaConstraints());
            }
            @Override public void onSetFailure(String error) { fail(new IllegalStateException(error)); }
        }, offer);
    }

    public synchronized void acceptAnswer(SessionDescription answer) {
        if (connection != null) connection.setRemoteDescription(new SdpObserverAdapter(), answer);
    }

    public synchronized void addRemoteIceCandidate(IceCandidate candidate) {
        if (connection != null) connection.addIceCandidate(candidate);
    }

    public synchronized void send(String type, String body) {
        if (channel == null || channel.state() != DataChannel.State.OPEN || remotePeerId == null) {
            fail(new IllegalStateException("P2P data channel is not open"));
            return;
        }
        try {
            PeerEnvelope envelope = PeerEnvelope.create(identity.getPeerId(), remotePeerId, type, body,
                    identity, System.currentTimeMillis());
            byte[] bytes = envelope.toJson().toString().getBytes(StandardCharsets.UTF_8);
            channel.send(new DataChannel.Buffer(ByteBuffer.wrap(bytes), false));
            repository.appendMessage(new LocalDataRepository.Message(envelope.messageId, remotePeerId,
                    identity.getPeerId(), body, envelope.createdAt));
        } catch (Exception error) { fail(error); }
    }

    public synchronized void close() {
        if (channel != null) channel.dispose();
        if (connection != null) connection.dispose();
        channel = null; connection = null;
    }

    private void createConnection() {
        close();
        List<PeerConnection.IceServer> servers = new ArrayList<>();
        servers.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer());
        PeerConnection.RTCConfiguration config = new PeerConnection.RTCConfiguration(servers);
        config.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
        connection = factory.createPeerConnection(config, new PeerConnection.Observer() {
            @Override public void onSignalingChange(PeerConnection.SignalingState state) { }
            @Override public void onIceConnectionChange(PeerConnection.IceConnectionState state) { }
            @Override public void onIceConnectionReceivingChange(boolean receiving) { }
            @Override public void onIceGatheringChange(PeerConnection.IceGatheringState state) { }
            @Override public void onIceCandidate(IceCandidate candidate) { if (listener != null) listener.onLocalIceCandidate(candidate); }
            @Override public void onIceCandidatesRemoved(IceCandidate[] candidates) { }
            @Override public void onAddStream(org.webrtc.MediaStream stream) { }
            @Override public void onRemoveStream(org.webrtc.MediaStream stream) { }
            @Override public void onDataChannel(DataChannel dataChannel) { attachChannel(dataChannel); }
            @Override public void onRenegotiationNeeded() { }
            @Override public void onAddTrack(org.webrtc.RtpReceiver receiver, org.webrtc.MediaStream[] mediaStreams) { }
            @Override public void onConnectionChange(PeerConnection.PeerConnectionState state) { if (listener != null) listener.onState(state); }
        });
        if (connection == null) { fail(new IllegalStateException("Could not create WebRTC peer connection")); return; }
        attachChannel(connection.createDataChannel("chattingo", new DataChannel.Init()));
    }

    private void attachChannel(DataChannel dataChannel) {
        channel = dataChannel;
        channel.registerObserver(new DataChannel.Observer() {
            @Override public void onBufferedAmountChange(long previousAmount) { }
            @Override public void onStateChange() { }
            @Override public void onMessage(DataChannel.Buffer buffer) {
                try {
                    ByteBuffer data = buffer.data.slice();
                    byte[] bytes = new byte[data.remaining()]; data.get(bytes);
                    PeerEnvelope envelope = PeerEnvelope.fromJson(new JSONObject(new String(bytes, StandardCharsets.UTF_8)));
                    if (envelope == null || remotePeerId == null || !remotePeerId.equals(envelope.senderPeerId)
                            || !identity.getPeerId().equals(envelope.recipientPeerId)) return;
                    repository.appendMessage(new LocalDataRepository.Message(envelope.messageId,
                            envelope.senderPeerId, envelope.senderPeerId, envelope.body, envelope.createdAt));
                    if (listener != null) listener.onEnvelope(envelope);
                } catch (Exception error) { fail(error); }
            }
        });
    }

    private void fail(Throwable error) { if (listener != null) listener.onError(error); }

    private static class SdpObserverAdapter implements org.webrtc.SdpObserver {
        @Override public void onCreateSuccess(SessionDescription description) { }
        @Override public void onSetSuccess() { }
        @Override public void onCreateFailure(String error) { }
        @Override public void onSetFailure(String error) { }
    }
}
