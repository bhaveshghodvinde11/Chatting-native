package com.abgstudios.chattingo;

import org.json.JSONObject;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.security.Signature;
import java.util.UUID;

/** Signed message/request envelope. The signaling server must treat its body as opaque. */
public final class PeerEnvelope {
    public static final int VERSION = 1;
    public final String messageId;
    public final String senderPeerId;
    public final String recipientPeerId;
    public final String type;
    public final String body;
    public final long createdAt;
    public final long expiresAt;
    public final String signature;

    private PeerEnvelope(String messageId, String senderPeerId, String recipientPeerId, String type,
                         String body, long createdAt, long expiresAt, String signature) {
        this.messageId = messageId;
        this.senderPeerId = senderPeerId;
        this.recipientPeerId = recipientPeerId;
        this.type = type;
        this.body = body;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.signature = signature;
    }

    public static PeerEnvelope create(String sender, String recipient, String type, String body,
                                      PeerIdentityManager identity, long now) throws Exception {
        String id = UUID.randomUUID().toString();
        long expiry = now + 10 * 60 * 1000L;
        PeerEnvelope unsigned = new PeerEnvelope(id, sender, recipient, type, body, now, expiry, "");
        String signature = Base64.encodeToString(identity.signUtf8(unsigned.canonical()), Base64.NO_WRAP);
        return new PeerEnvelope(id, sender, recipient, type, body, now, expiry, signature);
    }

    public String canonical() {
        return VERSION + "|" + safe(messageId) + "|" + safe(senderPeerId) + "|" + safe(recipientPeerId)
                + "|" + safe(type) + "|" + createdAt + "|" + expiresAt + "|" + safe(body);
    }

    public boolean isFresh(long now) {
        return createdAt <= now + 60_000L && expiresAt >= now && expiresAt > createdAt;
    }

    public boolean verify(PublicKey publicKey, long now) {
        if (publicKey == null || !isFresh(now) || signature == null || signature.isEmpty()) return false;
        try {
            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(publicKey);
            verifier.update(canonical().getBytes(StandardCharsets.UTF_8));
            return verifier.verify(Base64.decode(signature, Base64.DEFAULT));
        } catch (Exception ignored) {
            return false;
        }
    }

    public JSONObject toJson() throws Exception {
        JSONObject json = new JSONObject();
        json.put("version", VERSION);
        json.put("messageId", messageId);
        json.put("senderPeerId", senderPeerId);
        json.put("recipientPeerId", recipientPeerId);
        json.put("type", type);
        json.put("body", body);
        json.put("createdAt", createdAt);
        json.put("expiresAt", expiresAt);
        json.put("signature", signature);
        return json;
    }

    public static PeerEnvelope fromJson(JSONObject json) {
        if (json == null || json.optInt("version", -1) != VERSION) return null;
        return new PeerEnvelope(json.optString("messageId", ""), json.optString("senderPeerId", ""),
                json.optString("recipientPeerId", ""), json.optString("type", ""),
                json.optString("body", ""), json.optLong("createdAt", 0),
                json.optLong("expiresAt", 0), json.optString("signature", ""));
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
