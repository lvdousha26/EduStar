package com.cupk.module.homework.service;

import com.cupk.common.exception.BusinessException;
import com.cupk.common.infrastructure.ErrorCode;
import com.cupk.module.homework.entity.Homework;
import com.cupk.module.homework.entity.HomeworkSubmission;
import com.cupk.module.homework.mapper.HomeworkMapper;
import com.cupk.module.homework.mapper.HomeworkSubmissionMapper;
import com.cupk.security.CurrentUserInfoHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeworkService {

    private final HomeworkMapper homeworkMapper;
    private final HomeworkSubmissionMapper submissionMapper;

    // ============ 教师端 ============

    public List<Homework> listByTeacher(Integer teacherId) {
        return homeworkMapper.findByTeacher(teacherId);
    }

    public Homework create(Homework homework) {
        homeworkMapper.insert(homework);
        return homework;
    }

    public Homework update(Integer id, Homework homework) {
        findHomeworkById(id);
        homework.setId(id);
        homeworkMapper.update(homework);
        return homeworkMapper.findById(id);
    }

    public void delete(Integer id) {
        findHomeworkById(id);
        homeworkMapper.deleteById(id);
    }

    public List<HomeworkSubmission> listSubmissions(Integer homeworkId) {
        findHomeworkById(homeworkId);
        return submissionMapper.findByHomeworkId(homeworkId);
    }

    public HomeworkSubmission grade(Long submissionId, Integer score, String comment) {
        HomeworkSubmission submission = submissionMapper.findById(submissionId);
        if (submission == null) {
            throw new BusinessException(ErrorCode.SUBMISSION_NOT_FOUND);
        }
        submission.setScore(score);
        submission.setComment(comment);
        submissionMapper.updateGrade(submission);
        return submissionMapper.findById(submissionId);
    }

    // ============ 学生端 ============

    public List<Homework> listForStudent(List<Integer> classIds, Integer studentId) {
        List<Homework> homeworks = homeworkMapper.findByClassIds(classIds);
        for (Homework hw : homeworks) {
            HomeworkSubmission sub = submissionMapper.findByStudentAndHomework(hw.getId(), studentId);
            hw.setSubmissionCount(sub != null ? 1 : 0);
        }
        return homeworks;
    }

    public Homework getHomeworkDetail(Integer homeworkId) {
        return findHomeworkById(homeworkId);
    }

    public HomeworkSubmission submit(Integer homeworkId, Integer studentId, String content, String fileUrl) {
        Homework homework = findHomeworkById(homeworkId);

        if (LocalDateTime.now().isAfter(homework.getDeadline())) {
            throw new BusinessException(ErrorCode.HOMEWORK_DEADLINE_PASSED);
        }

        HomeworkSubmission existing = submissionMapper.findByStudentAndHomework(homeworkId, studentId);
        if (existing != null) {
            if (existing.getScore() != null) {
                throw new BusinessException(ErrorCode.HOMEWORK_ALREADY_SUBMITTED, "作业已批改，无法重新提交");
            }
            // 允许重做：更新已有提交
            existing.setContent(content);
            existing.setFileUrl(fileUrl);
            existing.setScore(null);
            existing.setComment(null);
            existing.setGradeTime(null);
            existing.setSubmitTime(LocalDateTime.now());
            submissionMapper.update(existing);
            return submissionMapper.findById(existing.getId());
        }

        HomeworkSubmission submission = new HomeworkSubmission();
        submission.setHomeworkId(homeworkId);
        submission.setStudentId(studentId);
        submission.setContent(content);
        submission.setFileUrl(fileUrl);
        submissionMapper.insert(submission);
        return submissionMapper.findById(submission.getId());
    }

    public HomeworkSubmission getMySubmission(Integer homeworkId, Integer studentId) {
        return submissionMapper.findByStudentAndHomework(homeworkId, studentId);
    }

    // ============ 通用 ============

    private Homework findHomeworkById(Integer id) {
        Homework homework = homeworkMapper.findById(id);
        if (homework == null) {
            throw new BusinessException(ErrorCode.HOMEWORK_NOT_FOUND);
        }
        return homework;
    }
}
