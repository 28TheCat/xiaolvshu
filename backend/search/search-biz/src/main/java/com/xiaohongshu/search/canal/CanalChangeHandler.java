package com.xiaohongshu.search.canal;

import com.alibaba.otter.canal.protocol.CanalEntry.Entry;

/**
 * Canal 行级变更事件处理器接口。
 *
 * <p>用于处理单条数据库 Binlog 行变更事件（{@link Entry}）。
 * 若处理过程中抛出异常，将阻止当前批次被 ack 确认，从而触发重新投递。
 */
@FunctionalInterface
public interface CanalChangeHandler {

    /**
     * 处理单条 Canal 行变更记录。
     *
     * @param entry Canal 解析后的 Binlog 变更条目
     * @throws Exception 当解析或同步索引失败时抛出，阻止批次 ack
     */
    void handle(Entry entry) throws Exception;
}
