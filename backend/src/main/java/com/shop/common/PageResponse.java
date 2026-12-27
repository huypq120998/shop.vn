package com.shop.common;

import java.util.List;
import org.springframework.data.domain.Page;

/** Một trang dữ liệu. Không trả thẳng Page của Spring vì JSON của nó có thể đổi giữa các phiên bản. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
