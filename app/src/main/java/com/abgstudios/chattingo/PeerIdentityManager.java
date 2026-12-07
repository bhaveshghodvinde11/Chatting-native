package com.abgstudios.chattingo;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.Locale;
import java.util.UUID;

/**
 * Creates and owns the local device identity used by a future P2P transport.
 * The private key stays inside Android Keystore and is never serialized.
 */
public final class PeerIdentityManager {
    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "chattingo_peer_identity_v1";
    private static final String PREFS = "chattingo_peer_identity";
    private static final String FALLBACK_ID = "fallback_peer_id";

    private final Context context;
    private final SharedPreferences fallbackPrefs;
    private String cachedPeerId;

    public PeerIdentityManager(Context context) {
        this.context = context.getApplicationContext();
        this.fallbackPrefs = this.context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Returns a stable local peer ID. It is not a username and is not globally verified. */
    public synchronized String getPeerId() {
        if (cachedPeerId != null) return cachedPeerId;
        try {
            KeyStore keyStore = loadKeyStore();
            ensureKeyPair(keyStore);
            byte[] publicKey = keyStore.getCertificate(KEY_ALIAS).getPublicKey().getEncoded();
            cachedPeerId = "peer_" + hex(sha256(publicKey)).substring(0, 32).toLowerCase(Locale.US);
            return cachedPeerId;
        } catch (Exception secureStoreFailure) {
            // A few old/emulated devices can expose a broken Keystore provider. Keep the
            // app usable with a random local alias, while never pretending it is secure.
            cachedPeerId = fallbackPrefs.getString(FALLBACK_ID, null);
            if (cachedPeerId == null) {
                cachedPeerId = "local_" + UUID.randomUUID().toString().replace("-", "");
                fallbackPrefs.edit().putString(FALLBACK_ID, cachedPeerId).apply();
            }
            return cachedPeerId;
        }
    }

    /** Base64-free public-key material for a future handshake; no private key leaves Keystore. */
    public synchronized String getPublicKeyFingerprint() {
        try {
            KeyStore keyStore = loadKeyStore();
            ensureKeyPair(keyStore);
            return hex(sha256(keyStore.getCertificate(KEY_ALIAS).getPublicKey().getEncoded()));
        } catch (Exception ignored) {
            return getPeerId();
        }
    }

    /** Signs a handshake or request payload with the device private key. */
    public synchronized byte[] sign(byte[] payload) throws Exception {
        KeyStore keyStore = loadKeyStore();
        ensureKeyPair(keyStore);
        PrivateKey privateKey = (PrivateKey) keyStore.getKey(KEY_ALIAS, null);
        Signature signature = Signature.getInstance("SHA256withECDSA");
        signature.initSign(privateKey);
        signature.update(payload == null ? new byte[0] : payload);
        return signature.sign();
    }

    public byte[] signUtf8(String payload) throws Exception {
        return sign(payload == null ? new byte[0] : payload.getBytes(StandardCharsets.UTF_8));
    }

    private KeyStore loadKeyStore() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        return keyStore;
    }

    private void ensureKeyPair(KeyStore keyStore) throws Exception {
        if (keyStore.containsAlias(KEY_ALIAS)) return;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            throw new IllegalStateException("Android Keystore EC identity requires API 23+");
        }
        KeyPairGenerator generator = KeyPairGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_EC, KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN | KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build();
        generator.initialize(spec);
        KeyPair pair = generator.generateKeyPair();
        if (pair == null) throw new IllegalStateException("Could not create peer identity");
    }

    private static byte[] sha256(byte[] value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String hex(byte[] value) {
        StringBuilder result = new StringBuilder(value.length * 2);
        for (byte b : value) result.append(String.format(Locale.US, "%02x", b & 0xff));
        return result.toString();
    }
}
