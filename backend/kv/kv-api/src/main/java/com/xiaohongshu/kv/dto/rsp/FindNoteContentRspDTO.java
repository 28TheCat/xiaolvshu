package com.xiaohongshu.kv.dto.rsp;

import java.util.UUID;

public class FindNoteContentRspDTO {

    /** 正文记录 UUID */
    private UUID uuid;

    /**
     * 笔记内容
     */
    private String content;

    public UUID getUuid() {
        return uuid;
    }

    public void setUuid(UUID uuid) {
        this.uuid = uuid;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
