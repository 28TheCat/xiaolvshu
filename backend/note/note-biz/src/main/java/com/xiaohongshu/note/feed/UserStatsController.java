package com.xiaohongshu.note.feed;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/users")
public class UserStatsController {
    private final NoteDOMapper notes;
    private final FollowingRelationClient relations;

    public UserStatsController(NoteDOMapper notes, FollowingRelationClient relations) {
        this.notes = notes;
        this.relations = relations;
    }

    @GetMapping("/{userId}/stats")
    public Response<Map<String, Long>> stats(@PathVariable Long userId) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户 ID 无效");
        }
        Response<Map<String, Long>> relationship = relations.relationshipStats(userId);
        if (relationship == null || !relationship.isSuccess() || relationship.getData() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "无法读取用户关系统计");
        }
        long follows = relationship.getData().getOrDefault("followingTotal", 0L);
        long fans = relationship.getData().getOrDefault("fansTotal", 0L);
        long engagements = notes.countPublicEngagementForCreator(userId);
        return Response.success(Map.of("followingTotal", follows, "fansTotal", fans,
                "likeAndCollectTotal", engagements));
    }
}
