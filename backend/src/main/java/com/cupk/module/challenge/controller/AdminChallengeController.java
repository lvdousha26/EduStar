package com.cupk.module.challenge.controller;

import com.cupk.common.infrastructure.Result;
import com.cupk.module.challenge.dto.*;
import com.cupk.module.challenge.entity.Chapter;
import com.cupk.module.challenge.entity.Level;
import com.cupk.module.challenge.entity.Question;
import com.cupk.module.challenge.service.ChapterService;
import com.cupk.module.challenge.service.LevelService;
import com.cupk.module.challenge.service.QuestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminChallengeController {

    private final ChapterService chapterService;
    private final LevelService levelService;
    private final QuestionService questionService;

    // ==================== 章节管理 ====================

    @GetMapping("/chapters")
    public Result<List<Chapter>> listChapters(@RequestParam Integer courseId) {
        return Result.success(chapterService.listByCourse(courseId));
    }

    @PostMapping("/chapters")
    public Result<Chapter> createChapter(@Valid @RequestBody ChapterCreateRequest request) {
        Chapter chapter = new Chapter();
        BeanUtils.copyProperties(request, chapter);
        return Result.success("创建成功", chapterService.create(chapter));
    }

    @PutMapping("/chapters/{id}")
    public Result<Chapter> updateChapter(@PathVariable Integer id,
                                         @Valid @RequestBody ChapterUpdateRequest request) {
        Chapter chapter = new Chapter();
        BeanUtils.copyProperties(request, chapter);
        return Result.success("更新成功", chapterService.update(id, chapter));
    }

    @DeleteMapping("/chapters/{id}")
    public Result<?> deleteChapter(@PathVariable Integer id) {
        chapterService.delete(id);
        return Result.success("删除成功");
    }

    // ==================== 关卡管理 ====================

    @GetMapping("/levels")
    public Result<List<Level>> listLevels(@RequestParam Integer chapterId) {
        return Result.success(levelService.listByChapter(chapterId));
    }

    @PostMapping("/levels")
    public Result<Level> createLevel(@Valid @RequestBody LevelCreateRequest request) {
        Level level = new Level();
        BeanUtils.copyProperties(request, level);
        return Result.success("创建成功", levelService.create(level));
    }

    @PutMapping("/levels/{id}")
    public Result<Level> updateLevel(@PathVariable Integer id,
                                     @Valid @RequestBody LevelUpdateRequest request) {
        Level level = new Level();
        BeanUtils.copyProperties(request, level);
        return Result.success("更新成功", levelService.update(id, level));
    }

    @DeleteMapping("/levels/{id}")
    public Result<?> deleteLevel(@PathVariable Integer id) {
        levelService.delete(id);
        return Result.success("删除成功");
    }

    // ==================== 习题管理 ====================

    @GetMapping("/questions")
    public Result<List<Question>> listQuestions(@RequestParam Integer levelId) {
        return Result.success(questionService.listByLevel(levelId));
    }

    @PostMapping("/questions")
    public Result<Question> createQuestion(@Valid @RequestBody QuestionCreateRequest request) {
        Question question = new Question();
        BeanUtils.copyProperties(request, question);
        return Result.success("创建成功", questionService.create(question));
    }

    @PutMapping("/questions/{id}")
    public Result<Question> updateQuestion(@PathVariable Integer id,
                                           @Valid @RequestBody QuestionUpdateRequest request) {
        Question question = new Question();
        BeanUtils.copyProperties(request, question);
        return Result.success("更新成功", questionService.update(id, question));
    }

    @DeleteMapping("/questions/{id}")
    public Result<?> deleteQuestion(@PathVariable Integer id) {
        questionService.delete(id);
        return Result.success("删除成功");
    }
}
