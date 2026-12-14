package com.talesphere;

import com.talesphere.security.RateLimitFilter;
import com.talesphere.service.MediaService;
import com.talesphere.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MediaAndRateLimitTest {
    @Test void detectsRealImageTypesFromBytes() {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
        byte[] webp = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};
        byte[] exe = {'M', 'Z', 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        assertEquals("image/png", MediaService.detect(png));
        assertEquals("image/jpeg", MediaService.detect(jpg));
        assertEquals("image/webp", MediaService.detect(webp));
        assertNull(MediaService.detect(exe));
        assertNull(MediaService.detect(new byte[3]));
    }

    @Test void refreshTokenHashIsStableAndNotTheToken() {
        assertEquals(RefreshTokenService.hash("abc"), RefreshTokenService.hash("abc"));
        assertNotEquals("abc", RefreshTokenService.hash("abc"));
        assertEquals(64, RefreshTokenService.hash("abc").length());
    }

    @Test void rateLimiterBlocksAfterMaxWithinWindow() {
        RateLimitFilter f = new RateLimitFilter(3, 60_000);
        long t = 1_000_000L;
        assertTrue(f.allow("ip/login", t));
        assertTrue(f.allow("ip/login", t + 1));
        assertTrue(f.allow("ip/login", t + 2));
        assertFalse(f.allow("ip/login", t + 3));
        assertTrue(f.allow("ip/login", t + 61_000));
        assertTrue(f.allow("other/login", t));
    }
}
