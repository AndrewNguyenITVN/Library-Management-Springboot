package com.library.LibraryManagement.utils;

import com.library.LibraryManagement.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Builds the page request shared by all list endpoints. */
public final class PageRequests {
    public static final String DEFAULT_PAGE = "0";
    public static final String DEFAULT_SIZE = "20";
    private static final int MAX_SIZE = 100;

    private PageRequests() {
    }

    /** Sorts by id, because pages are only consistent when the order is fixed. */
    public static Pageable of(int page, int size) {
        if (page < 0) {
            throw BusinessException.badRequest("page phải từ 0 trở lên");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw BusinessException.badRequest("size phải từ 1 đến " + MAX_SIZE);
        }
        return PageRequest.of(page, size, Sort.by("id"));
    }
}
