package com.xiaohongshu.user.model.dataobject;

import java.time.LocalDateTime;

public class TFans {
    private Long id;

    private Long userId;

    private Long fansUserId;

    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getFansUserId() {
        return fansUserId;
    }

    public void setFansUserId(Long fansUserId) {
        this.fansUserId = fansUserId;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}