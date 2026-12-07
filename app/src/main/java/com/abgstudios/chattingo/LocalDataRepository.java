package com.abgstudios.chattingo;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Local-first repository. It intentionally has no network/database dependency.
 * JSON snapshots are kept in app-private SharedPreferences and can later be
 * migrated to an encrypted SQLite/Room store without changing the UI contract.
 */
public final class LocalDataRepository {
    private static final String PREFS = "chattingo_local_repository_v1";
    private static final String PROFILE = "profile";
    private static final String REQUESTS = "friend_requests";
    private static final String MESSAGES_PREFIX = "messages_";

    private final SharedPreferences prefs;

    public LocalDataRepository(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public synchronized void saveProfile(Profile profile) {
        if (profile == null) return;
        JSONObject json = new JSONObject();
        try {
            json.put("peerId", safe(profile.peerId));
            json.put("username", safe(profile.username));
            json.put("age", safe(profile.age));
            json.put("avatar", safe(profile.avatar));
            json.put("gender", safe(profile.gender));
            json.put("matchGender", safe(profile.matchGender));
            json.put("matchMin", safe(profile.matchMin));
            json.put("matchMax", safe(profile.matchMax));
            json.put("bio", safe(profile.bio));
            json.put("interests", safe(profile.interests));
            json.put("updatedAt", System.currentTimeMillis());
            prefs.edit().putString(PROFILE, json.toString()).apply();
        } catch (Exception ignored) {
            // JSONObject.put should not fail for these scalar values; do not crash the UI.
        }
    }

    public synchronized Profile getProfile() {
        String raw = prefs.getString(PROFILE, null);
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            JSONObject json = new JSONObject(raw);
            return new Profile(
                    json.optString("peerId", ""),
                    json.optString("username", ""),
                    json.optString("age", ""),
                    json.optString("avatar", ""),
                    json.optString("gender", ""),
                    json.optString("matchGender", ""),
                    json.optString("matchMin", ""),
                    json.optString("matchMax", ""),
                    json.optString("bio", ""),
                    json.optString("interests", ""));
        } catch (Exception ignored) {
            return null;
        }
    }

    public synchronized void upsertFriendRequest(FriendRequest request) {
        if (request == null || request.peerId.trim().isEmpty()) return;
        List<FriendRequest> all = getFriendRequests();
        boolean replaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).peerId.equals(request.peerId)) {
                all.set(i, request);
                replaced = true;
                break;
            }
        }
        if (!replaced) all.add(request);
        saveFriendRequests(all);
    }

    public synchronized void updateFriendRequestStatus(String peerId, String status) {
        List<FriendRequest> all = getFriendRequests();
        for (FriendRequest request : all) {
            if (request.peerId.equals(peerId)) request.status = safe(status);
        }
        saveFriendRequests(all);
    }

    public synchronized List<FriendRequest> getFriendRequests() {
        String raw = prefs.getString(REQUESTS, "[]");
        List<FriendRequest> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.optJSONObject(i);
                if (json == null) continue;
                result.add(new FriendRequest(
                        json.optString("peerId", ""),
                        json.optString("username", ""),
                        json.optString("publicKeyFingerprint", ""),
                        json.optString("status", "pending"),
                        json.optLong("receivedAt", 0L)));
            }
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
        return result;
    }

    /** Returns only requests that should become visible in the Chats tab. */
    public synchronized List<FriendRequest> getChatEligibleRequests() {
        List<FriendRequest> result = new ArrayList<>();
        for (FriendRequest request : getFriendRequests()) {
            if ("pending".equals(request.status) || "accepted".equals(request.status)) {
                result.add(request);
            }
        }
        return result;
    }

    public synchronized void appendMessage(Message message) {
        if (message == null || message.peerId.trim().isEmpty()) return;
        String key = MESSAGES_PREFIX + keyFor(message.peerId);
        JSONArray array;
        try {
            array = new JSONArray(prefs.getString(key, "[]"));
        } catch (Exception ignored) {
            array = new JSONArray();
        }
        for (int i = 0; i < array.length(); i++) {
            JSONObject existing = array.optJSONObject(i);
            if (existing != null && safe(message.messageId).equals(existing.optString("messageId", ""))) return;
        }
        try {
            JSONObject json = new JSONObject();
            json.put("messageId", safe(message.messageId));
            json.put("peerId", safe(message.peerId));
            json.put("senderPeerId", safe(message.senderPeerId));
            json.put("body", safe(message.body));
            json.put("sentAt", message.sentAt);
            array.put(json);
            prefs.edit().putString(key, array.toString()).apply();
        } catch (Exception ignored) {
            // Keep message writes best-effort and local; never block the UI.
        }
    }

    public synchronized List<Message> getMessages(String peerId) {
        if (peerId == null || peerId.trim().isEmpty()) return Collections.emptyList();
        String raw = prefs.getString(MESSAGES_PREFIX + keyFor(peerId), "[]");
        List<Message> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject json = array.optJSONObject(i);
                if (json == null) continue;
                result.add(new Message(
                        json.optString("messageId", ""),
                        json.optString("peerId", peerId),
                        json.optString("senderPeerId", ""),
                        json.optString("body", ""),
                        json.optLong("sentAt", 0L)));
            }
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
        return result;
    }

    /** Removes app data only; the Keystore peer identity is deliberately preserved. */
    public synchronized void clearRepository() {
        prefs.edit().clear().apply();
    }

    private void saveFriendRequests(List<FriendRequest> requests) {
        JSONArray array = new JSONArray();
        for (FriendRequest request : requests) {
            try {
                JSONObject json = new JSONObject();
                json.put("peerId", safe(request.peerId));
                json.put("username", safe(request.username));
                json.put("publicKeyFingerprint", safe(request.publicKeyFingerprint));
                json.put("status", safe(request.status));
                json.put("receivedAt", request.receivedAt);
                array.put(json);
            } catch (Exception ignored) {
                // Continue writing other valid requests.
            }
        }
        prefs.edit().putString(REQUESTS, array.toString()).apply();
    }

    private static String keyFor(String value) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte b : digest) result.append(String.format(java.util.Locale.US, "%02x", b & 0xff));
            return result.toString();
        } catch (Exception ignored) {
            return Integer.toHexString(value.hashCode());
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public static final class Profile {
        public final String peerId, username, age, avatar, gender, matchGender, matchMin, matchMax, bio, interests;

        public Profile(String peerId, String username, String age, String avatar, String gender,
                       String matchGender, String matchMin, String matchMax, String bio, String interests) {
            this.peerId = safe(peerId);
            this.username = safe(username);
            this.age = safe(age);
            this.avatar = safe(avatar);
            this.gender = safe(gender);
            this.matchGender = safe(matchGender);
            this.matchMin = safe(matchMin);
            this.matchMax = safe(matchMax);
            this.bio = safe(bio);
            this.interests = safe(interests);
        }
    }

    public static final class FriendRequest {
        public final String peerId, username, publicKeyFingerprint;
        public String status;
        public final long receivedAt;

        public FriendRequest(String peerId, String username, String publicKeyFingerprint,
                             String status, long receivedAt) {
            this.peerId = safe(peerId);
            this.username = safe(username);
            this.publicKeyFingerprint = safe(publicKeyFingerprint);
            this.status = safe(status);
            this.receivedAt = receivedAt;
        }
    }

    public static final class Message {
        public final String messageId, peerId, senderPeerId, body;
        public final long sentAt;

        public Message(String messageId, String peerId, String senderPeerId, String body, long sentAt) {
            this.messageId = messageId == null || messageId.isEmpty() ? UUID.randomUUID().toString() : messageId;
            this.peerId = safe(peerId);
            this.senderPeerId = safe(senderPeerId);
            this.body = safe(body);
            this.sentAt = sentAt <= 0 ? System.currentTimeMillis() : sentAt;
        }
    }
}
