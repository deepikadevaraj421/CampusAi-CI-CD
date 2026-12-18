package com.campusone.util;

import java.security.SecureRandom;
import java.time.Year;
import java.util.Locale;

public final class PasswordGenerator {
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!@#$%&*?";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordGenerator() {
    }

    public static String generateTemporaryPassword() {
        String all = UPPER + LOWER + DIGITS + SYMBOLS;
        StringBuilder sb = new StringBuilder(14);
        sb.append(UPPER.charAt(RANDOM.nextInt(UPPER.length())));
        sb.append(LOWER.charAt(RANDOM.nextInt(LOWER.length())));
        sb.append(DIGITS.charAt(RANDOM.nextInt(DIGITS.length())));
        sb.append(SYMBOLS.charAt(RANDOM.nextInt(SYMBOLS.length())));
        for (int i = 4; i < 14; ++i) {
            sb.append(all.charAt(RANDOM.nextInt(all.length())));
        }
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; --i) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }

    public static String institutionalPassword(String departmentCode, Integer year) {
        String code = departmentCode == null ? "" : departmentCode.toLowerCase(Locale.ROOT);
        String y = year != null ? String.valueOf(year) : String.valueOf(Year.now().getValue());
        return "sece" + code + y;
    }
}
