package com.smartcampus.campusIntellect.campus.dto;

import lombok.Getter;

import java.util.List;

/**
 * One page of results.
 *
 * <p>Carries the totals as well as the rows, because a list that cannot say "25 of 340" has to
 * make a second call to find out, and the query that produced the page already knows.
 *
 * @param <T> what the page holds
 */
@Getter
public class PagedResponse<T> {

    private final List<T> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;

    public PagedResponse(List<T> content, int page, int size, long totalElements) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
    }
}
