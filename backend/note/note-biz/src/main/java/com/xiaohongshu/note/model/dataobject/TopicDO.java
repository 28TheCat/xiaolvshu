package com.xiaohongshu.note.model.dataobject;

import java.time.LocalDateTime;

/** 笔记话题持久化对象，对应数据库中的话题记录。 */
public class TopicDO {
    /** 话题主键。 */
    private Long id;

    /** 话题名称。 */
    private String name;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 最近更新时间。 */
    private LocalDateTime updateTime;

    /** 是否已逻辑删除。 */
    private Boolean isDeleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? null : name.trim();
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Boolean getIsDeleted() {
        return isDeleted;
    }

    public void setIsDeleted(Boolean isDeleted) {
        this.isDeleted = isDeleted;
    }
}
