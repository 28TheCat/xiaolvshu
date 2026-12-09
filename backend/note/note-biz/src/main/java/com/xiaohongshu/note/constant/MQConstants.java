package com.xiaohongshu.note.constant;

/** RocketMQ topics used by the note service. */
public final class MQConstants {

    /** Note detail cache invalidation topic. */
    public static final String TOPIC_DELETE_NOTE_LOCAL_CACHE = "DeleteNoteLocalCacheTopic";

    /** Delayed second cache invalidation after note updates. */
    public static final String TOPIC_DELAY_DELETE_NOTE_REDIS_CACHE = "DelayDeleteNoteRedisCacheTopic";

    /** RocketMQ 4.x delay level 3 delivers after 10 seconds. */
    public static final int NOTE_CACHE_INVALIDATION_DELAY_LEVEL = 3;

    /** Async producer send timeout in milliseconds. */
    public static final long NOTE_CACHE_INVALIDATION_SEND_TIMEOUT_MS = 3000L;

    private MQConstants() {
    }
}
