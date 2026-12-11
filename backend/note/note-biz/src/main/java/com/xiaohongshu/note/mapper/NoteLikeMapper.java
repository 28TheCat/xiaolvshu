package com.xiaohongshu.note.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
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
}
