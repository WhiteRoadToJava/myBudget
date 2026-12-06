package com.mybudget.server.util.push;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The encryption was also checked against the browser side of Node's http_ece and web-push.
// Here the browser's side is written again from RFC 8291, so a change that breaks it fails.
class WebPushCryptoTest {

    private static byte[] hmac(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static byte[] join(byte[]... parts) {
        int n = 0;
        for (byte[] p : parts) n += p.length;
        ByteBuffer b = ByteBuffer.allocate(n);
        for (byte[] p : parts) b.put(p);
        return b.array();
    }

    // what the browser does with the message
    private static byte[] decrypt(byte[] body, KeyPair ua, byte[] auth) throws Exception {
        ByteBuffer in = ByteBuffer.wrap(body);
        byte[] salt = new byte[16];
        in.get(salt);
        in.getInt();
        byte[] asPublic = new byte[in.get()];
        in.get(asPublic);
        byte[] cipherText = new byte[in.remaining()];
        in.get(cipherText);

        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(ua.getPrivate());
        agreement.doPhase(WebPushCrypto.publicKey(asPublic), true);
        byte[] uaPublic = WebPushCrypto.point((ECPublicKey) ua.getPublic());
        byte[] ikm = Arrays.copyOf(hmac(hmac(auth, agreement.generateSecret()),
                join("WebPush: info".getBytes(StandardCharsets.US_ASCII), new byte[]{0}, uaPublic, asPublic, new byte[]{1})), 32);
        byte[] prk = hmac(salt, ikm);
        byte[] cek = Arrays.copyOf(hmac(prk, join("Content-Encoding: aes128gcm".getBytes(StandardCharsets.US_ASCII), new byte[]{0, 1})), 16);
        byte[] nonce = Arrays.copyOf(hmac(prk, join("Content-Encoding: nonce".getBytes(StandardCharsets.US_ASCII), new byte[]{0, 1})), 12);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] padded = cipher.doFinal(cipherText);
        assertEquals(2, padded[padded.length - 1], "last record delimiter");
        return Arrays.copyOf(padded, padded.length - 1);
    }

    @Test
    void theBrowserCanReadTheMessage() throws Exception {
        KeyPair ua = WebPushCrypto.newKeyPair();
        byte[] auth = new byte[16];
        auth[3] = 7;
        byte[] message = "{\"body\":\"نُفّذ الجدول «الإيجار»\"}".getBytes(StandardCharsets.UTF_8);
        byte[] body = WebPushCrypto.encrypt(message,
                WebPushCrypto.encode(WebPushCrypto.point((ECPublicKey) ua.getPublic())), WebPushCrypto.encode(auth));
        assertArrayEquals(message, decrypt(body, ua, auth));
    }

    @Test
    void theVapidTokenIsSignedForThePushService() throws Exception {
        KeyPair vapid = WebPushCrypto.newKeyPair();
        String publicKey = WebPushCrypto.encode(WebPushCrypto.point((ECPublicKey) vapid.getPublic()));
        byte[] scalar = ((ECPrivateKey) vapid.getPrivate()).getS().toByteArray();
        String privateKey = WebPushCrypto.encode(Arrays.copyOfRange(scalar, Math.max(0, scalar.length - 32), scalar.length));

        String header = WebPushCrypto.vapidHeader("https://fcm.googleapis.com/fcm/send/abc", "mailto:a@b.c",
                publicKey, privateKey, 1_000_000L);
        assertTrue(header.startsWith("vapid t="));
        assertTrue(header.endsWith(", k=" + publicKey));
        String[] jwt = header.substring(8, header.indexOf(',')).split("\\.");
        String claims = new String(WebPushCrypto.decode(jwt[1]), StandardCharsets.UTF_8);
        assertTrue(claims.contains("\"aud\":\"https://fcm.googleapis.com\""));
        assertTrue(claims.contains("\"exp\":1043200"));

        // r || s back to DER, checked with the public key
        byte[] raw = WebPushCrypto.decode(jwt[2]);
        assertEquals(64, raw.length);
        Signature verifier = Signature.getInstance("SHA256withECDSAinP1363Format");
        verifier.initVerify(vapid.getPublic());
        verifier.update((jwt[0] + "." + jwt[1]).getBytes(StandardCharsets.US_ASCII));
        assertTrue(verifier.verify(raw));
    }
}
