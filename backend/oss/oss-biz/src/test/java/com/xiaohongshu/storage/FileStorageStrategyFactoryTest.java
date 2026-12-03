package com.xiaohongshu.storage;

import java.util.List;

import com.xiaohongshu.storage.factory.FileStorageStrategyFactory;
import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FileStorageStrategyFactoryTest {
    @Test
    void selectsByProviderAndRejectsUnknownProvider() {
        FileStorageStrategy minio = strategy("minio");
        FileStorageStrategy another = strategy("another");
        var factory = new FileStorageStrategyFactory(List.of(minio, another));

        assertThat(factory.getStrategy("minio")).isSameAs(minio);
        assertThat(factory.getStrategy("another")).isSameAs(another);
        assertThatThrownBy(() -> factory.getStrategy("missing"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("missing");
    }

    @Test
    void rejectsDuplicateProviderNames() {
        assertThatThrownBy(() -> new FileStorageStrategyFactory(List.of(strategy("minio"), strategy("minio"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate file storage provider: minio");
    }

    private static FileStorageStrategy strategy(String provider) {
        var strategy = mock(FileStorageStrategy.class);
        when(strategy.provider()).thenReturn(provider);
        return strategy;
    }
}
