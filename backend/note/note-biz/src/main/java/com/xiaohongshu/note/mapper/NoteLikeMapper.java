package com.xiaohongshu.note.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import com.xiaohongshu.note.model.dto.NoteUnlikeEvent;

public interface NoteLikeMapper {
    @Select("<script>SELECT id FROM t_note WHERE id IN <foreach collection='noteIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY id FOR UPDATE</script>")
    List<Long> lockNotes(@Param("noteIds") List<Long> noteIds);

    @Insert("<script>INSERT IGNORE INTO t_note_like (user_id, note_id) VALUES <foreach collection='events' item='e' separator=','>(#{e.userId}, #{e.noteId})</foreach></script>")
    int insertLikes(@Param("events") List<NoteUnlikeEvent> events);

    @Delete("<script>DELETE FROM t_note_like WHERE <foreach collection='events' item='e' separator=' OR '>(user_id = #{e.userId} AND note_id = #{e.noteId})</foreach></script>")
    int deleteLikes(@Param("events") List<NoteUnlikeEvent> events);

    @Insert("<script>INSERT INTO t_note_like_count (note_id, like_total) VALUES <foreach collection='noteIds' item='id' separator=','>(#{id}, (SELECT COUNT(*) FROM t_note_like WHERE note_id = #{id}))</foreach> ON DUPLICATE KEY UPDATE like_total = VALUES(like_total)</script>")
    int refreshLikeCounts(@Param("noteIds") List<Long> noteIds);
}
