package com.cupk.module.challenge.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.challenge.dto.*;
import com.cupk.module.challenge.entity.UserAsset;
import com.cupk.module.challenge.service.ChallengeService;
import com.cupk.module.challenge.service.UserAssetService;
import com.cupk.security.CurrentUserInfo;
import com.cupk.security.CurrentUserInfoHolder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/challenges")
@RequiredArgsConstructor
public class StudentChallengeController {

    private final ChallengeService challengeService;
    private final UserAssetService userAssetService;

    private Integer currentUserId() {
        CurrentUserInfo user = CurrentUserInfoHolder.get();
        return user.getUserId();
    }

    /**
     * 获取关卡地图
     */
    @GetMapping("/map")
    public Result<LevelMapVO> getLevelMap(@RequestParam Integer courseId) {
        return Result.success(challengeService.getLevelMap(currentUserId(), courseId));
    }

    /**
     * 进入关卡，获取习题列表
     */
    @GetMapping("/levels/{levelId}/questions")
    public Result<List<QuestionVO>> getLevelQuestions(@PathVariable Integer levelId) {
        return Result.success(challengeService.getLevelQuestions(currentUserId(), levelId));
    }

    /**
     * 提交单题答案
     */
    @PostMapping("/questions/submit")
    public Result<QuestionVO> submitAnswer(@Valid @RequestBody AnswerSubmitRequest request) {
        return Result.success(challengeService.submitAnswer(request.getQuestionId(), request.getAnswer()));
    }

    /**
     * 关卡通关结算
     */
    @PostMapping("/levels/{levelId}/complete")
    public Result<LevelCompletionVO> completeLevel(@PathVariable Integer levelId,
                                                   @RequestParam(defaultValue = "0") int errorCount) {
        return Result.success(challengeService.completeLevel(currentUserId(), levelId, errorCount));
    }

    /**
     * 获取已通关关卡的回顾数据
     */
    @GetMapping("/levels/{levelId}/review")
    public Result<LevelReviewVO> getLevelReview(@PathVariable Integer levelId) {
        return Result.success(challengeService.getLevelReview(currentUserId(), levelId));
    }

    /**
     * 获取学生资产面板
     */
    @GetMapping("/assets")
    public Result<UserAsset> getAssets() {
        return Result.success(userAssetService.findByUserId(currentUserId()));
    }
}
