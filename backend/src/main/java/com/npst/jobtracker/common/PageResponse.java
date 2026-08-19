package com.npst.jobtracker.common;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * The shape returned by every paginated endpoint.
 *
 * <p>Spring's own {@code Page} is not serialised directly: its JSON carries
 * framework internals and its structure is not guaranteed across versions. This
 * exposes only the fields a client needs, so the API contract stays stable.
 *
 * @param page  zero-based index of the page returned
 * @param size  maximum number of items per page
 * @param last  whether this is the final page
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
