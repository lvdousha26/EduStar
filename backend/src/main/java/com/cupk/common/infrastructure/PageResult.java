package com.cupk.common.infrastructure;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    private List<T> records;
    private long total;
    private int pageNo;
    private int pageSize;
    private int pages;

    /**
     * 根据 MyBatis-Plus 分页结果构建 PageResult
     *
     * @param page MyBatis-Plus 分页对象
     * @param <T>  数据记录类型
     * @return PageResult
     */
    public static <T> PageResult<T> from(Page<T> page) {
        return new PageResult<>(
                page.getRecords(),
                page.getTotal(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                (int) page.getPages()
        );
    }
}
