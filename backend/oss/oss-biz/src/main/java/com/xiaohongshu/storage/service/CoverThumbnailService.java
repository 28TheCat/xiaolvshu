package com.xiaohongshu.storage.service;

import com.aliyun.oss.OSSException;
import com.xiaohongshu.storage.model.ObjectStorage;
import com.xiaohongshu.storage.dto.CoverThumbnail;
import io.minio.errors.ErrorResponseException;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.stereotype.Service;

@Service
public class CoverThumbnailService {
    private static final int MAX_INPUT_BYTES = 10 * 1024 * 1024;
    private static final long MAX_INPUT_PIXELS = 40_000_000;
    private static final int WIDTH = 480;
    private static final int HEIGHT = 720;
    private static final String JPEG = "image/jpeg";
    private final FileStorageService storage;

    public CoverThumbnailService(FileStorageService storage) {
        this.storage = storage;
    }

    public String prepare(String source) throws Exception {
        CoverThumbnail cover = CoverThumbnail.from(source);
        if (cover == null) return null;

        ObjectStorage target = storage.snapshot();
        String key = key(cover.id());
        try {
            target.stat(key);
            return cover.id();
        } catch (Exception failure) {
            if (!isMissing(failure)) throw failure;
        }

        byte[] sourceBytes;
        if (cover.mediaId() != null) {
            String original = "media/" + cover.mediaId();
            try (InputStream input = target.open(original, null)) {
                sourceBytes = boundedRead(input);
            }
        } else {
            sourceBytes = download(cover);
        }
        byte[] jpeg = resize(sourceBytes);
        if (jpeg == null) return null;
        try (var stream = new ByteArrayInputStream(jpeg)) {
            target.put(key, stream, jpeg.length, JPEG);
        }
        return cover.id();
    }

    public record Download(long size, InputStream stream) {}

    public Download open(String id, boolean head) throws Exception {
        ObjectStorage target = storage.snapshot();
        String key = key(id);
        long size = target.stat(key).size();
        return new Download(size, head ? null : target.open(key, null));
    }

    private static String key(String id) {
        return "media/cover-v1/" + id + ".jpg";
    }

    private static boolean isMissing(Exception failure) {
        if (failure instanceof FileNotFoundException) return true;
        if (failure instanceof ErrorResponseException minio) {
            return "NoSuchKey".equals(minio.errorResponse().code());
        }
        return failure instanceof OSSException oss && "NoSuchKey".equals(oss.getErrorCode());
    }

    private static byte[] download(CoverThumbnail cover) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) cover.externalImage().toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(3_000);
        connection.setReadTimeout(4_000);
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Cover source did not return a successful response");
            }
            try (InputStream input = connection.getInputStream()) {
                return boundedRead(input);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static byte[] boundedRead(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes(MAX_INPUT_BYTES + 1);
        if (bytes.length > MAX_INPUT_BYTES) throw new IOException("Cover exceeds the byte limit");
        return bytes;
    }

    static byte[] resize(byte[] original) throws IOException {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(original))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return null;
            var reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > MAX_INPUT_PIXELS) return null;

                double scale = Math.min(1, Math.min(WIDTH / (double) width, HEIGHT / (double) height));
                int step = Math.max(1, (int) (1 / scale));
                var params = reader.getDefaultReadParam();
                params.setSourceSubsampling(step, step, 0, 0);
                BufferedImage decoded = reader.read(0, params);
                BufferedImage cover = new BufferedImage(Math.max(1, (int) Math.round(width * scale)),
                        Math.max(1, (int) Math.round(height * scale)), BufferedImage.TYPE_INT_RGB);
                var graphics = cover.createGraphics();
                try {
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(0, 0, cover.getWidth(), cover.getHeight());
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(decoded, 0, 0, cover.getWidth(), cover.getHeight(), null);
                } finally {
                    graphics.dispose();
                }
                return encode(cover);
            } finally {
                reader.dispose();
            }
        }
    }

    private static byte[] encode(BufferedImage cover) throws IOException {
        var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        var bytes = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            var settings = writer.getDefaultWriteParam();
            settings.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            settings.setCompressionQuality(0.76f);
            writer.write(null, new IIOImage(cover, null, null), settings);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
