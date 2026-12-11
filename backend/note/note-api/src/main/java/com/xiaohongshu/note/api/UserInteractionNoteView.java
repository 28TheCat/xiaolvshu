package com.xiaohongshu.note.api;

import java.time.LocalDateTime;

/** Public note card with the interaction state that placed it in a user list. */
public record UserInteractionNoteView(
        Long noteId, Integer type, String cover, String videoUri, String title, Long creatorId,
        String nickname, String avatar, Long likeTotal, Long collectTotal, Long commentTotal,
        Boolean liked, Boolean collected, Boolean isTop, Integer visible, Integer status,
        LocalDateTime createTime) { }
