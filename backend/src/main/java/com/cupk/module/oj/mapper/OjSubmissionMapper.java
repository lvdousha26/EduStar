package com.cupk.module.oj.mapper;

import com.cupk.module.oj.entity.OjSubmission;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OjSubmissionMapper {

    @Select("SELECT s.*, u.real_name AS student_name, p.title AS problem_title " +
            "FROM oj_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN oj_problem p ON s.problem_id = p.id " +
            "WHERE s.id = #{id}")
    OjSubmission findById(@Param("id") Long id);

    @Select("SELECT s.*, u.real_name AS student_name, p.title AS problem_title " +
            "FROM oj_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN oj_problem p ON s.problem_id = p.id " +
            "WHERE s.student_id = #{studentId} ORDER BY s.submit_time DESC")
    List<OjSubmission> findByStudent(@Param("studentId") Integer studentId);

    @Select("SELECT s.*, u.real_name AS student_name, p.title AS problem_title " +
            "FROM oj_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN oj_problem p ON s.problem_id = p.id " +
            "WHERE s.problem_id = #{problemId} ORDER BY s.submit_time DESC")
    List<OjSubmission> findByProblem(@Param("problemId") Integer problemId);

    @Select("SELECT s.*, u.real_name AS student_name, p.title AS problem_title " +
            "FROM oj_submission s " +
            "LEFT JOIN user u ON s.student_id = u.id " +
            "LEFT JOIN oj_problem p ON s.problem_id = p.id " +
            "WHERE s.problem_id = #{problemId} AND s.student_id = #{studentId} " +
            "ORDER BY s.submit_time DESC")
    List<OjSubmission> findByProblemAndStudent(@Param("problemId") Integer problemId,
                                                @Param("studentId") Integer studentId);

    @Select("SELECT COUNT(1) FROM oj_submission " +
            "WHERE problem_id = #{problemId} AND student_id = #{studentId} AND status = 'AC'")
    int countAcByProblemAndStudent(@Param("problemId") Integer problemId,
                                    @Param("studentId") Integer studentId);

    @Insert("INSERT INTO oj_submission (problem_id, student_id, source_code, language, status, submit_time) " +
            "VALUES (#{problemId}, #{studentId}, #{sourceCode}, #{language}, #{status}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OjSubmission submission);

    @Update("UPDATE oj_submission SET status = #{status}, time_used_ms = #{timeUsedMs}, " +
            "memory_used_kb = #{memoryUsedKb}, score = #{score}, compile_error = #{compileError}, " +
            "judge_result = #{judgeResult}, judge_time = NOW() WHERE id = #{id}")
    int updateResult(OjSubmission submission);
}
