package com.voltgrid.operations.api.security;

/** Raw bearer credential for peer Station audit ingest on the current request. */
public final class BearerTokenContext {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private BearerTokenContext() {}

    public static void set(String token) {
        CURRENT.set(token);
    }

    public static String get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
