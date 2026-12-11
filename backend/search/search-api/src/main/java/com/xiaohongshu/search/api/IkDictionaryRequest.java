package com.xiaohongshu.search.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Full replacement payload for the custom IK dictionary. */
public record IkDictionaryRequest(
        @NotNull @Size(max = 20000) List<@NotBlank @Size(max = 128) String> words) {
}
