package com.talesphere.service;

import com.talesphere.exception.ApiException;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;

@Service
public class SmtpEmailSender implements EmailSender {
    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);
    /** Shared by notices here and by OtpService, so slow SMTP never blocks a request. */
    public static final java.util.concurrent.ExecutorService MAIL_POOL = java.util.concurrent.Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "mail-sender"); t.setDaemon(true); return t;
    });
    private final JavaMailSender mail;
    private final boolean enabled;
    private final String from;
    private final boolean hasPassword;

    public SmtpEmailSender(JavaMailSender mail, @Value("${app.mail.enabled}") boolean enabled,
                           @Value("${spring.mail.username:}") String from,
                           @Value("${spring.mail.password:}") String password) {
        this.mail = mail; this.enabled = enabled; this.from = from == null ? "" : from.trim();
        this.hasPassword = password != null && !password.isBlank();
    }

    /**
     * Tells you at start-up whether emails will really be sent and, if SMTP is switched on, checks the login so a wrong
     * App Password is reported here (with the reason) instead of failing silently when someone registers.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void checkAtStartup() {
        if (!enabled) {
            log.warn("EMAIL IS OFF (app.mail.enabled=false): codes are only printed in this console. "
                    + "Set app.mail.enabled=true, spring.mail.username and spring.mail.password in backend/secrets.properties to send real emails.");
            return;
        }
        if (from.isEmpty() || !hasPassword) {
            log.error("EMAIL IS ON but spring.mail.username or spring.mail.password is empty. Check backend/secrets.properties "
                    + "(or the MAIL_USERNAME / MAIL_PASSWORD environment variables).");
            return;
        }
        Thread t = new Thread(() -> {
            try {
                if (mail instanceof JavaMailSenderImpl impl) impl.testConnection();
                log.info("EMAIL OK: connected to the SMTP server as {}. Emails will be delivered.", from);
            } catch (Exception e) {
                log.error("EMAIL CHECK FAILED - emails will NOT be delivered. {}", explain(e), e);
            }
        }, "mail-startup-check");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void send(String to, String subject, String body) {
        deliver(to, subject, body, null);
    }

    @Override
    public void sendOtp(String to, String purpose, String otp, long expiryMinutes) {
        String heading, intro, subject;
        switch (purpose) {
            case "RESET" -> { subject = "Reset your TaleSphere password"; heading = "Reset your password";
                intro = "We received a request to reset your TaleSphere password. Use this code to continue."; }
            case "REACTIVATE" -> { subject = "Reactivate your TaleSphere account"; heading = "Welcome back";
                intro = "Use this code to reactivate your TaleSphere account."; }
            case "DEACTIVATE" -> { subject = "Confirm account deactivation on TaleSphere"; heading = "Confirm deactivation";
                intro = "You asked to deactivate your TaleSphere account. Use this code to confirm. You can reactivate within 30 days."; }
            case "DELETE" -> { subject = "Confirm account deletion on TaleSphere"; heading = "Confirm deletion";
                intro = "You asked to permanently delete your TaleSphere account. Use this code to confirm."; }
            default -> { subject = "Verify your TaleSphere account"; heading = "Verify your email";
                intro = "Welcome to TaleSphere! Use this code to finish creating your account."; }
        }
        String text = heading + "\n\n" + intro + "\n\nYour code: " + otp + "\nIt expires in " + expiryMinutes
                + " minutes. Never share this code with anyone. If you did not request it, you can ignore this email.\n\n- TaleSphere";
        deliver(to, subject, text, html(heading, intro, otp, expiryMinutes));
    }

    @Override
    public void sendNotice(String to, String subject, String heading, String message) {
        String text = heading + "\n\n" + message + "\n\nIf this was not you, please reset your password straight away.\n\n- TaleSphere";
        // Background thread: the person should not wait for Gmail (a few seconds) after clicking confirm.
        MAIL_POOL.execute(() -> {
            try {
                deliver(to, subject, text, html(heading, message, null, 0));
            } catch (RuntimeException e) {
                // The account action already happened; a missing notice must not turn it into an error.
                log.warn("Could not send the '{}' notice to {}", subject, to);
            }
        });
    }

    private void deliver(String to, String subject, String text, String html) {
        if (!enabled) {
            // LOCAL DEVELOPMENT ONLY: mail is switched off, so show the message in the console.
            log.warn("[DEV EMAIL - MAIL_ENABLED=false] To: {} | {} | {}", to, subject, text.replace("\n", " "));
            return;
        }
        if (from.isEmpty()) {
            log.error("Cannot send email: spring.mail.username is empty. Check backend/secrets.properties.");
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email right now. Please try again in a moment.");
        }
        try {
            MimeMessage m = mail.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(m, true, StandardCharsets.UTF_8.name());
            h.setFrom(from, "TaleSphere");
            h.setTo(to);
            h.setSubject(subject);
            if (html != null) h.setText(text, html); else h.setText(text);
            mail.send(m);
            log.info("Email '{}' sent to {}", subject, to);
        } catch (Exception e) {
            // Log the real reason (wrong App Password, blocked port, antivirus TLS scanning ...) for whoever runs the server.
            log.error("Could not send email '{}' to {}. {}", subject, to, explain(e), e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email right now. Please try again in a moment.");
        }
    }

    /** Turns the usual SMTP failures into a sentence that says what to fix. */
    static String explain(Throwable e) {
        Throwable root = e;
        boolean authFailed = false;
        for (Throwable c = e; c != null; c = c.getCause()) {
            root = c;
            if (c instanceof AuthenticationFailedException) authFailed = true;
        }
        String detail = root.getClass().getSimpleName() + ": " + root.getMessage();
        String all = String.valueOf(e) + " " + detail;
        String hint;
        if (authFailed || all.contains("535") || all.contains("Username and Password not accepted")) {
            hint = "Gmail rejected the login. Use the Gmail address that created the App Password, paste the 16 characters "
                    + "without spaces, and make sure 2-Step Verification is on. Your normal Gmail password does not work here.";
        } else if (all.contains("PKIX") || all.contains("SSLHandshake") || all.contains("certificate")) {
            hint = "The TLS certificate was not trusted. Antivirus 'HTTPS scanning', a VPN or a company proxy is usually intercepting "
                    + "port 587; turn that scanning off for this app or use another network.";
        } else if (all.contains("Could not connect") || all.contains("Connection timed out") || all.contains("UnknownHost")
                || all.contains("Connect timed out") || all.contains("Network is unreachable")) {
            hint = "Could not reach smtp.gmail.com:587. Check your internet, firewall, VPN or school/office network (port 587 is often blocked).";
        } else if (all.contains("534") || all.contains("5.7.9") || all.contains("Application-specific password")) {
            hint = "Google requires an App Password (Google Account > Security > 2-Step Verification > App passwords).";
        } else {
            hint = "See the details below.";
        }
        return hint + " [" + detail + "]";
    }

    /** Table based layout with inline styles so it renders in Gmail, Outlook and mobile clients. otp == null: plain notice. */
    private static String html(String heading, String intro, String otp, long minutes) {
        StringBuilder digits = new StringBuilder();
        String codeRow = "", expiryRow = "", warning;
        if (otp != null) {
            for (char c : otp.toCharArray()) {
                digits.append("<td style=\"padding:0 4px\"><div style=\"width:44px;height:54px;line-height:54px;text-align:center;")
                        .append("font-size:28px;font-weight:700;color:#4338ca;background:#eef2ff;border:1px solid #c7d2fe;border-radius:10px;")
                        .append("font-family:Segoe UI,Arial,sans-serif\">").append(c).append("</div></td>");
            }
            codeRow = "<tr><td align=\"center\" style=\"padding:0 30px 6px\"><table role=\"presentation\" cellspacing=\"0\" cellpadding=\"0\"><tr>" + digits + "</tr></table></td></tr>";
            expiryRow = "<tr><td style=\"padding:18px 30px 6px;text-align:center;font-size:13px;color:#6b7094\">This code expires in <b>" + minutes + " minutes</b>.</td></tr>";
            warning = "Never share this code with anyone. TaleSphere will never ask for it by phone or chat. If you did not request it, you can safely ignore this email.";
        } else {
            warning = "If you did not do this yourself, reset your password straight away.";
        }
        return "<!doctype html><html><body style=\"margin:0;padding:0;background:#f4f5fb\">"
            + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"background:#f4f5fb;padding:32px 12px\"><tr><td align=\"center\">"
            + "<table role=\"presentation\" width=\"480\" cellspacing=\"0\" cellpadding=\"0\" style=\"max-width:480px;width:100%;background:#ffffff;border-radius:18px;overflow:hidden;font-family:Segoe UI,Arial,sans-serif;box-shadow:0 8px 28px rgba(60,60,140,.12)\">"
            + "<tr><td style=\"background:linear-gradient(135deg,#2563eb,#7c3aed);background-color:#4f46e5;padding:26px 30px;color:#ffffff;font-size:24px;font-weight:800\">Tale<span style=\"color:#c7d2fe\">Sphere</span></td></tr>"
            + "<tr><td style=\"padding:30px 30px 8px\"><h1 style=\"margin:0 0 10px;font-size:22px;color:#1b1f3a\">" + HtmlUtils.htmlEscape(heading) + "</h1>"
            + "<p style=\"margin:0 0 22px;font-size:15px;line-height:1.6;color:#4b5075\">" + HtmlUtils.htmlEscape(intro) + "</p></td></tr>"
            + codeRow + expiryRow
            + "<tr><td style=\"padding:18px 30px 30px\"><div style=\"background:#fff7ed;border:1px solid #fed7aa;border-radius:10px;padding:12px 14px;font-size:13px;line-height:1.5;color:#9a3412\">"
            + warning + "</div></td></tr>"
            + "<tr><td style=\"padding:16px 30px;background:#f8f9fe;text-align:center;font-size:12px;color:#8a8fb0\">TaleSphere &middot; Stories, wisdom and laughter in English, Telugu and Hindi</td></tr>"
            + "</table></td></tr></table></body></html>";
    }
}
