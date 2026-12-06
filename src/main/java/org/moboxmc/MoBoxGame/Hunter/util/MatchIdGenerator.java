package org.moboxmc.MoBoxGame.Hunter.util;

import java.util.Random;

/**
 * 生成 8 位大写 Base36 比赛短 ID。
 */
public final class MatchIdGenerator {
    private static final char[] ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
    public static final int LENGTH = 8;

    private MatchIdGenerator() {
    }

    public static String generate() {
        return generate(new Random());
    }

    public static String generate(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("随机源不能为空");
        }
        char[] chars = new char[LENGTH];
        for (int i = 0; i < chars.length; i++) {
            chars[i] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new String(chars);
    }

    public static String generateDifferent(String previous) {
        String next = generate();
        for (int i = 0; i < 8 && previous != null && previous.equalsIgnoreCase(next); i++) {
            next = generate();
        }
        return next;
    }

    public static boolean isValid(String value) {
        if (value == null || value.length() != LENGTH) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char current = Character.toUpperCase(value.charAt(i));
            if ((current < 'A' || current > 'Z') && (current < '0' || current > '9')) {
                return false;
            }
        }
        return true;
    }
}