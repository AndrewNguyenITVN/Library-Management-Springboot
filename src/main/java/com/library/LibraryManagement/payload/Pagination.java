package com.library.LibraryManagement.payload;

import org.springframework.data.domain.Page;

/** Position of the returned items in the full list. Pages start at 0. */
public record Pagination(int page, int size, long totalElements, int totalPages) {
    public static Pagination of(Page<?> page) {
        return new Pagination(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
