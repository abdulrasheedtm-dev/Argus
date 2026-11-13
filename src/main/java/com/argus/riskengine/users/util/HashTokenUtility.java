package com.argus.riskengine.users.util;

import com.argus.riskengine.common.exception.InternalServerException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class HashTokenUtility {
    private HashTokenUtility() {
    }

    public static String hashToken(String rawToken) {
        String hashedToken;
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] digest = messageDigest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            hashedToken = HexFormat.of()
                                   .formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new InternalServerException("SHA-256 algorithm not found");
        }
        return hashedToken;
    }
}

