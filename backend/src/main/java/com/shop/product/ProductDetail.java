package com.shop.product;

import java.time.Instant;

/** Trang chi tiết, và cả trang quản trị (cần thêm active, version). */
public record ProductDetail(Long id, String name, String description, long price, int stock, int soldCount,
                            double ratingAvg, int ratingCount, Long categoryId, String categoryName,
                            String imageUrl, boolean active, long version, Instant createdAt) {
    public static ProductDetail from(Product p) {
        return new ProductDetail(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getStock(),
                p.getSoldCount(), p.getRatingAvg(), p.getRatingCount(), p.getCategory().getId(),
                p.getCategory().getName(), p.imageUrl(), p.isActive(), p.getVersion(), p.getCreatedAt());
    }
}
