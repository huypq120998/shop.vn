package com.shop.coupon;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CouponTest {

    @Test
    void giamTheoPhanTramCoGioiHan() {
        Coupon c = new Coupon("GIAM10", CouponType.PERCENT, 10, 0, 50_000L, null, null, true);
        assertEquals(30_000, c.discountFor(300_000));   // 10% của 300k
        assertEquals(50_000, c.discountFor(900_000));   // 10% là 90k, nhưng tối đa 50k
    }

    @Test
    void giamTienCoDinhKhongVuotTongTien() {
        Coupon c = new Coupon("GIAM50K", CouponType.FIXED, 50_000, 0, null, null, null, true);
        assertEquals(50_000, c.discountFor(200_000));
        assertEquals(30_000, c.discountFor(30_000));    // không giảm quá số tiền hàng
    }

    @Test
    void hetHan() {
        Instant now = Instant.now();
        Coupon c = new Coupon("CU", CouponType.FIXED, 10_000, 0, null, now.minus(Duration.ofMinutes(1)), null, true);
        assertTrue(c.isExpired(now));
    }
}
