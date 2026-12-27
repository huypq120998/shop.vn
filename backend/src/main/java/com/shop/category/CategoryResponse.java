package com.shop.category;

/** Danh mục kèm số sản phẩm đang bán. Tạo thẳng từ câu JPQL trong CategoryRepository. */
public record CategoryResponse(Long id, String name, Long productCount) {}
