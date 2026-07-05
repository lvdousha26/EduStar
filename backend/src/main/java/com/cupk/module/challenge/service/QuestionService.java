package com.cupk.module.challenge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.challenge.entity.Question;
import com.cupk.module.challenge.mapper.QuestionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QuestionService {

    private final QuestionMapper questionMapper;

    public List<Question> listByLevel(Integer levelId) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getLevelId, levelId);
        wrapper.orderByAsc(Question::getSortOrder);
        return questionMapper.selectList(wrapper);
    }

    public Question findById(Integer id) {
        return questionMapper.selectById(id);
    }

    public Question create(Question question) {
        if (question.getSortOrder() == null) question.setSortOrder(0);
        questionMapper.insert(question);
        return question;
    }

    public Question update(Integer id, Question question) {
        question.setId(id);
        questionMapper.updateById(question);
        return questionMapper.selectById(id);
    }

    public void delete(Integer id) {
        questionMapper.deleteById(id);
    }
}
