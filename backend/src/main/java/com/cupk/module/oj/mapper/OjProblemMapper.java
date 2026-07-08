package com.cupk.module.oj.mapper;

import com.cupk.module.oj.entity.OjProblem;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OjProblemMapper {

    @Select("<script>" +
            "SELECT p.*, u.real_name AS teacher_name FROM oj_problem p " +
            "LEFT JOIN user u ON p.teacher_id = u.id " +
            "WHERE p.is_public = 1 " +
            "<if test='difficulty != null and difficulty != \"\"'> AND p.difficulty = #{difficulty}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (p.title LIKE CONCAT('%',#{keyword},'%') OR p.id = #{keyword})</if>" +
            "<if test='tag != null and tag != \"\"'> AND FIND_IN_SET(#{tag}, REPLACE(p.tags, '，', ','))</if>" +
            "ORDER BY p.id ASC" +
            "</script>")
    List<OjProblem> findPublic(@Param("difficulty") String difficulty, @Param("keyword") String keyword, @Param("tag") String tag);

    @Select("SELECT p.*, u.real_name AS teacher_name FROM oj_problem p " +
            "LEFT JOIN user u ON p.teacher_id = u.id " +
            "ORDER BY p.create_time DESC")
    List<OjProblem> findAll();

    @Select("SELECT p.*, u.real_name AS teacher_name FROM oj_problem p " +
            "LEFT JOIN user u ON p.teacher_id = u.id " +
            "WHERE p.teacher_id = #{teacherId} ORDER BY p.create_time DESC")
    List<OjProblem> findByTeacher(@Param("teacherId") Integer teacherId);

    @Select("SELECT p.*, u.real_name AS teacher_name FROM oj_problem p " +
            "LEFT JOIN user u ON p.teacher_id = u.id WHERE p.id = #{id}")
    OjProblem findById(@Param("id") Integer id);

    @Insert("INSERT INTO oj_problem (title, description, input_description, output_description, " +
            "hint, source, difficulty, tags, time_limit_ms, memory_limit_kb, judge_mode, spj_source, " +
            "is_public, teacher_id, submit_count, accept_count, create_time, update_time) " +
            "VALUES (#{title}, #{description}, #{inputDescription}, #{outputDescription}, " +
            "#{hint}, #{source}, #{difficulty}, #{tags}, #{timeLimitMs}, #{memoryLimitKb}, " +
            "#{judgeMode}, #{spjSource}, #{isPublic}, #{teacherId}, 0, 0, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OjProblem problem);

    @Update("<script>" +
            "UPDATE oj_problem SET update_time = NOW()" +
            "<if test='title != null'>, title = #{title}</if>" +
            "<if test='description != null'>, description = #{description}</if>" +
            "<if test='inputDescription != null'>, input_description = #{inputDescription}</if>" +
            "<if test='outputDescription != null'>, output_description = #{outputDescription}</if>" +
            "<if test='hint != null'>, hint = #{hint}</if>" +
            "<if test='source != null'>, source = #{source}</if>" +
            "<if test='difficulty != null'>, difficulty = #{difficulty}</if>" +
            "<if test='tags != null'>, tags = #{tags}</if>" +
            "<if test='timeLimitMs != null'>, time_limit_ms = #{timeLimitMs}</if>" +
            "<if test='memoryLimitKb != null'>, memory_limit_kb = #{memoryLimitKb}</if>" +
            "<if test='judgeMode != null'>, judge_mode = #{judgeMode}</if>" +
            "<if test='spjSource != null'>, spj_source = #{spjSource}</if>" +
            "<if test='isPublic != null'>, is_public = #{isPublic}</if>" +
            " WHERE id = #{id}" +
            "</script>")
    int update(OjProblem problem);

    @Update("UPDATE oj_problem SET submit_count = submit_count + 1 WHERE id = #{id}")
    int incrementSubmitCount(@Param("id") Integer id);

    @Update("UPDATE oj_problem SET accept_count = accept_count + 1 WHERE id = #{id}")
    int incrementAcceptCount(@Param("id") Integer id);

    @Delete("DELETE FROM oj_problem WHERE id = #{id}")
    int deleteById(@Param("id") Integer id);
}
