package com.example.majangrill;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Hashes a password with SHA-256. Plain text is never stored. */
public final class PasswordUtil {

    private PasswordUtil() {
        // Utility class, so no object of it is ever created.
    }

    public static String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) {
                String piece = Integer.toHexString(b & 0xff);
                if (piece.length() == 1) {
                    hex.append('0');
                }
                hex.append(piece);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is part of every Android version this app supports, so
            // reaching this line would mean the platform itself is broken.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
