package com.xiaohongshu.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.storage.api.FileFeignApi;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.config.import-check.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "storage.type=memory",
        "minio.access-key=${UNCONFIGURED_TEST_MINIO_ACCESS_KEY}"
})
@AutoConfigureMockMvc
@Import(ObjectStorageIntegrationTest.MemoryStorageConfig.class)
class ObjectStorageIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void registersFileFeignApi(@Autowired ApplicationContext context) {
        assertThat(context.getBeansOfType(FileFeignApi.class)).hasSize(1);
    }

    @Test
    void servesUploadsAndDownloadsWithAnAdditionalProvider() throws Exception {
        byte[] payload = {0, 1, 2, (byte) 0xff};
        var upload = mvc.perform(multipart("/objects").file(
                        new MockMultipartFile("file", "example.bin", "application/octet-stream", payload)))
                .andExpect(status().isOk())
                .andReturn();
        UUID key = UUID.fromString(json.readTree(upload.getResponse().getContentAsString())
                .path("data").path("key").asText());

        var download = mvc.perform(get("/objects/{key}", key))
                .andExpect(request().asyncStarted())
                .andReturn();
        mvc.perform(asyncDispatch(download))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment"))
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(payload));
    }

    @Test
    void validatesAndServesUploadedMediaByByteRange() throws Exception {
        var spoofed = new MockMultipartFile("file", "unsafe.png", "image/png", "<html>".getBytes());
        mvc.perform(multipart("/upload/single").file(spoofed))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.success").value(false));

        byte[] png = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        var imageUpload = mvc.perform(multipart("/upload/single")
                        .file(new MockMultipartFile("file", "example.png", "image/png", png)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andReturn();
        var imageData = json.readTree(imageUpload.getResponse().getContentAsString()).path("data");
        String imagePath = imageData.path("url").asText().substring("/api".length());
        var image = mvc.perform(get(imagePath)).andExpect(request().asyncStarted()).andReturn();
        mvc.perform(asyncDispatch(image)).andExpect(status().isOk())
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(png));

        byte[] mp4 = {0, 0, 0, 12, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
        var upload = mvc.perform(multipart("/upload/video")
                        .file(new MockMultipartFile("file", "example.mp4", "application/octet-stream", mp4))
                        .file(new MockMultipartFile("thumbnail", "cover.png", "image/png", png)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andReturn();
        var data = json.readTree(upload.getResponse().getContentAsString()).path("data");
        String path = data.path("url").asText().substring("/api".length());
        String cover = data.path("coverUrl").asText().substring("/api".length());

        var video = mvc.perform(get(path).header(HttpHeaders.RANGE, "bytes=4-7"))
                .andExpect(request().asyncStarted()).andReturn();
        mvc.perform(asyncDispatch(video)).andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 4-7/12"))
                .andExpect(content().contentType("video/mp4")).andExpect(content().bytes(new byte[]{'f', 't', 'y', 'p'}));
        mvc.perform(get(path).header(HttpHeaders.RANGE, "bytes=12-"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes */12"));
        var thumbnail = mvc.perform(get(cover)).andExpect(request().asyncStarted()).andReturn();
        mvc.perform(asyncDispatch(thumbnail)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG)).andExpect(content().bytes(png));
    }

    @TestConfiguration
    static class MemoryStorageConfig {
        @Bean
        FileStorageStrategy memoryStorage() {
            return new FileStorageStrategy() {
                private final Map<String, StoredFile> files = new ConcurrentHashMap<>();

                @Override
                public String provider() {
                    return "memory";
                }

                @Override
                public void put(String key, InputStream content, long size, String contentType) throws IOException {
                    files.put(key, new StoredFile(content.readAllBytes(), contentType));
                }

                @Override
                public Metadata stat(String key) throws FileNotFoundException {
                    var file = files.get(key);
                    if (file == null) throw new FileNotFoundException();
                    return new Metadata(file.bytes().length, file.contentType());
                }

                @Override
                public InputStream open(String key, ByteRange range) {
                    byte[] bytes = files.get(key).bytes();
                    return new ByteArrayInputStream(range == null ? bytes
                            : Arrays.copyOfRange(bytes, (int) range.start(), (int) range.end() + 1));
                }

                @Override
                public void delete(String key) {
                    files.remove(key);
                }
            };
        }

        private record StoredFile(byte[] bytes, String contentType) {}
    }

    @Test
    void preparesImmutableCoverAndKeepsOriginalMedia() throws Exception {
        var buffer = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(900, 1200, BufferedImage.TYPE_INT_RGB), "png", buffer);
        byte[] original = buffer.toByteArray();
        var upload = mvc.perform(multipart("/upload/single")
                        .file(new MockMultipartFile("file", "original.png", "image/png", original)))
                .andExpect(status().isOk()).andReturn();
        String url = json.readTree(upload.getResponse().getContentAsString()).path("data").path("url").asText();
        var prepare = post(FileFeignApi.PREPARE_COVER).contentType(MediaType.TEXT_PLAIN).content(url);
        var first = mvc.perform(prepare).andExpect(status().isOk()).andReturn();
        String id = json.readTree(first.getResponse().getContentAsString()).path("data").asText();
        assertThat(id).matches("[0-9a-f]{64}");
        mvc.perform(prepare).andExpect(jsonPath("$.data").value(id));

        String thumbnail = "/media/cover-v1/" + id + ".jpg";
        mvc.perform(head(thumbnail)).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("immutable")));
        var download = mvc.perform(get(thumbnail)).andExpect(request().asyncStarted()).andReturn();
        var image = mvc.perform(asyncDispatch(download)).andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage cover = ImageIO.read(new ByteArrayInputStream(image));
        assertThat(cover.getWidth()).isEqualTo(480);
        assertThat(cover.getHeight()).isEqualTo(640);

        var originalDownload = mvc.perform(get(url.substring("/api".length()))).andReturn();
        mvc.perform(asyncDispatch(originalDownload)).andExpect(content().bytes(original));
        mvc.perform(post(FileFeignApi.PREPARE_COVER).contentType(MediaType.TEXT_PLAIN)
                .content("http://127.0.0.1/image")).andExpect(jsonPath("$.data").doesNotExist());
    }
}
