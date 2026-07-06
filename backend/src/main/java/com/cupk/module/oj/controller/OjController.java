package com.cupk.module.oj.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.oj.dto.*;
import com.cupk.module.oj.entity.OjProblem;
import com.cupk.module.oj.entity.OjSubmission;
import com.cupk.module.oj.entity.OjTestCase;
import com.cupk.module.oj.service.OjService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OjController {

    private final OjService ojService;

    // ==================== 学生端接口 ====================

    @GetMapping("/student/oj/problems")
    public Result<List<ProblemVO>> studentListProblems(
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String tag) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        List<OjProblem> problems = ojService.listPublic(difficulty, keyword, tag);
        List<ProblemVO> vos = new ArrayList<>();
        for (OjProblem p : problems) {
            ProblemVO vo = new ProblemVO();
            BeanUtils.copyProperties(p, vo);
            int acCount = ojService.hasAc(p.getId(), user.getUserId());
            vo.setStatus(acCount > 0 ? "AC" : null);
            vos.add(vo);
        }
        return Result.success(vos);
    }

    @GetMapping("/student/oj/problems/{id}")
    public Result<ProblemDetailVO> studentGetProblem(@PathVariable Integer id) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        OjProblem p = ojService.getProblemDetail(id);
        ProblemDetailVO vo = new ProblemDetailVO();
        BeanUtils.copyProperties(p, vo);
        int acCount = ojService.hasAc(id, user.getUserId());
        vo.setStatus(acCount > 0 ? "AC" : null);
        return Result.success(vo);
    }

    @GetMapping("/student/oj/problems/{id}/samples")
    public Result<List<OjTestCase>> studentGetSamples(@PathVariable Integer id) {
        return Result.success(ojService.getSampleTestCases(id));
    }

    @PostMapping("/student/oj/problems/{id}/submit")
    public Result<OjSubmission> studentSubmit(@PathVariable Integer id,
                                               @RequestBody SubmitRequest request) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return Result.success(ojService.submit(id, user.getUserId(),
                request.getSourceCode(), request.getLanguage()));
    }

    @GetMapping("/student/oj/submissions/{id}")
    public Result<OjSubmission> studentGetSubmission(@PathVariable Long id) {
        return Result.success(ojService.getSubmission(id));
    }

    @GetMapping("/student/oj/submissions")
    public Result<List<OjSubmission>> studentListSubmissions() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return Result.success(ojService.getMySubmissions(user.getUserId()));
    }

    // ==================== 教师端接口 ====================

    @GetMapping("/admin/oj/problems")
    public Result<List<OjProblem>> adminListProblems() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return Result.success(ojService.listByTeacher(user.getUserId()));
    }

    @GetMapping("/admin/oj/problems/{id}")
    public Result<OjProblem> adminGetProblem(@PathVariable Integer id) {
        return Result.success(ojService.getDetail(id));
    }

    @PostMapping("/admin/oj/problems")
    public Result<OjProblem> adminCreateProblem(@Valid @RequestBody ProblemCreateRequest request) {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return Result.success(ojService.create(request, user.getUserId()));
    }

    @PutMapping("/admin/oj/problems/{id}")
    public Result<OjProblem> adminUpdateProblem(@PathVariable Integer id,
                                                 @RequestBody ProblemUpdateRequest request) {
        OjProblem problem = new OjProblem();
        BeanUtils.copyProperties(request, problem);
        problem.setId(id);
        return Result.success(ojService.update(problem, request.getTestCases()));
    }

    @DeleteMapping("/admin/oj/problems/{id}")
    public Result<?> adminDeleteProblem(@PathVariable Integer id) {
        ojService.delete(id);
        return Result.success();
    }

    @GetMapping("/admin/oj/problems/{id}/test-cases")
    public Result<List<OjTestCase>> adminGetTestCases(@PathVariable Integer id) {
        return Result.success(ojService.getTestCases(id));
    }

    @GetMapping("/admin/oj/problems/{id}/submissions")
    public Result<List<OjSubmission>> adminGetSubmissions(@PathVariable Integer id) {
        return Result.success(ojService.getSubmissions(id));
    }
}
