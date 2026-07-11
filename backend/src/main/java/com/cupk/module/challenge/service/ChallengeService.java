package com.cupk.module.challenge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.challenge.dto.*;
import com.cupk.module.challenge.entity.*;
import com.cupk.module.challenge.mapper.UserLevelProgressMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChallengeService {

    private final ChapterService chapterService;
    private final LevelService levelService;
    private final QuestionService questionService;
    private final UserAssetService userAssetService;
    private final UserLevelProgressMapper progressMapper;

    // ==================== 关卡地图 ====================

    public LevelMapVO getLevelMap(Integer userId, Integer courseId) {
        List<Chapter> chapters = chapterService.listByCourse(courseId);

        List<LevelMapVO.ChapterWithLevels> chapterList = new ArrayList<>();
        for (Chapter chapter : chapters) {
            List<Level> levels = levelService.listByChapter(chapter.getId());
            // 跳过没有关卡的章节（学生端不需要展示空章节）
            if (levels.isEmpty()) {
                continue;
            }
            List<LevelNodeVO> levelNodes = levels.stream()
                    .map(level -> buildLevelNode(userId, level))
                    .collect(Collectors.toList());
            chapterList.add(new LevelMapVO.ChapterWithLevels(
                    chapter.getId(), chapter.getChapterName(), levelNodes));
        }

        return new LevelMapVO(courseId, null, chapterList);
    }

    private LevelNodeVO buildLevelNode(Integer userId, Level level) {
        UserLevelProgress progress = getProgress(userId, level.getId());
        int totalQuestions = questionService.listByLevel(level.getId()).size();

        LevelNodeVO node = new LevelNodeVO();
        node.setLevelId(level.getId());
        node.setLevelName(level.getLevelName());
        node.setSortOrder(level.getSortOrder());
        node.setCoinReward(level.getCoinReward());
        node.setTotalQuestions(totalQuestions);

        if (progress != null && progress.getIsCompleted() == 1) {
            node.setStatus("COMPLETED");
            node.setCompleted(true);
            node.setStars(progress.getStars());
        } else if (isLevelUnlocked(userId, level)) {
            node.setStatus("UNLOCKED");
            node.setCompleted(false);
            node.setStars(0);
        } else {
            node.setStatus("LOCKED");
            node.setCompleted(false);
            node.setStars(0);
        }

        return node;
    }

    private boolean isLevelUnlocked(Integer userId, Level level) {
        // 若无前置关卡，直接解锁
        if (level.getPrerequisiteLevelId() == null || level.getPrerequisiteLevelId() <= 0) {
            return true;
        }
        // 检查前置关卡是否已通关且星级足够
        UserLevelProgress prereqProgress = getProgress(userId, level.getPrerequisiteLevelId());
        if (prereqProgress == null || prereqProgress.getIsCompleted() != 1) {
            return false;
        }
        return prereqProgress.getStars() >= level.getRequiredStars();
    }

    private UserLevelProgress getProgress(Integer userId, Integer levelId) {
        LambdaQueryWrapper<UserLevelProgress> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserLevelProgress::getUserId, userId);
        wrapper.eq(UserLevelProgress::getLevelId, levelId);
        return progressMapper.selectOne(wrapper);
    }

    // ==================== 答题 ====================

    public List<QuestionVO> getLevelQuestions(Integer userId, Integer levelId) {
        Level level = levelService.findById(levelId);
        if (level == null) {
            throw new BusinessException(ErrorCode.LEVEL_NOT_FOUND);
        }

        // 检查是否可进入
        checkLevelAccess(userId, level);

        // 更新进度记录，标记为当前挑战中
        UserLevelProgress progress = getOrCreateProgress(userId, levelId);
        progress.setAttemptCount(progress.getAttemptCount() + 1);
        progressMapper.updateById(progress);

        List<Question> questions = questionService.listByLevel(levelId);
        return questions.stream().map(q -> {
            QuestionVO vo = new QuestionVO();
            vo.setId(q.getId());
            vo.setQuestionType(q.getQuestionType());
            vo.setStem(q.getStem());
            vo.setOptionA(q.getOptionA());
            vo.setOptionB(q.getOptionB());
            vo.setOptionC(q.getOptionC());
            vo.setOptionD(q.getOptionD());
            vo.setSortOrder(q.getSortOrder());
            // 不传 correctAnswer 给前端
            return vo;
        }).collect(Collectors.toList());
    }

    public QuestionVO submitAnswer(Integer questionId, String answer) {
        Question question = questionService.findById(questionId);
        if (question == null) {
            throw new BusinessException(ErrorCode.QUESTION_NOT_FOUND);
        }

        boolean correct = question.getCorrectAnswer().equalsIgnoreCase(answer.trim());

        QuestionVO vo = new QuestionVO();
        vo.setId(question.getId());
        vo.setQuestionType(question.getQuestionType());
        vo.setStem(question.getStem());
        vo.setOptionA(question.getOptionA());
        vo.setOptionB(question.getOptionB());
        vo.setOptionC(question.getOptionC());
        vo.setOptionD(question.getOptionD());
        vo.setExplanation(question.getExplanation());
        vo.setSortOrder(question.getSortOrder());
        vo.setCorrect(correct);
        if (correct) {
            vo.setFeedback("回答正确！");
        } else {
            vo.setFeedback("回答错误。正确答案是：" + question.getCorrectAnswer());
        }

        return vo;
    }

    // ==================== 通关结算 ====================

    @Transactional
    public LevelCompletionVO completeLevel(Integer userId, Integer levelId, int errorCount) {
        Level level = levelService.findById(levelId);
        if (level == null) {
            throw new BusinessException(ErrorCode.LEVEL_NOT_FOUND);
        }

        UserLevelProgress progress = getProgress(userId, levelId);
        if (progress != null && progress.getIsCompleted() == 1) {
            throw new BusinessException(ErrorCode.LEVEL_ALREADY_CLEARED);
        }

        // 星级评分：0错误→3星, 1-2错误→2星, 3+错误→1星
        int stars;
        if (errorCount == 0) {
            stars = 3;
        } else if (errorCount <= 2) {
            stars = 2;
        } else {
            stars = 1;
        }

        // 金币 = coin_reward * stars / 3
        int coinsEarned = level.getCoinReward() * stars / 3;

        // 更新进度
        if (progress == null) {
            progress = new UserLevelProgress();
            progress.setUserId(userId);
            progress.setLevelId(levelId);
            progress.setStars(stars);
            progress.setIsCompleted(1);
            progress.setAttemptCount(1);
            progress.setCompletionTime(LocalDateTime.now());
            progressMapper.insert(progress);
        } else {
            progress.setStars(stars);
            progress.setIsCompleted(1);
            progress.setCompletionTime(LocalDateTime.now());
            progressMapper.updateById(progress);
        }

        // 更新资产
        UserAsset asset = userAssetService.onLevelPassed(userId, coinsEarned, stars);

        // 检查下一关是否解锁
        Level nextLevel = findNextUnlockLevel(level);

        LevelCompletionVO vo = new LevelCompletionVO();
        vo.setStars(stars);
        vo.setCoinsEarned(coinsEarned);
        vo.setNextLevelUnlocked(nextLevel != null);
        vo.setNextLevelId(nextLevel != null ? nextLevel.getId() : null);
        vo.setNextLevelName(nextLevel != null ? nextLevel.getLevelName() : null);
        vo.setAsset(new LevelCompletionVO.AssetSnapshot(
                asset.getTotalCoins(),
                asset.getContinuousDays(),
                asset.getMaxContinuousDays(),
                asset.getTotalLevelsPassed(),
                asset.getTotalStars()
        ));
        vo.setMessage(String.format("恭喜通关！获得 %d 星，+%d 金币", stars, coinsEarned));

        return vo;
    }

    private Level findNextUnlockLevel(Level currentLevel) {
        // 找同章节内的下一个关卡
        LambdaQueryWrapper<Level> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Level::getChapterId, currentLevel.getChapterId());
        wrapper.gt(Level::getSortOrder, currentLevel.getSortOrder());
        wrapper.orderByAsc(Level::getSortOrder);
        wrapper.last("LIMIT 1");
        return levelService.listByChapter(currentLevel.getChapterId()).stream()
                .filter(l -> l.getSortOrder() > currentLevel.getSortOrder())
                .findFirst()
                .orElse(null);
    }

    // ==================== 辅助 ====================

    private void checkLevelAccess(Integer userId, Level level) {
        // 检查是否已通关（不可重复挑战）
        UserLevelProgress progress = getProgress(userId, level.getId());
        if (progress != null && progress.getIsCompleted() == 1) {
            throw new BusinessException(ErrorCode.LEVEL_ALREADY_CLEARED);
        }
        // 检查是否解锁
        if (!isLevelUnlocked(userId, level)) {
            throw new BusinessException(ErrorCode.LEVEL_LOCKED);
        }
    }

    private UserLevelProgress getOrCreateProgress(Integer userId, Integer levelId) {
        UserLevelProgress progress = getProgress(userId, levelId);
        if (progress == null) {
            progress = new UserLevelProgress();
            progress.setUserId(userId);
            progress.setLevelId(levelId);
            progress.setStars(0);
            progress.setIsCompleted(0);
            progress.setAttemptCount(0);
            progressMapper.insert(progress);
        }
        return progress;
    }

    // ==================== 关卡回顾 ====================

    /**
     * 获取已通关关卡的回顾数据：题目含正确答案 + 进度信息
     */
    public LevelReviewVO getLevelReview(Integer userId, Integer levelId) {
        Level level = levelService.findById(levelId);
        if (level == null) {
            throw new BusinessException(ErrorCode.LEVEL_NOT_FOUND);
        }

        UserLevelProgress progress = getProgress(userId, levelId);
        if (progress == null || progress.getIsCompleted() != 1) {
            throw new BusinessException(ErrorCode.LEVEL_NOT_FOUND, "该关卡尚未通关，无法回顾");
        }

        List<Question> questions = questionService.listByLevel(levelId);
        List<LevelReviewVO.ReviewQuestion> reviewQuestions = questions.stream().map(q -> {
            LevelReviewVO.ReviewQuestion rq = new LevelReviewVO.ReviewQuestion();
            rq.setId(q.getId());
            rq.setQuestionType(q.getQuestionType());
            rq.setStem(q.getStem());
            rq.setOptionA(q.getOptionA());
            rq.setOptionB(q.getOptionB());
            rq.setOptionC(q.getOptionC());
            rq.setOptionD(q.getOptionD());
            rq.setCorrectAnswer(q.getCorrectAnswer());
            rq.setExplanation(q.getExplanation());
            rq.setSortOrder(q.getSortOrder());
            return rq;
        }).collect(Collectors.toList());

        LevelReviewVO vo = new LevelReviewVO();
        vo.setLevelId(level.getId());
        vo.setLevelName(level.getLevelName());
        vo.setStars(progress.getStars());
        vo.setAttemptCount(progress.getAttemptCount());
        vo.setCompletionTime(progress.getCompletionTime());
        vo.setQuestions(reviewQuestions);
        return vo;
    }
}
