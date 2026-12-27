package com.shop.cart;

import java.util.List;

public record CartResponse(List<Line> items, int totalQuantity, long subtotal) {

    /** available = false: sản phẩm vừa bị ẩn, hoặc trong kho không còn đủ số lượng trong giỏ. */
    public record Line(Long productId, String name, long price, int stock, boolean available, String imageUrl,
                       int quantity, long lineTotal) {}

    static CartResponse from(List<CartItem> items) {
        List<Line> lines = items.stream().map(c -> {
            var p = c.getProduct();
            boolean available = p.isActive() && p.getStock() >= c.getQuantity();
            return new Line(p.getId(), p.getName(), p.getPrice(), p.getStock(), available, p.imageUrl(),
                    c.getQuantity(), p.getPrice() * c.getQuantity());
        }).toList();
        int quantity = lines.stream().mapToInt(Line::quantity).sum();
        long subtotal = lines.stream().mapToLong(Line::lineTotal).sum();
        return new CartResponse(lines, quantity, subtotal);
    }
}
