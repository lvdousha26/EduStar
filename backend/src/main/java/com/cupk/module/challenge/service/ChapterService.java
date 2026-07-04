package com.cupk.module.challenge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.challenge.entity.Chapter;
import com.cupk.module.challenge.mapper.ChapterMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChapterService {

    private final ChapterMapper chapterMapper;

    public List<Chapter> listByCourse(Integer courseId) {
        LambdaQueryWrapper<Chapter> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Chapter::getCourseId, courseId);
        wrapper.orderByAsc(Chapter::getSortOrder);
        return chapterMapper.selectList(wrapper);
    }

    public Chapter findById(Integer id) {
        return chapterMapper.selectById(id);
    }

    public Chapter create(Chapter chapter) {
        if (chapter.getSortOrder() == null) {
            chapter.setSortOrder(0);
        }
        chapterMapper.insert(chapter);
        return chapter;
    }

    public Chapter update(Integer id, Chapter chapter) {
        chapter.setId(id);
        chapterMapper.updateById(chapter);
        return chapterMapper.selectById(id);
    }

    public void delete(Integer id) {
        chapterMapper.deleteById(id);
    }
}
