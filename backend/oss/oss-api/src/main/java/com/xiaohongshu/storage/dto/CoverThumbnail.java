package com.xiaohongshu.storage.dto;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/** Shared description of an immutable cover image. */
public record CoverThumbnail(String id, String mediaId, URI externalImage) {
    private static final String UNSPLASH_HOST = "images.unsplash.com";
    private static final Pattern MEDIA = Pattern.compile(
            "/api/media/([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})");
    private static final Pattern UNSPLASH_PATH = Pattern.compile("/photo-[a-zA-Z0-9-]{1,100}");

    public static CoverThumbnail from(String source) {
        if (source == null || source.isBlank()) return null;
        String value = source.strip();
        var media = MEDIA.matcher(value);
        if (media.matches()) {
            return new CoverThumbnail(digest(value), media.group(1), null);
        }
        try {
            URI original = URI.create(value);
            if (!"https".equalsIgnoreCase(original.getScheme()) || !UNSPLASH_HOST.equalsIgnoreCase(original.getHost())
                    || original.getPort() != -1 || original.getUserInfo() != null || original.getRawPath() == null
                    || !UNSPLASH_PATH.matcher(original.getRawPath()).matches()) {
                return null;
            }
            String image = "https://" + UNSPLASH_HOST + original.getRawPath();
            return new CoverThumbnail(digest(value), null, URI.create(image + "?fit=max&w=480&h=720&q=76&fm=jpg"));
        } catch (IllegalArgumentException invalidUri) {
            return null;
        }
    }

    public static String path(String id) {
        return "/api/media/cover-v1/" + id + ".jpg";
    }

    private static String digest(String source) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }
}
