package com.xiaohongshu.note.mapper;

import com.xiaohongshu.note.model.dataobject.NoteDO;
import com.xiaohongshu.note.feed.FeedEngagementRow;
import com.xiaohongshu.note.model.dataobject.UserInteractionNoteRow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.apache.ibatis.annotations.Select;
import java.util.List;

/** 笔记元数据的数据访问接口。 */
public interface NoteDOMapper {
    List<NoteDO> selectPublicCoversBefore(@Param("beforeId") long beforeId, @Param("limit") int limit);

    /** 按主键删除笔记元数据。 */
    int deleteByPrimaryKey(Long id);

    /** 插入完整笔记元数据。 */
    int insert(NoteDO row);

    /** 仅插入非空字段，适用于依赖数据库默认值的场景。 */
    int insertSelective(NoteDO row);

    /** 按主键查询笔记元数据。 */
    NoteDO selectByPrimaryKey(Long id);

    NoteDO lockById(@Param("id") long id);
    NoteDO lockByContentUuid(@Param("uuid") String uuid);

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Insert("INSERT INTO t_note_content_gc (uuid) VALUES (#{uuid})")
    void reserveVersion(@Param("uuid") String uuid);

    @Insert("INSERT INTO t_note_content_gc (uuid) VALUES (#{uuid})")
    void retireVersion(@Param("uuid") String uuid);

    @Delete("DELETE FROM t_note_content_gc WHERE uuid=#{uuid}")
    int claimVersion(@Param("uuid") String uuid);

    List<NoteDO> selectAuditQueue(@Param("offset") int offset, @Param("limit") int limit,
            @Param("status") Integer status);

    long countAuditQueue(@Param("status") Integer status);

    NoteDO selectAnyById(@Param("id") long id);

    /** 根据正文 UUID 查询关联的笔记元数据。 */
    NoteDO selectByContentUuid(@Param("contentUuid") String contentUuid);

    /** 按主键游标倒序查询指定用户的非删除笔记。 */
    List<NoteDO> selectMineByCursor(@Param("creatorId") long creatorId,
            @Param("cursor") Long cursor, @Param("limit") int limit);

    /** 按主键游标倒序查询指定作者已发布的笔记。 */
    List<NoteDO> selectPublishedByCreatorCursor(@Param("creatorId") long creatorId,
            @Param("cursor") Long cursor, @Param("limit") int limit);

    /** 按发布时间查询公开、已审核通过的推荐候选笔记。 */
    List<NoteDO> selectFeedCandidates(@Param("limit") int limit);

    List<NoteDO> selectFollowingFeed(@Param("creatorIds") List<Long> creatorIds,
            @Param("offset") long offset, @Param("limit") int limit);

    long countFollowingFeed(@Param("creatorIds") List<Long> creatorIds);

    long countPublicEngagementForCreator(@Param("creatorId") long creatorId);

    /** 重新校验推荐快照中的笔记当前仍然公开且审核通过。 */
    List<Long> selectVisibleFeedCandidateIds(@Param("ids") List<Long> ids);

    /** 批量查询推荐候选的互动计数。 */
    List<FeedEngagementRow> selectFeedEngagement(@Param("ids") List<Long> ids);

    /** 按近期点赞与收藏行为统计用户的主题兴趣。 */
    List<String> selectUserInterestedTopics(@Param("userId") long userId);

    /** Page through a user's active likes, newest interactions first. */
    List<UserInteractionNoteRow> selectUserLikedNotes(@Param("userId") long userId,
            @Param("offset") int offset, @Param("limit") int limit);

    long countUserLikedNotes(@Param("userId") long userId);

    /** Page through a user's active collections, newest interactions first. */
    List<UserInteractionNoteRow> selectUserCollectedNotes(@Param("userId") long userId,
            @Param("offset") int offset, @Param("limit") int limit);

    long countUserCollectedNotes(@Param("userId") long userId);

    /** 按主键更新非空字段。 */
    int updateByPrimaryKeySelective(NoteDO row);

    /** 更新指定笔记的可见性。 */
    int updateVisibleOnlyMe(NoteDO row);

    /** 更新笔记置顶状态，仅允许作者操作正常状态的笔记。 */
    int updateTopStatus(NoteDO row);

    /** 查询作者当前所有置顶笔记，供更新后清理详情缓存。 */
    List<Long> selectTopNoteIdsByCreator(@Param("creatorId") long creatorId);

    int transitionStatus(@Param("id") long id, @Param("from") int from, @Param("to") int to,
            @Param("reason") String reason);

    @Insert("<script>INSERT INTO t_note_mention (note_id, user_id) VALUES "
            + "<foreach collection='userIds' item='userId' separator=','>(#{noteId},#{userId})</foreach></script>")
    int insertMentions(@Param("noteId") long noteId, @Param("userIds") List<Long> userIds);

    @Select("SELECT user_id FROM t_note_mention WHERE note_id = #{noteId} ORDER BY user_id")
    List<Long> selectMentionUserIds(@Param("noteId") long noteId);

    /** 按主键更新全部字段。 */
    int updateByPrimaryKey(NoteDO row);
}
