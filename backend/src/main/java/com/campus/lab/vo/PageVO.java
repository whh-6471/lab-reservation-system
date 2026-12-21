package com.campus.lab.vo;

import lombok.Data;

import java.util.List;

/**
 * 分页出参：{ list, total, page, size }
 */
@Data
public class PageVO<T> {

    private List<T> list;
    private long total;
    private int page;
    private int size;

    public static <T> PageVO<T> of(List<T> list, long total, int page, int size) {
        PageVO<T> vo = new PageVO<>();
        vo.setList(list);
        vo.setTotal(total);
        vo.setPage(page);
        vo.setSize(size);
        return vo;
    }
}
