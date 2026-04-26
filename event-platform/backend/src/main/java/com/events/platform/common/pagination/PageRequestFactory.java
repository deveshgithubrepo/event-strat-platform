package com.events.platform.common.pagination;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageRequestFactory {

    private static final int MAX_PAGE_SIZE = 200;

    private PageRequestFactory() {}

    public static Pageable of(Integer page, Integer size, String sort) {
        int p = page == null || page < 0 ? 0 : page;
        int s = size == null || size <= 0 ? 20 : Math.min(size, MAX_PAGE_SIZE);
        if (sort == null || sort.isBlank()) {
            return PageRequest.of(p, s);
        }
        String[] parts = sort.split(",");
        Sort.Direction direction = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc")
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return PageRequest.of(p, s, Sort.by(direction, parts[0].trim()));
    }
}
