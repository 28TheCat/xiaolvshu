package com.xiaohongshu.note.model.vo;

import lombok.Data;

/** 已发布笔记列表中的笔记卡片。 */
@Data
public class PublishedNoteItemVO {

    private Long noteId;
    private Integer type;
    private String cover;
    private String videoUri;
    private String title;
    private Long creatorId;
    private String nickname;
    private String avatar;
    private String likeTotal;
}
