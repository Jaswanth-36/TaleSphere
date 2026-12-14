package com.talesphere.service;

import com.talesphere.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.HtmlUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class SmtpEmailSender implements EmailSender {
    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

    public static final ExecutorService MAIL_POOL =
            Executors.newFixedThreadPool(2, r -> {
                Thread t = new Thread(r, "mail-sender");
                t.setDaemon(true);
                return t;
            });

    private final RestClient client;
    private final boolean enabled;
    private final String apiKey;
    private final String from;
    private final String fromName;

    public SmtpEmailSender(
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${app.mail.api-key:}") String apiKey,
            @Value("${app.mail.from-email:}") String from,
            @Value("${app.mail.from-name:TaleSphere}") String fromName) {

        this.client = RestClient.create("https://api.brevo.com/v3");
        this.enabled = enabled;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.from = from == null ? "" : from.trim();
        this.fromName = fromName == null ? "TaleSphere" : fromName.trim();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void checkAtStartup() {
        if (!enabled) {
            log.warn("EMAIL IS OFF. Set MAIL_ENABLED=true to enable Brevo email delivery.");
        } else if (apiKey.isEmpty() || from.isEmpty()) {
            log.error("BREVO EMAIL CONFIGURATION INCOMPLETE. Check BREVO_API_KEY and MAIL_FROM_EMAIL.");
        } else {
            log.info("Brevo email configuration loaded. Sender: {}", from);
        }
    }

    @Override
    public void send(String to, String subject, String body) {
        deliver(to, subject, body, null);
    }

    @Override
    public void sendOtp(String to, String purpose, String otp, long expiryMinutes) {
        String heading, intro, subject;

        switch (purpose) {
            case "RESET" -> {
                subject = "Reset your TaleSphere password";
                heading = "Reset your password";
                intro = "We received a request to reset your TaleSphere password. Use this code to continue.";
            }
            case "REACTIVATE" -> {
                subject = "Reactivate your TaleSphere account";
                heading = "Welcome back";
                intro = "Use this code to reactivate your TaleSphere account.";
            }
            case "DEACTIVATE" -> {
                subject = "Confirm account deactivation on TaleSphere";
                heading = "Confirm deactivation";
                intro = "You asked to deactivate your TaleSphere account. Use this code to confirm. You can reactivate within 30 days.";
            }
            case "DELETE" -> {
                subject = "Confirm account deletion on TaleSphere";
                heading = "Confirm deletion";
                intro = "You asked to permanently delete your TaleSphere account. Use this code to confirm.";
            }
            default -> {
                subject = "Verify your TaleSphere account";
                heading = "Verify your email";
                intro = "Welcome to TaleSphere! Use this code to finish creating your account.";
            }
        }

        String text = heading + "\n\n" + intro + "\n\nYour code: " + otp
                + "\nIt expires in " + expiryMinutes
                + " minutes. Never share this code with anyone. If you did not request it, you can ignore this email.\n\n- TaleSphere";

        deliver(to, subject, text, html(heading, intro, otp, expiryMinutes));
    }

    @Override
    public void sendNotice(String to, String subject, String heading, String message) {
        String text = heading + "\n\n" + message
                + "\n\nIf this was not you, please reset your password straight away.\n\n- TaleSphere";

        MAIL_POOL.execute(() -> {
            try {
                deliver(to, subject, text, html(heading, message, null, 0));
            } catch (RuntimeException e) {
                log.warn("Could not send the '{}' notice to {}", subject, to);
            }
        });
    }

    private void deliver(String to, String subject, String text, String html) {
        if (!enabled) {
            log.warn("[DEV EMAIL - MAIL_ENABLED=false] To: {} | {} | {}",
                    to, subject, text.replace("\n", " "));
            return;
        }

        if (apiKey.isEmpty() || from.isEmpty()) {
            log.error("Brevo configuration missing. Check BREVO_API_KEY and MAIL_FROM_EMAIL.");
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email right now. Please try again in a moment.");
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();

            payload.put("sender", Map.of(
                    "name", fromName,
                    "email", from
            ));

            payload.put("to", List.of(Map.of("email", to)));
            payload.put("subject", subject);

            if (html != null) {
                payload.put("htmlContent", html);
            } else {
                payload.put("textContent", text);
            }

            client.post()
                    .uri("/smtp/email")
                    .header("api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            log.info("Email '{}' successfully accepted by Brevo for {}", subject, to);

        } catch (RestClientResponseException e) {
            log.error("Brevo API rejected email '{}'. HTTP status: {}, response: {}",
                    subject, e.getStatusCode(), e.getResponseBodyAsString());

            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email right now. Please try again in a moment.");

        } catch (Exception e) {
            log.error("Could not send email '{}' through Brevo: {}", subject, e.getMessage());

            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "We could not send the email right now. Please try again in a moment.");
        }
    }

    private static String html(String heading, String intro, String otp, long minutes) {
        StringBuilder digits = new StringBuilder();
        String codeRow = "", expiryRow = "", warning;

        if (otp != null) {
            for (char c : otp.toCharArray()) {
                digits.append("<td style=\"padding:0 4px\"><div style=\"width:44px;height:54px;line-height:54px;text-align:center;")
                        .append("font-size:28px;font-weight:700;color:#4338ca;background:#eef2ff;border:1px solid #c7d2fe;border-radius:10px;")
                        .append("font-family:Segoe UI,Arial,sans-serif\">").append(c).append("</div></td>");
            }

            codeRow = "<tr><td align=\"center\" style=\"padding:0 30px 6px\"><table role=\"presentation\" cellspacing=\"0\" cellpadding=\"0\"><tr>"
                    + digits + "</tr></table></td></tr>";

            expiryRow = "<tr><td style=\"padding:18px 30px 6px;text-align:center;font-size:13px;color:#6b7094\">This code expires in <b>"
                    + minutes + " minutes</b>.</td></tr>";

            warning = "Never share this code with anyone. TaleSphere will never ask for it by phone or chat. If you did not request it, you can safely ignore this email.";
        } else {
            warning = "If you did not do this yourself, reset your password straight away.";
        }

        return "<!doctype html><html><body style=\"margin:0;padding:0;background:#f4f5fb\">"
                + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"background:#f4f5fb;padding:32px 12px\"><tr><td align=\"center\">"
                + "<table role=\"presentation\" width=\"480\" cellspacing=\"0\" cellpadding=\"0\" style=\"max-width:480px;width:100%;background:#ffffff;border-radius:18px;overflow:hidden;font-family:Segoe UI,Arial,sans-serif;box-shadow:0 8px 28px rgba(60,60,140,.12)\">"
                + "<tr><td style=\"background:linear-gradient(135deg,#2563eb,#7c3aed);background-color:#4f46e5;padding:26px 30px;color:#ffffff;font-size:24px;font-weight:800\">Tale<span style=\"color:#c7d2fe\">Sphere</span></td></tr>"
                + "<tr><td style=\"padding:30px 30px 8px\"><h1 style=\"margin:0 0 10px;font-size:22px;color:#1b1f3a\">"
                + HtmlUtils.htmlEscape(heading) + "</h1>"
                + "<p style=\"margin:0 0 22px;font-size:15px;line-height:1.6;color:#4b5075\">"
                + HtmlUtils.htmlEscape(intro) + "</p></td></tr>"
                + codeRow + expiryRow
                + "<tr><td style=\"padding:18px 30px 30px\"><div style=\"background:#fff7ed;border:1px solid #fed7aa;border-radius:10px;padding:12px 14px;font-size:13px;line-height:1.5;color:#9a3412\">"
                + warning + "</div></td></tr>"
                + "<tr><td style=\"padding:16px 30px;background:#f8f9fe;text-align:center;font-size:12px;color:#8a8fb0\">TaleSphere &middot; Stories, wisdom and laughter in English, Telugu and Hindi</td></tr>"
                + "</table></td></tr></table></body></html>";
    }
}
