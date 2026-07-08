package com.cupk.module.oj.mapper;

import com.cupk.module.oj.entity.OjTestCase;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OjTestCaseMapper {

    @Select("SELECT * FROM oj_test_case WHERE problem_id = #{problemId} ORDER BY sort_order ASC")
    List<OjTestCase> findByProblemId(@Param("problemId") Integer problemId);

    @Select("SELECT * FROM oj_test_case WHERE problem_id = #{problemId} AND is_sample = 1 ORDER BY sort_order ASC")
    List<OjTestCase> findSamplesByProblemId(@Param("problemId") Integer problemId);

    @Insert("INSERT INTO oj_test_case (problem_id, input_data, expected_output, is_sample, sort_order, create_time) " +
            "VALUES (#{problemId}, #{inputData}, #{expectedOutput}, #{isSample}, #{sortOrder}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OjTestCase testCase);

    @Delete("DELETE FROM oj_test_case WHERE problem_id = #{problemId}")
    int deleteByProblemId(@Param("problemId") Integer problemId);
}
