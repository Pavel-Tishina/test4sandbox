package com.itgnostic.test4sandbox.utils;

public final class TextUtils {
    private TextUtils() {}

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    public static boolean isNotBlank(String s) {
        return !isBlank(s);
    }
}
