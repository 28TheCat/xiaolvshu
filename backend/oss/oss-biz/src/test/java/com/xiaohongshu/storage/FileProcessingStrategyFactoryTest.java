package com.xiaohongshu.storage.strategy.impl;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.xiaohongshu.storage.factory.FileProcessingStrategyFactory;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileProcessingStrategyFactoryTest {
    private final FileProcessingStrategy binary = new BinaryFileProcessingStrategy();
    private final FileProcessingStrategy image = new ImageFileProcessingStrategy();
    private final FileProcessingStrategy video = new VideoFileProcessingStrategy();

    @Test
    void registersAdditionalStrategiesAndRejectsDuplicateOrUnknownTypes() {
        var additional = new FileProcessingStrategy() {
            @Override
            public String type() {
                return "document";
            }

            @Override
            public String validate(MultipartFile file) {
                return "application/pdf";
            }
        };
        var factory = new FileProcessingStrategyFactory(List.of(binary, image, video, additional));

        assertThat(factory.getStrategy("document")).isSameAs(additional);
        assertThatThrownBy(() -> factory.getStrategy("unknown"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FileProcessingStrategyFactory(List.of(binary, binary)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("binary");
    }

    @Test
    void resolvesContentTypesFromBytesInsteadOfClientMetadata() throws Exception {
        byte[] pngHeader = {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a};
        var png = new MockMultipartFile("file", "fake.mp4", "video/mp4", pngHeader);
        var mp4 = new MockMultipartFile("file", "fake.png", "image/png",
                "0000ftypisom".getBytes(StandardCharsets.US_ASCII));

        assertThat(binary.validate(png)).isEqualTo("application/octet-stream");
        assertThat(image.validate(png)).isEqualTo("image/png");
        assertThat(video.validate(mp4)).isEqualTo("video/mp4");
        assertThatThrownBy(() -> video.validate(png))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE));
    }

    @Test
    void preservesSizeLimitsForEveryUploadType() {
        assertSizeLimit(binary, 20);
        assertSizeLimit(image, 10);
        assertSizeLimit(video, 100);
    }

    private static void assertSizeLimit(FileProcessingStrategy strategy, int maxMiB) {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getSize()).thenReturn(maxMiB * 1024L * 1024 + 1);
        assertThatThrownBy(() -> strategy.validate(file))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));
    }
}
