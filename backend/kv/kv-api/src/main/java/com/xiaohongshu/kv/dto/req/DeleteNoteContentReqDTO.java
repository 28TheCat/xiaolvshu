package com.xiaohongshu.kv.dto.req;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;

public class DeleteNoteContentReqDTO {

    @NotNull(message = "笔记内容 UUID 不能为空")
    private UUID uuid;

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }
}
