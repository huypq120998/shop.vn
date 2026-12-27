package com.shop.coupon;

import java.time.Instant;

public record CouponResponse(Long id, String code, CouponType type, long value, long minOrder, Long maxDiscount,
                             Instant expiresAt, Integer usageLimit, int usedCount, boolean active) {
    public static CouponResponse from(Coupon c) {
        return new CouponResponse(c.getId(), c.getCode(), c.getType(), c.getValue(), c.getMinOrder(),
                c.getMaxDiscount(), c.getExpiresAt(), c.getUsageLimit(), c.getUsedCount(), c.isActive());
    }
}
