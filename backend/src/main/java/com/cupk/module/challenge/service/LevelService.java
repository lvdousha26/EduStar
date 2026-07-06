package com.cupk.module.challenge.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cupk.module.challenge.entity.Level;
import com.cupk.module.challenge.mapper.LevelMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LevelService {

    private final LevelMapper levelMapper;

    public List<Level> listByChapter(Integer chapterId) {
        LambdaQueryWrapper<Level> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Level::getChapterId, chapterId);
        wrapper.orderByAsc(Level::getSortOrder);
        return levelMapper.selectList(wrapper);
    }

    public Level findById(Integer id) {
        return levelMapper.selectById(id);
    }

    public Level create(Level level) {
        if (level.getSortOrder() == null) level.setSortOrder(0);
        if (level.getRequiredStars() == null) level.setRequiredStars(1);
        if (level.getCoinReward() == null) level.setCoinReward(0);
        // 未指定前置关卡时，自动设为同章节内最后一个关卡（实现连续解锁链）
        if (level.getPrerequisiteLevelId() == null || level.getPrerequisiteLevelId() <= 0) {
            List<Level> existing = listByChapter(level.getChapterId());
            if (existing != null && !existing.isEmpty()) {
                Level last = existing.stream()
                    .max((a, b) -> Integer.compare(
                        a.getSortOrder() != null ? a.getSortOrder() : 0,
                        b.getSortOrder() != null ? b.getSortOrder() : 0))
                    .orElse(null);
                if (last != null) {
                    level.setPrerequisiteLevelId(last.getId());
                }
            }
        }
        levelMapper.insert(level);
        return level;
    }

    public Level update(Integer id, Level level) {
        level.setId(id);
        levelMapper.updateById(level);
        return levelMapper.selectById(id);
    }

    public void delete(Integer id) {
        levelMapper.deleteById(id);
    }
}
