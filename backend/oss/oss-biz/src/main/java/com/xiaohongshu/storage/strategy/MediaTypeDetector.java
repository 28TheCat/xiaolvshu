package com.xiaohongshu.storage.strategy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.springframework.web.multipart.MultipartFile;

/** 通过文件头签名识别允许上传的图片和视频类型。 */
public enum MediaTypeDetector {
    JPEG("image/jpeg", 0, 0xff, 0xd8, 0xff),
    PNG("image/png", 0, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a),
    GIF("image/gif", 0, "GIF8"),
    WEBP("image/webp", 8, "WEBP"),
    MOV("video/quicktime", 4, "ftypqt  "),
    MP4("video/mp4", 4, "ftyp"),
    AVI("video/x-msvideo", 8, "AVI "),
    WMV("video/x-ms-wmv", 0, 0x30, 0x26, 0xb2, 0x75, 0x8e, 0x66, 0xcf, 0x11,
            0xa6, 0xd9, 0x00, 0xaa, 0x00, 0x62, 0xce, 0x6c),
    FLV("video/x-flv", 0, "FLV\u0001"),
    WEBM("video/webm", 0, 0x1a, 0x45, 0xdf, 0xa3);

    private final String contentType;
    private final int offset;
    private final byte[] signature;

    MediaTypeDetector(String contentType, int offset, int... signature) {
        this.contentType = contentType;
        this.offset = offset;
        this.signature = new byte[signature.length];
        for (int i = 0; i < signature.length; i++) {
            this.signature[i] = (byte) signature[i];
        }
    }

    MediaTypeDetector(String contentType, int offset, String signature) {
        this.contentType = contentType;
        this.offset = offset;
        this.signature = signature.getBytes(StandardCharsets.US_ASCII);
    }

    /** 根据文件内容识别指定媒体类别的 MIME 类型；无法识别时返回 {@code null}。 */
    public static String detect(MultipartFile file, String mediaCategory) throws IOException {
        try (var stream = file.getInputStream()) {
            byte[] header = stream.readNBytes(64);
            return Arrays.stream(values())
                    .filter(type -> type.contentType.startsWith(mediaCategory) && type.matches(header))
                    .map(type -> type.contentType).findFirst().orElse(null);
        }
    }

    /** 判断 MIME 类型是否属于本检测器支持的媒体类型。 */
    public static boolean allows(String contentType) {
        return Arrays.stream(values()).anyMatch(type -> type.contentType.equals(contentType));
    }

    private boolean matches(byte[] header) {
        int end = offset + signature.length;
        return header.length >= end && Arrays.equals(header, offset, end, signature, 0, signature.length)
                && ((this != WEBP && this != AVI) || Arrays.equals(header, 0, 4, RIFF, 0, 4));
    }

    private static final byte[] RIFF = "RIFF".getBytes(StandardCharsets.US_ASCII);
}
