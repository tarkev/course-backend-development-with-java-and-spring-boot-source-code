package com.tarkev.ordermanagement.order.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

public record RequestFingerprint(String value) {

    public RequestFingerprint {
        if (value == null || !value.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("not a SHA-256 hex value");
        }
    }

    public static RequestFingerprint of(List<CreateOrderCommand.Item> items) {
        String canonical = items.stream()
                .map(item -> item.productId().value() + ":" + item.quantity())
                .sorted()
                .collect(Collectors.joining("\n"));
        return new RequestFingerprint(sha256(canonical));
    }

    private static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
