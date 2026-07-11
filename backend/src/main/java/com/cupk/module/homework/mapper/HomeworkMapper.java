package com.cupk.module.homework.mapper;

import com.cupk.module.homework.entity.Homework;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface HomeworkMapper {

    @Select("SELECT h.*, u.real_name AS teacher_name, c.class_name, " +
            "(SELECT COUNT(*) FROM homework_submission WHERE homework_id = h.id) AS submission_count " +
            "FROM homework h " +
            "LEFT JOIN user u ON h.teacher_id = u.id " +
            "LEFT JOIN class c ON h.class_id = c.id " +
            "ORDER BY h.create_time DESC")
    List<Homework> findAll();

    @Select("SELECT h.*, u.real_name AS teacher_name, c.class_name, " +
            "(SELECT COUNT(*) FROM homework_submission WHERE homework_id = h.id) AS submission_count " +
            "FROM homework h " +
            "LEFT JOIN user u ON h.teacher_id = u.id " +
            "LEFT JOIN class c ON h.class_id = c.id " +
            "WHERE h.teacher_id = #{teacherId} " +
            "ORDER BY h.create_time DESC")
    List<Homework> findByTeacher(@Param("teacherId") Integer teacherId);

    @Select("<script>" +
            "SELECT h.*, u.real_name AS teacher_name, c.class_name, " +
            "(SELECT COUNT(*) FROM homework_submission WHERE homework_id = h.id) AS submission_count " +
            "FROM homework h " +
            "LEFT JOIN user u ON h.teacher_id = u.id " +
            "LEFT JOIN class c ON h.class_id = c.id " +
            "WHERE h.class_id IN " +
            "<foreach item='id' collection='classIds' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach> " +
            "ORDER BY h.create_time DESC" +
            "</script>")
    List<Homework> findByClassIds(@Param("classIds") List<Integer> classIds);

    @Select("SELECT h.*, u.real_name AS teacher_name, c.class_name, " +
            "(SELECT COUNT(*) FROM homework_submission WHERE homework_id = h.id) AS submission_count " +
            "FROM homework h " +
            "LEFT JOIN user u ON h.teacher_id = u.id " +
            "LEFT JOIN class c ON h.class_id = c.id " +
            "WHERE h.id = #{id}")
    Homework findById(@Param("id") Integer id);

    @Insert("INSERT INTO homework (title, content, class_id, teacher_id, deadline, create_time, update_time) " +
            "VALUES (#{title}, #{content}, #{classId}, #{teacherId}, #{deadline}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Homework homework);

    @Update("<script>" +
            "UPDATE homework SET update_time = NOW()" +
            "<if test='title != null'> , title = #{title}</if>" +
            "<if test='content != null'> , content = #{content}</if>" +
            "<if test='deadline != null'> , deadline = #{deadline}</if>" +
            " WHERE id = #{id}" +
            "</script>")
    int update(Homework homework);

    @Delete("DELETE FROM homework WHERE id = #{id}")
    int deleteById(@Param("id") Integer id);
}
