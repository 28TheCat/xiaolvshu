package com.xiaohongshu.search.canal;

import com.alibaba.otter.canal.protocol.CanalEntry.Entry;

/** Handles one Canal row-change event. Throwing an exception prevents its batch from being acknowledged. */
@FunctionalInterface
public interface CanalChangeHandler {
    void handle(Entry entry) throws Exception;
}
