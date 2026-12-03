package com.xiaohongshu.storage;

import java.util.Map;
import java.util.UUID;
import com.xiaohongshu.storage.factory.FileProcessingStrategyFactory;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/objects")
class ObjectStorageController {
    private final ObjectStorage storage;
    private final FileProcessingStrategy binaryProcessing;

    ObjectStorageController(ObjectStorage storage, FileProcessingStrategyFactory factory) {
        this.storage = storage;
        this.binaryProcessing = factory.getStrategy(FileProcessingTypes.BINARY);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Map<String, String> upload(@RequestParam("file") MultipartFile file) throws Exception {
        String contentType = binaryProcessing.validate(file);
        String key = UUID.randomUUID().toString();
        try (var stream = file.getInputStream()) {
            storage.put(key, stream, file.getSize(), contentType);
        }
        return Map.of("key", key);
    }

    @GetMapping("/{key}")
    ResponseEntity<StreamingResponseBody> download(@PathVariable UUID key) throws Exception {
        var stream = storage.open(key.toString(), null);
        StreamingResponseBody body = output -> {
            try (stream) {
                stream.transferTo(output);
            }
        };
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment").body(body);
    }
}
