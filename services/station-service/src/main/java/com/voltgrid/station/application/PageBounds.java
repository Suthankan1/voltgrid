package com.voltgrid.station.application;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Shared GraphQL/list page bounds for Station Service (VG-205).
 * Explicit sizes outside 1..MAX_PAGE_SIZE are rejected; omitted pagination
 * remains capped at MAX_UNPAGINATED_LIMIT for compatibility.
 */
public final class PageBounds {

    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int MAX_UNPAGINATED_LIMIT = 500;
    public static final int DEFAULT_PAGE_SIZE = 20;

    private PageBounds() {
    }

    public static int requirePageSize(int size) {
        if (size < MIN_PAGE_SIZE || size > MAX_PAGE_SIZE) {
            throw new InvalidPageSizeException(MIN_PAGE_SIZE, MAX_PAGE_SIZE);
        }
        return size;
    }

    public static int requirePage(int page) {
        return Math.max(0, page);
    }

    /**
     * When both page and size are provided, validate size. When either is null,
     * fall back to a single capped page for unpaginated callers.
     */
    public static Pageable resolve(Integer page, Integer size) {
        if (page != null && size != null) {
            return PageRequest.of(requirePage(page), requirePageSize(size));
        }
        if (size != null) {
            return PageRequest.of(0, requirePageSize(size));
        }
        if (page != null) {
            return PageRequest.of(requirePage(page), DEFAULT_PAGE_SIZE);
        }
        return PageRequest.of(0, MAX_UNPAGINATED_LIMIT);
    }

    public static int resolveSizeOrUnpaginated(Integer size) {
        if (size == null) {
            return MAX_UNPAGINATED_LIMIT;
        }
        return requirePageSize(size);
    }

    public static int resolvePageOrZero(Integer page) {
        if (page == null) {
            return 0;
        }
        return requirePage(page);
    }
}
