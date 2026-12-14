package com.talesphere.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.talesphere.entity.MediaAsset;
import com.talesphere.exception.ApiException;
import com.talesphere.repository.MediaAssetRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Uploads images to Cloudinary using a signed REST upload (no SDK). The browser-supplied file name and MIME type
 * are ignored: the real type is detected from the file's magic bytes.
 */
@Service
public class MediaService {
    private final MediaAssetRepository repo;
    private final String cloud, key, secret, folder;
    private final long maxBytes;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public MediaService(MediaAssetRepository repo, @Value("${app.cloudinary.cloud-name}") String cloud,
                        @Value("${app.cloudinary.api-key}") String key, @Value("${app.cloudinary.api-secret}") String secret,
                        @Value("${app.cloudinary.folder}") String folder, @Value("${app.media.max-bytes}") long maxBytes) {
        this.repo = repo; this.cloud = cloud; this.key = key; this.secret = secret; this.folder = folder; this.maxBytes = maxBytes;
    }

    /** Returns the image MIME type detected from the first bytes, or null when it is not JPEG, PNG, GIF or WebP. */
    public static String detect(byte[] b) {
        if (b == null || b.length < 12) return null;
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G' && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) return "image/png";
        if (b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8') return "image/gif";
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "image/webp";
        return null;
    }

    public boolean configured() { return !cloud.isBlank() && !key.isBlank() && !secret.isBlank(); }

    public MediaAsset upload(MultipartFile file, Long uploaderId) {
        if (!configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Image uploads are not configured. Set the CLOUDINARY_* environment variables.");
        if (file == null || file.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Choose an image file.");
        if (file.getSize() > maxBytes) throw new ApiException(HttpStatus.BAD_REQUEST, "Image is too large (max " + (maxBytes / 1024) + " KB). Compress it first.");
        byte[] data;
        try { data = file.getBytes(); } catch (IOException e) { throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read the file."); }
        String mime = detect(data);
        if (mime == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG, WebP or GIF images are allowed.");
        try {
            String ts = String.valueOf(System.currentTimeMillis() / 1000);
            String signature = sha1("folder=" + folder + "&timestamp=" + ts + secret);
            String boundary = "----ts" + UUID.randomUUID();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            field(out, boundary, "api_key", key); field(out, boundary, "timestamp", ts);
            field(out, boundary, "folder", folder); field(out, boundary, "signature", signature);
            out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"upload\"\r\nContent-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(data);
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.cloudinary.com/v1_1/" + cloud + "/image/upload"))
                    .timeout(Duration.ofSeconds(60)).header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new ApiException(HttpStatus.BAD_GATEWAY, "Image service rejected the upload.");
            JsonNode n = mapper.readTree(res.body());
            MediaAsset m = new MediaAsset();
            m.publicId = n.get("public_id").asText(); m.secureUrl = n.get("secure_url").asText();
            m.bytes = n.path("bytes").asLong(); m.width = n.path("width").asInt(); m.height = n.path("height").asInt();
            m.resourceType = n.path("resource_type").asText("image"); m.uploadedBy = uploaderId;
            return repo.save(m);
        } catch (ApiException e) { throw e;
        } catch (Exception e) { throw new ApiException(HttpStatus.BAD_GATEWAY, "Image upload failed. Please try again."); }
    }

    /** Removes the image from Cloudinary (signed destroy), then from the local library. "not found" counts as success. */
    public void delete(MediaAsset m) {
        if (!configured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Image service is not configured. Set the CLOUDINARY_* environment variables.");
        try {
            String ts = String.valueOf(System.currentTimeMillis() / 1000);
            String signature = sha1("invalidate=true&public_id=" + m.publicId + "&timestamp=" + ts + secret);
            String boundary = "----ts" + UUID.randomUUID();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            field(out, boundary, "api_key", key); field(out, boundary, "timestamp", ts);
            field(out, boundary, "public_id", m.publicId); field(out, boundary, "invalidate", "true");
            field(out, boundary, "signature", signature);
            out.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.cloudinary.com/v1_1/" + cloud + "/image/destroy"))
                    .timeout(Duration.ofSeconds(30)).header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) throw new ApiException(HttpStatus.BAD_GATEWAY, "Image service could not delete this image.");
            String result = mapper.readTree(res.body()).path("result").asText("");
            if (!result.equals("ok") && !result.equals("not found"))
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Image service could not delete this image.");
            repo.delete(m);
        } catch (ApiException e) { throw e;
        } catch (Exception e) { throw new ApiException(HttpStatus.BAD_GATEWAY, "Image delete failed. Please try again."); }
    }

    private static void field(ByteArrayOutputStream o, String b, String name, String value) throws IOException {
        o.write(("--" + b + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n").getBytes(StandardCharsets.UTF_8));
    }
    private static String sha1(String s) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(s.getBytes(StandardCharsets.UTF_8)));
    }
}
