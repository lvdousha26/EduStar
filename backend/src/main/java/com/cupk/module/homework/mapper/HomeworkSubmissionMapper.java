package com.cupk.module.homework.mapper;

import com.cupk.module.homework.entity.HomeworkSubmission;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface HomeworkSubmissionMapper {

    @Select("SELECT s.*, u.real_name AS student_name, h.title AS homework_title " +
            "FROM homework_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN homework h ON s.homework_id = h.id " +
            "WHERE s.homework_id = #{homeworkId} " +
            "ORDER BY s.submit_time ASC")
    List<HomeworkSubmission> findByHomeworkId(@Param("homeworkId") Integer homeworkId);

    @Select("SELECT s.*, u.real_name AS student_name, h.title AS homework_title " +
            "FROM homework_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN homework h ON s.homework_id = h.id " +
            "WHERE s.homework_id = #{homeworkId} AND s.student_id = #{studentId}")
    HomeworkSubmission findByStudentAndHomework(@Param("homeworkId") Integer homeworkId,
                                                 @Param("studentId") Integer studentId);

    @Select("SELECT s.*, u.real_name AS student_name, h.title AS homework_title " +
            "FROM homework_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN homework h ON s.homework_id = h.id " +
            "WHERE s.student_id = #{studentId} " +
            "ORDER BY s.submit_time DESC")
    List<HomeworkSubmission> findSubmissionsByStudent(@Param("studentId") Integer studentId);

    @Select("SELECT s.*, u.real_name AS student_name, h.title AS homework_title " +
            "FROM homework_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN homework h ON s.homework_id = h.id " +
            "WHERE s.id = #{id}")
    HomeworkSubmission findById(@Param("id") Long id);

    @Insert("INSERT INTO homework_submission (homework_id, student_id, content, file_url, submit_time) " +
            "VALUES (#{homeworkId}, #{studentId}, #{content}, #{fileUrl}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(HomeworkSubmission submission);

    @Update("UPDATE homework_submission SET content = #{content}, file_url = #{fileUrl}, " +
            "score = #{score}, comment = #{comment}, grade_time = #{gradeTime}, submit_time = #{submitTime} " +
            "WHERE id = #{id}")
    int update(HomeworkSubmission submission);

    @Update("UPDATE homework_submission SET score = #{score}, comment = #{comment}, " +
            "grade_time = NOW() WHERE id = #{id}")
    int updateGrade(HomeworkSubmission submission);
}
