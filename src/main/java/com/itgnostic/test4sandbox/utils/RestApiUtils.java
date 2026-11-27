package com.itgnostic.test4sandbox.utils;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class RestApiUtils {
    private static final String REGEX_PARAMS = "(\\w+,?)+";
    private static final String REGEX_INT_PARAMS = "(\\d+,?)+";
    public static String[] getParamsAsArray(String paramValue, boolean onlyUnique) {
        return paramValue != null && paramValue.matches(REGEX_PARAMS)
                ? split2String(paramValue, onlyUnique)
                : new String[0];
    }

    public static long[] getLongParamsAsArray(String paramValue, boolean onlyUnique) {
        return paramValue != null && paramValue.matches(REGEX_INT_PARAMS)
                ? split2Long(paramValue, onlyUnique)
                : new long[0];
    }

    public static Set<Long> split2SetLong(String paramValue) {
        return paramValue != null && paramValue.matches(REGEX_INT_PARAMS)
                ? Stream.of(paramValue.split(",")).mapToLong(Long::parseLong).boxed().collect(Collectors.toSet())
                : Collections.emptySet();
    }

    public static Long parseLong(String paramValue) {
        return paramValue == null || !paramValue.matches("\\d+")
                ? null
                : Long.parseLong(paramValue);
    }

    private static String[] split2String(String paramValue, boolean onlyUnique) {
        return onlyUnique
                ? Stream.of(paramValue.split(",")).distinct().toArray(String[]::new)
                : paramValue.split(",");
    }

    private static long[] split2Long(String paramValue, boolean onlyUnique) {
        return onlyUnique
                ? Stream.of(paramValue.split(",")).mapToLong(Long::parseLong).distinct().toArray()
                : Stream.of(paramValue.split(",")).mapToLong(Long::parseLong).toArray();
    }

}
