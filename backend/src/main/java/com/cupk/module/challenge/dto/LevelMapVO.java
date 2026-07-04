package com.cupk.module.challenge.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class LevelMapVO {
    private Integer courseId;
    private String courseName;
    private List<ChapterWithLevels> chapters;

    @Data
    @AllArgsConstructor
    public static class ChapterWithLevels {
        private Integer chapterId;
        private String chapterName;
        private List<LevelNodeVO> levels;
    }
}
