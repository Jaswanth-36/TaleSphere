package com.talesphere.service;

/** Transport abstraction: Gmail SMTP locally; swap for an HTTPS email API (e.g. Brevo) on Render. */
public interface EmailSender {
    void send(String to, String subject, String body);

    /** Sends a branded one-time-code email. purpose is REGISTER, RESET, REACTIVATE or DELETE. */
    void sendOtp(String to, String purpose, String otp, long expiryMinutes);

    /**
     * Sends a branded informational email (account deactivated / reactivated / deleted ...).
     * Best effort: implementations must never throw, because the account action itself already succeeded.
     */
    default void sendNotice(String to, String subject, String heading, String message) {
        try { send(to, subject, heading + "\n\n" + message + "\n\n- TaleSphere"); } catch (RuntimeException ignored) { /* best effort */ }
    }
}
