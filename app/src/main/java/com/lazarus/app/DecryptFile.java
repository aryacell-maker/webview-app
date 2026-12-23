package com.lazarus.app;

import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class DecryptFile {
    private static final byte[] MAGIC = new byte[] { 'K', 'X', 'O', '1' };
    // AES-256 key shared with tools/encrypt_assets.py. This is obfuscation, not DRM.
    private static final byte[] KEY = hex("6eba06230c14029b067ca1ee75a9ec1e11fd76ccdda8b85a73ad7fd5f1b5ecf1");

    private DecryptFile() {}

    static byte[] decrypt(InputStream input) throws IOException, GeneralSecurityException {
        byte[] packed = readAll(input);
        if (packed.length < 4 + 12 + 16) throw new IOException("File XO terlalu pendek");
        for (int i = 0; i < MAGIC.length; i++) {
            if (packed[i] != MAGIC[i]) throw new IOException("Format XO tidak dikenal");
        }
        byte[] nonce = new byte[12];
        System.arraycopy(packed, 4, nonce, 0, nonce.length);
        byte[] ciphertext = new byte[packed.length - 16];
        System.arraycopy(packed, 16, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"),
                new GCMParameterSpec(128, nonce));
        return cipher.doFinal(ciphertext);
    }

    private static byte[] readAll(InputStream input) throws IOException {
        try (InputStream in = input; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return out.toByteArray();
        }
    }

    private static byte[] hex(String value) {
        byte[] out = new byte[value.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
