package com.shop.order;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void diDungQuyTrinh() {
        assertTrue(OrderStatus.PENDING.canMoveTo(OrderStatus.CONFIRMED));
        assertTrue(OrderStatus.CONFIRMED.canMoveTo(OrderStatus.SHIPPING));
        assertTrue(OrderStatus.SHIPPING.canMoveTo(OrderStatus.DELIVERED));
    }

    @Test
    void khongNhayCoc() {
        assertFalse(OrderStatus.PENDING.canMoveTo(OrderStatus.DELIVERED));
    }

    @Test
    void dangGiaoThiKhongHuyDuoc() {
        assertFalse(OrderStatus.SHIPPING.canMoveTo(OrderStatus.CANCELLED));
    }

    @Test
    void daXongThiDungYen() {
        assertTrue(OrderStatus.DELIVERED.next().isEmpty());
        assertTrue(OrderStatus.CANCELLED.next().isEmpty());
    }
}
