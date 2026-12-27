package com.shop.coupon;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "coupons")
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CouponType type;

    @Column(nullable = false)
    private long value;

    @Column(nullable = false)
    private long minOrder;

    private Long maxDiscount;

    private Instant expiresAt;

    private Integer usageLimit;

    @Column(nullable = false)
    private int usedCount;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Coupon() {}

    public Coupon(String code, CouponType type, long value, long minOrder, Long maxDiscount, Instant expiresAt,
                  Integer usageLimit, boolean active) {
        this.code = code;
        update(type, value, minOrder, maxDiscount, expiresAt, usageLimit, active);
    }

    public void update(CouponType type, long value, long minOrder, Long maxDiscount, Instant expiresAt,
                       Integer usageLimit, boolean active) {
        this.type = type;
        this.value = value;
        this.minOrder = minOrder;
        this.maxDiscount = maxDiscount;
        this.expiresAt = expiresAt;
        this.usageLimit = usageLimit;
        this.active = active;
    }

    /**
     * Số tiền được giảm cho đơn có tổng tiền hàng là subtotal.
     * Ví dụ PERCENT 10%, tối đa 50.000: đơn 300.000 giảm 30.000, đơn 900.000 chỉ giảm 50.000.
     * Không bao giờ giảm quá tổng tiền hàng.
     */
    public long discountFor(long subtotal) {
        long discount = type == CouponType.PERCENT ? subtotal * value / 100 : value;
        if (type == CouponType.PERCENT && maxDiscount != null) {
            discount = Math.min(discount, maxDiscount);
        }
        return Math.min(discount, subtotal);
    }

    public boolean isExpired(Instant now) {
        return expiresAt != null && now.isAfter(expiresAt);
    }

    public boolean isUsedUp() {
        return usageLimit != null && usedCount >= usageLimit;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public CouponType getType() { return type; }
    public long getValue() { return value; }
    public long getMinOrder() { return minOrder; }
    public Long getMaxDiscount() { return maxDiscount; }
    public Instant getExpiresAt() { return expiresAt; }
    public Integer getUsageLimit() { return usageLimit; }
    public int getUsedCount() { return usedCount; }
    public boolean isActive() { return active; }
}
