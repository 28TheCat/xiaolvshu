package com.xiaohongshu.count.service;

import com.xiaohongshu.count.mapper.NoteCommentCountMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 根据 t_comment 的实际记录数校准一级评论的二级评论计数。 */
@Service
public class ChildCommentCountService {

    private final NoteCommentCountMapper mapper;

    public ChildCommentCountService(NoteCommentCountMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 按一级评论分组后直接统计 t_comment，重复消息会得到相同结果。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<Long, Long> apply(List<ChildCommentCountEvent> events) {
        Map<Long, List<ChildCommentCountEvent>> byParent = new LinkedHashMap<>();
        for (ChildCommentCountEvent event : events) {
            if (event.commentId() == null || event.commentId() <= 0
                    || event.noteId() == null || event.noteId() <= 0
                    || event.parentCommentId() == null || event.parentCommentId() <= 0) {
                throw new IllegalArgumentException("二级评论计数事件字段无效");
            }
            byParent.computeIfAbsent(event.parentCommentId(), ignored -> new ArrayList<>()).add(event);
        }

        Map<Long, Long> totals = new LinkedHashMap<>();
        for (Map.Entry<Long, List<ChildCommentCountEvent>> entry : byParent.entrySet()) {
            Long parentId = entry.getKey();
            Long total = mapper.countChildCommentsByParentId(parentId);
            if (total == null) {
                throw new IllegalStateException("读取二级评论总数失败: " + parentId);
            }
            if (mapper.setChildCommentTotal(parentId, total) != 1) {
                throw new IllegalStateException("二级评论计数对应的一级评论不存在: " + parentId);
            }
            totals.put(parentId, total);
        }
        return totals;
    }

    public record ChildCommentCountEvent(Long noteId, Long commentId, Byte level, Long parentCommentId) {
    }
}
