package com.xiaohongshu.note.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;

/**
 * 笔记点赞关系及计数持久化 Mapper。
 *
 * <p>提供用户点赞记录查询、行级悲观锁（{@code FOR UPDATE}）、批量幂等写入/删除以及点赞总数重算能力。
 */
public interface NoteLikeMapper {

    /**
     * 查询指定用户点赞过的笔记 ID 列表。
     *
     * @param userId 用户 ID
     * @return 笔记 ID 列表
     */
    @Select("SELECT note_id FROM t_note_like WHERE user_id = #{userId}")
    List<Long> selectNoteIdsByUserId(@Param("userId") Long userId);

    @Select("SELECT note_id FROM t_note_collection WHERE user_id = #{userId} AND status = 0")
    List<Long> selectCollectionNoteIdsByUserId(@Param("userId") Long userId);

    /** 查询当前页中用户已点赞的笔记。 */
    @Select("<script>SELECT note_id FROM t_note_like WHERE user_id = #{userId} AND note_id IN "
            + "<foreach collection='noteIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Long> selectLikedNoteIds(@Param("userId") Long userId, @Param("noteIds") List<Long> noteIds);

    /** 查询当前页中用户已收藏的笔记。 */
    @Select("<script>SELECT note_id FROM t_note_collection WHERE user_id = #{userId} AND status = 0 AND note_id IN "
            + "<foreach collection='noteIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Long> selectCollectedNoteIds(@Param("userId") Long userId, @Param("noteIds") List<Long> noteIds);

    /** Count active collection rows for one user and note. */
    @Select("SELECT COUNT(*) FROM t_note_collection WHERE user_id = #{userId} AND note_id = #{noteId} AND status = 0")
    int countActiveCollection(@Param("userId") long userId, @Param("noteId") long noteId);

    @Select("SELECT COUNT(*) FROM t_note_like WHERE user_id = #{userId} AND note_id = #{noteId}")
    int countLike(@Param("userId") long userId, @Param("noteId") long noteId);

    /** Remove inactive history rows before creating a new active collection row. */
    @Delete("DELETE FROM t_note_collection WHERE user_id = #{userId} AND note_id = #{noteId} AND status <> 0")
    int deleteInactiveCollections(@Param("userId") long userId, @Param("noteId") long noteId);

    /** Insert the active collection relation. */
    @Insert("INSERT INTO t_note_collection (user_id, note_id, status) VALUES (#{userId}, #{noteId}, 0)")
    int insertCollection(@Param("userId") long userId, @Param("noteId") long noteId);

    /** Deactivate the relation only when it is currently active. */
    @Update("UPDATE t_note_collection SET status = 1 WHERE user_id = #{userId} AND note_id = #{noteId} AND status = 0")
    int deactivateCollection(@Param("userId") long userId, @Param("noteId") long noteId);

    /**
     * 按主键升序锁定目标笔记行，防止并发点赞/取赞更新计数时产生死锁。
     *
     * @param noteIds 待锁定的笔记 ID 列表
     * @return 实际存在的已锁定笔记 ID 列表
     */
    @Select("<script>SELECT id FROM t_note WHERE id IN <foreach collection='noteIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY id FOR UPDATE</script>")
    List<Long> lockNotes(@Param("noteIds") List<Long> noteIds);

    /**
     * 批量幂等插入点赞记录（忽略重复键）。
     *
     * @param events 点赞事件列表
     * @return 实际插入的行数
     */
    @Insert("<script>INSERT IGNORE INTO t_note_like (user_id, note_id) VALUES <foreach collection='events' item='e' separator=','>(#{e.userId}, #{e.noteId})</foreach></script>")
    int insertLikes(@Param("events") List<NoteUnlikeEvent> events);

    /**
     * 批量删除点赞记录。
     *
     * @param events 取消点赞事件列表
     * @return 实际删除的行数
     */
    @Delete("<script>DELETE FROM t_note_like WHERE <foreach collection='events' item='e' separator=' OR '>(user_id = #{e.userId} AND note_id = #{e.noteId})</foreach></script>")
    int deleteLikes(@Param("events") List<NoteUnlikeEvent> events);

    /**
     * 根据点赞明细表实时聚合结果刷新笔记点赞总数表。
     *
     * @param noteIds 需要刷新计数的笔记 ID 列表
     * @return 受影响的行数
     */
    @Insert("<script>INSERT INTO t_note_like_count (note_id, like_total) VALUES <foreach collection='noteIds' item='id' separator=','>(#{id}, (SELECT COUNT(*) FROM t_note_like WHERE note_id = #{id}))</foreach> ON DUPLICATE KEY UPDATE like_total = VALUES(like_total)</script>")
    int refreshLikeCounts(@Param("noteIds") List<Long> noteIds);

    @Delete("<script>DELETE FROM t_note_collection WHERE <foreach collection='events' item='e' separator=' OR '>(user_id = #{e.userId} AND note_id = #{e.noteId} AND status &lt;&gt; 0)</foreach></script>")
    int deleteInactiveCollectionEvents(@Param("events") List<NoteUnlikeEvent> events);

    @Insert("<script>INSERT INTO t_note_collection (user_id, note_id, status) VALUES <foreach collection='events' item='e' separator=','>(#{e.userId}, #{e.noteId}, 0)</foreach></script>")
    int insertCollections(@Param("events") List<NoteUnlikeEvent> events);

    @Update("<script>UPDATE t_note_collection SET status = 1 WHERE <foreach collection='events' item='e' separator=' OR '>(user_id = #{e.userId} AND note_id = #{e.noteId} AND status = 0)</foreach></script>")
    int deactivateCollections(@Param("events") List<NoteUnlikeEvent> events);

}
