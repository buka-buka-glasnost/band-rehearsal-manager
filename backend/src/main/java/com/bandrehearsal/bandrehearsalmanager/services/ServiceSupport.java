package com.bandrehearsal.bandrehearsalmanager.services;

/** Small helpers shared by the services. */
final class ServiceSupport {

    private ServiceSupport() {
    }

    /** Optional text fields: blank input is stored as null. */
    static String trimToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
