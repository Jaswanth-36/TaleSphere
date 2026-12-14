package com.talesphere.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class Dto {
    private Dto() {}

    // ---- auth / account ----
    public record RegisterReq(@NotBlank @Size(max = 100) String name, @Email @NotBlank String email,
                              @NotBlank @Size(min = 8, max = 72) String password) {}
    public record OtpReq(@Email @NotBlank String email, @NotBlank @Pattern(regexp = "\\d{6}") String otp) {}
    public record LoginReq(@Email @NotBlank String email, @NotBlank String password) {}
    public record EmailReq(@Email @NotBlank String email, String purpose) {}
    public record ResetReq(@Email @NotBlank String email, @NotBlank @Pattern(regexp = "\\d{6}") String otp,
                           @NotBlank @Size(min = 8, max = 72) String newPassword) {}
    public record RefreshReq(@NotBlank String refreshToken) {}
    public record DeleteAccountReq(@NotBlank @Pattern(regexp = "\\d{6}") String otp) {}
    public record UserInfo(Long id, String name, String email, String role, String preferredLanguage,
                           String interfaceLanguage, String theme, int fontSize, boolean emailNotifications,
                           String bio, String phone, Instant createdAt, Instant lastLoginAt) {}
    public record AuthResp(String token, String refreshToken, UserInfo user) {}
    public record MessageResp(String message) {}
    public record ProfileReq(@Size(max = 100) String name, @Pattern(regexp = "en|te|hi") String preferredLanguage,
                             @Pattern(regexp = "en|te|hi") String interfaceLanguage,
                             @Pattern(regexp = "light|dark") String theme,
                             @Min(15) @Max(30) Integer fontSize, Boolean emailNotifications,
                             @Size(max = 300) String bio,
                             @Pattern(regexp = "^[0-9+()\\-\\s]{0,20}$", message = "use digits, spaces, + ( ) - only (max 20)") String phone) {}
    public record ChangePasswordReq(@NotBlank String currentPassword, @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    // ---- public content ----
    public record PageResp<T>(List<T> items, int page, int totalPages, long total) {}
    public record EditionRef(Long id, String lang) {}
    public record StoryCard(Long id, Long storyId, String lang, String category, String title, String description,
                            int wordCount, int readMinutes, List<String> tags, long views, String coverUrl, String coverFilter) {}
    public record StoryDetail(Long id, Long storyId, String lang, String category, String title, String description,
                              String body, String moral, int wordCount, int readMinutes, List<String> tags, long views,
                              List<EditionRef> otherEditions, List<StoryCard> related, String coverUrl, String coverFilter) {}
    public record QuoteDto(Long id, String lang, String category, String text, String attribution) {}
    public record MemeDto(Long id, String lang, String category, String caption, String altText, String imageUrl, List<String> tags) {}

    // ---- user library ----
    public record BookmarkReq(@NotBlank @Pattern(regexp = "STORY|QUOTE|MEME") String contentType, @NotNull Long contentId) {}
    public record BookmarkDto(Long id, String contentType, Long contentId, String label, String lang) {}
    public record ProgressReq(@NotNull Long storyId, @Min(0) @Max(100) int progressPercent, @Min(0) int lastPosition) {}
    public record ProgressDto(Long storyId, String title, String lang, int progressPercent, int lastPosition, Instant lastReadAt) {}
    public record ReportReq(@NotBlank @Pattern(regexp = "STORY|QUOTE|MEME") String contentType, @NotNull Long contentId,
                            @NotBlank @Size(max = 60) String reason, @Size(max = 500) String details) {}

    // ---- admin ----
    public record StoryAdminReq(String category, @NotBlank @Pattern(regexp = "en|te|hi") String lang,
                                @NotBlank String title, String description, @NotBlank String body, String moral,
                                String tags, String coverUrl, String coverFilter) {}
    public record QuoteAdminReq(@NotBlank String category, @NotBlank @Pattern(regexp = "en|te|hi") String lang,
                                @NotBlank String text, String attribution) {}
    public record MemeAdminReq(@NotBlank String category, @NotBlank @Pattern(regexp = "en|te|hi") String lang,
                               @NotBlank String caption, String altText, String tags, String imageUrl) {}
    public record AdminItem(Long id, String type, String lang, String category, String title, String status) {}
    public record AdminStory(Long id, Long storyId, String lang, String category, String title, String description,
                             String body, String moral, String tags, String coverUrl, String coverFilter, int wordCount, String status) {}
    public record AdminQuote(Long id, String lang, String category, String text, String attribution, String status) {}
    public record AdminMeme(Long id, String lang, String category, String caption, String altText, String tags,
                            String imageUrl, String status) {}
    public record AdminUserDto(Long id, String name, String email, String role, String status, Instant createdAt, Instant lastLoginAt) {}
    public record AuditDto(Long id, Long actorId, String action, String entityType, Long entityId, Instant at) {}
    public record MediaDto(Long id, String secureUrl, String publicId, int width, int height, long bytes, long usedBy) {}
    /** Admin view of a report. */
    public record ReportDto(Long id, String contentType, Long contentId, String reason, String details, String status,
                            String decision, String feedback, String preview, boolean contentLive, Long reporterId,
                            String reporterName, String reporterEmail, Long reviewedBy, Instant createdAt, Instant reviewedAt) {}
    /** Reporter's own view of a report and the admin's answer. */
    public record MyReportDto(Long id, String contentType, Long contentId, String reason, String details, String status,
                              String decision, String feedback, String preview, boolean unread, Instant createdAt, Instant reviewedAt) {}
    /** decision: ACCEPTED (report is valid), DECLINED (not valid) or SUGGESTION (valid in part: advice / follow-up for the reporter). */
    public record ResolveReq(@NotBlank @Pattern(regexp = "ACCEPTED|DECLINED|SUGGESTION") String decision,
                             @Size(max = 1000) String feedback, Boolean takeDown) {}
    public record AdminUserDetail(Long id, String name, String email, String phone, String bio, String role, String status,
                                  String preferredLanguage, String interfaceLanguage, String theme, int fontSize,
                                  boolean emailNotifications, Instant createdAt, Instant lastLoginAt, Instant deactivatedAt,
                                  long bookmarks, long storiesStarted, long activeSessions, long reportsFiled,
                                  long reportsAccepted, long reportsDeclined, List<ReportDto> reports) {}
}
