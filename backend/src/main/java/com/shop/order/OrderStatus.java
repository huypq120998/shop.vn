package com.shop.order;

import java.util.List;

/**
 * Trạng thái đơn hàng và LUẬT CHUYỂN TRẠNG THÁI (state machine).
 *
 *   PENDING ──► CONFIRMED ──► SHIPPING ──► DELIVERED
 *      │            │
 *      └────────────┴──► CANCELLED
 *
 * Đơn đang giao không hủy được, đơn đã giao hay đã hủy thì đứng yên.
 */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    SHIPPING("Đang giao"),
    DELIVERED("Đã giao"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Từ trạng thái này được phép chuyển sang những trạng thái nào. */
    public List<OrderStatus> next() {
        return switch (this) {
            case PENDING -> List.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> List.of(SHIPPING, CANCELLED);
            case SHIPPING -> List.of(DELIVERED);
            case DELIVERED, CANCELLED -> List.of();
        };
    }

    public boolean canMoveTo(OrderStatus target) {
        return next().contains(target);
    }
}
