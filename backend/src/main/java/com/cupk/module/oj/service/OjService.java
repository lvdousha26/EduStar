package com.cupk.module.oj.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.oj.dto.ProblemCreateRequest;
import com.cupk.module.oj.entity.OjProblem;
import com.cupk.module.oj.entity.OjSubmission;
import com.cupk.module.oj.entity.OjTestCase;
import com.cupk.module.oj.mapper.OjProblemMapper;
import com.cupk.module.oj.mapper.OjSubmissionMapper;
import com.cupk.module.oj.mapper.OjTestCaseMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OjService {

    private final OjProblemMapper problemMapper;
    private final OjTestCaseMapper testCaseMapper;
    private final OjSubmissionMapper submissionMapper;
    private final JudgeService judgeService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 教师端 ====================

    public List<OjProblem> listAll() {
        return problemMapper.findAll();
    }

    public List<OjProblem> listByTeacher(Integer teacherId) {
        return problemMapper.findByTeacher(teacherId);
    }

    @Transactional
    public OjProblem create(ProblemCreateRequest request, Integer teacherId) {
        OjProblem problem = new OjProblem();
        problem.setTitle(request.getTitle());
        problem.setDescription(request.getDescription());
        problem.setInputDescription(request.getInputDescription());
        problem.setOutputDescription(request.getOutputDescription());
        problem.setHint(request.getHint());
        problem.setSource(request.getSource());
        problem.setDifficulty(request.getDifficulty());
        problem.setTags(request.getTags());
        problem.setTimeLimitMs(request.getTimeLimitMs());
        problem.setMemoryLimitKb(request.getMemoryLimitKb());
        problem.setJudgeMode(request.getJudgeMode() != null ? request.getJudgeMode() : "EXACT");
        problem.setSpjSource(request.getSpjSource());
        problem.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : 1);
        problem.setTeacherId(teacherId);
        problemMapper.insert(problem);

        // 插入测试用例
        if (request.getTestCases() != null) {
            for (var tc : request.getTestCases()) {
                OjTestCase testCase = new OjTestCase();
                testCase.setProblemId(problem.getId());
                testCase.setInputData(tc.getInputData());
                testCase.setExpectedOutput(tc.getExpectedOutput());
                testCase.setIsSample(tc.getIsSample() != null ? tc.getIsSample() : 0);
                testCase.setSortOrder(tc.getSortOrder() != null ? tc.getSortOrder() : 0);
                testCaseMapper.insert(testCase);
            }
        }

        return problemMapper.findById(problem.getId());
    }

    public OjProblem getDetail(Integer id) {
        return findProblemById(id);
    }

    @Transactional
    public OjProblem update(OjProblem problem, List<ProblemCreateRequest.TestCaseDTO> testCases) {
        findProblemById(problem.getId());
        problemMapper.update(problem);

        if (testCases != null && !testCases.isEmpty()) {
            testCaseMapper.deleteByProblemId(problem.getId());
            for (var tc : testCases) {
                OjTestCase testCase = new OjTestCase();
                testCase.setProblemId(problem.getId());
                testCase.setInputData(tc.getInputData());
                testCase.setExpectedOutput(tc.getExpectedOutput());
                testCase.setIsSample(tc.getIsSample() != null ? tc.getIsSample() : 0);
                testCase.setSortOrder(tc.getSortOrder() != null ? tc.getSortOrder() : 0);
                testCaseMapper.insert(testCase);
            }
        }

        return problemMapper.findById(problem.getId());
    }

    @Transactional
    public void delete(Integer id) {
        OjProblem problem = findProblemById(id);
        List<OjSubmission> submissions = submissionMapper.findByProblem(id);
        if (!submissions.isEmpty()) {
            throw new BusinessException(ErrorCode.OJ_PROBLEM_HAS_SUBMISSIONS);
        }
        testCaseMapper.deleteByProblemId(id);
        problemMapper.deleteById(id);
    }

    public List<OjTestCase> getTestCases(Integer problemId) {
        findProblemById(problemId);
        return testCaseMapper.findByProblemId(problemId);
    }

    public List<OjSubmission> getSubmissions(Integer problemId) {
        return submissionMapper.findByProblem(problemId);
    }

    // ==================== 学生端 ====================

    public List<OjProblem> listPublic(String difficulty, String keyword, String tag) {
        return problemMapper.findPublic(difficulty, keyword, tag);
    }

    public OjProblem getProblemDetail(Integer id) {
        return findProblemById(id);
    }

    public List<OjTestCase> getSampleTestCases(Integer problemId) {
        findProblemById(problemId);
        return testCaseMapper.findSamplesByProblemId(problemId);
    }

    @Transactional
    public OjSubmission submit(Integer problemId, Integer studentId, String sourceCode, String language) {
        OjProblem problem = findProblemById(problemId);

        OjSubmission submission = new OjSubmission();
        submission.setProblemId(problemId);
        submission.setStudentId(studentId);
        submission.setSourceCode(sourceCode);
        submission.setLanguage(language != null ? language : "CPP");
        submission.setStatus("PENDING");
        submissionMapper.insert(submission);

        problemMapper.incrementSubmitCount(problemId);

        // 异步判题：实际项目中应使用 @Async + 线程池
        judgeAsync(submission, problem);

        return submissionMapper.findById(submission.getId());
    }

    public OjSubmission getSubmission(Long submissionId) {
        OjSubmission sub = submissionMapper.findById(submissionId);
        if (sub == null) {
            throw new BusinessException(ErrorCode.SUBMISSION_NOT_FOUND);
        }
        return sub;
    }

    public List<OjSubmission> getMySubmissions(Integer studentId) {
        return submissionMapper.findByStudent(studentId);
    }

    public int hasAc(Integer problemId, Integer studentId) {
        return submissionMapper.countAcByProblemAndStudent(problemId, studentId);
    }

    // ==================== 判题执行 ====================

    private void judgeAsync(OjSubmission submission, OjProblem problem) {
        String workId = UUID.randomUUID().toString().substring(0, 8);
        try {
            // 1. 编译
            submission.setStatus("COMPILING");
            submissionMapper.updateResult(submission);

            String compileError = judgeService.compile(submission.getSourceCode(),
                    submission.getLanguage(), workId);
            if (compileError != null) {
                submission.setStatus("CE");
                submission.setCompileError(compileError);
                submissionMapper.updateResult(submission);
                return;
            }

            // 1.5. SPJ 编译
            boolean isSpj = "SPJ".equals(problem.getJudgeMode());
            if (isSpj && problem.getSpjSource() != null && !problem.getSpjSource().isBlank()) {
                String spjError = judgeService.compileSPJ(problem.getSpjSource(), workId);
                if (spjError != null) {
                    submission.setStatus("CE");
                    submission.setCompileError("SPJ编译错误: " + spjError);
                    submissionMapper.updateResult(submission);
                    return;
                }
            }

            // 2. 判题
            submission.setStatus("JUDGING");
            submissionMapper.updateResult(submission);

            List<OjTestCase> testCases = testCaseMapper.findByProblemId(problem.getId());
            if (testCases.isEmpty()) {
                submission.setStatus("SystemError");
                submission.setCompileError("该题目未配置测试用例，无法判题");
                submissionMapper.updateResult(submission);
                log.warn("OJ problem {} has no test cases, submission {} marked as SystemError",
                        problem.getId(), submission.getId());
                return;
            }

            JudgeService.JudgeResult result = judgeService.judge(workId, testCases,
                    problem.getTimeLimitMs(), problem.getMemoryLimitKb(), submission.getLanguage(),
                    problem.getJudgeMode(), problem.getSpjSource());

            // 3. 更新结果
            submission.setStatus(result.getStatus());
            submission.setTimeUsedMs(result.getMaxTimeMs());
            submission.setMemoryUsedKb(result.getMaxMemoryKb());
            submission.setScore("AC".equals(result.getStatus()) ? 100 :
                    (int) (100.0 * result.getPassedCount() / result.getTotalCount()));
            submission.setJudgeResult(toJson(result.getDetails()));
            submissionMapper.updateResult(submission);

            if ("AC".equals(result.getStatus())) {
                problemMapper.incrementAcceptCount(problem.getId());
            }

        } catch (Exception e) {
            submission.setStatus("RE");
            submission.setCompileError("Judge error: " + e.getMessage());
            submissionMapper.updateResult(submission);
        } finally {
            judgeService.cleanup(workId);
        }
    }

    // ==================== 通用 ====================

    private OjProblem findProblemById(Integer id) {
        OjProblem problem = problemMapper.findById(id);
        if (problem == null) {
            throw new BusinessException(ErrorCode.OJ_PROBLEM_NOT_FOUND);
        }
        return problem;
    }

    @SneakyThrows
    private String toJson(Object obj) {
        return objectMapper.writeValueAsString(obj);
    }
}
