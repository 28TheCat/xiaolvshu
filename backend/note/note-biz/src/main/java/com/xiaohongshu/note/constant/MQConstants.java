package com.xiaohongshu.note.constant;

/** RocketMQ topics used by the note service. */
public final class MQConstants {

    public static final String TOPIC_NOTE_LIKE_UNLIKE = "NoteUnlikeTopic";
    /** DB writer consumer group; the count service uses a separate group on this topic. */
    public static final String GROUP_NOTE_LIKE_UNLIKE = "xiaohashu_note_group_" + TOPIC_NOTE_LIKE_UNLIKE;

    /** Note publish/delete events used by count and alignment services. */
    public static final String TOPIC_NOTE_OPERATE = "NoteOperateTopic";

    /** Note detail cache invalidation topic. */
    public static final String TOPIC_DELETE_NOTE_LOCAL_CACHE = "DeleteNoteLocalCacheTopic";
    public static final String GROUP_DELETE_NOTE_LOCAL_CACHE = "xiaohashu_note_group_" + TOPIC_DELETE_NOTE_LOCAL_CACHE;

    /** Delayed second cache invalidation after note updates. */
    public static final String TOPIC_DELAY_DELETE_NOTE_REDIS_CACHE = "DelayDeleteNoteRedisCacheTopic";
    public static final String GROUP_DELAY_DELETE_NOTE_REDIS_CACHE =
            "xiaohashu_note_group_" + TOPIC_DELAY_DELETE_NOTE_REDIS_CACHE;

    /** RocketMQ 4.x delay level 3 delivers after 10 seconds. */
    public static final int NOTE_CACHE_INVALIDATION_DELAY_LEVEL = 3;

    /** Async producer send timeout in milliseconds. */
    public static final long NOTE_CACHE_INVALIDATION_SEND_TIMEOUT_MS = 3000L;

    private MQConstants() {
    }
}
