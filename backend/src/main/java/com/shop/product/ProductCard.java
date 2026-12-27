package com.shop.product;

/** Một ô sản phẩm ở trang danh sách. */
public record ProductCard(Long id, String name, long price, int stock, int soldCount, double ratingAvg,
                          int ratingCount, Long categoryId, String categoryName, String imageUrl) {
    public static ProductCard from(Product p) {
        return new ProductCard(p.getId(), p.getName(), p.getPrice(), p.getStock(), p.getSoldCount(),
                p.getRatingAvg(), p.getRatingCount(), p.getCategory().getId(), p.getCategory().getName(),
                p.imageUrl());
    }
}
