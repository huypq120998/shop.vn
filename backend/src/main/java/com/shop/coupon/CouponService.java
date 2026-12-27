package com.shop.coupon;

import com.shop.common.ApiException;
import com.shop.common.Text;
import java.text.NumberFormat;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CouponService {

    /** Dữ liệu tạo hoặc sửa mã, đã được Controller kiểm tra. */
    public record CouponInput(String code, CouponType type, long value, long minOrder, Long maxDiscount,
                              Instant expiresAt, Integer usageLimit, boolean active) {}

    private final CouponRepository coupons;

    public CouponService(CouponRepository coupons) {
        this.coupons = coupons;
    }

    /** Tìm mã và kiểm tra còn dùng được cho đơn có tổng tiền hàng subtotal. */
    @Transactional(readOnly = true)
    public Coupon requireUsable(String code, long subtotal) {
        Coupon c = coupons.findByCodeIgnoreCase(Text.clean(code))
                .orElseThrow(() -> ApiException.badRequest("Mã giảm giá không tồn tại"));
        if (!c.isActive() || c.isExpired(Instant.now())) {
            throw ApiException.badRequest("Mã giảm giá đã hết hạn");
        }
        if (c.isUsedUp()) {
            throw ApiException.badRequest("Mã giảm giá đã hết lượt dùng");
        }
        if (subtotal < c.getMinOrder()) {
            throw ApiException.badRequest("Mã này chỉ áp dụng cho đơn từ " + vnd(c.getMinOrder()));
        }
        return c;
    }

    /** Lúc đặt hàng: giữ một lượt dùng. Trả về false nếu vừa có người khác dùng mất lượt cuối. */
    public boolean use(Coupon c) {
        return coupons.tryUse(c.getId()) == 1;
    }

    public void release(String code) {
        coupons.release(code);
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> list() {
        return coupons.findAllByOrderByIdDesc().stream().map(CouponResponse::from).toList();
    }

    public CouponResponse create(CouponInput in) {
        String code = Text.clean(in.code()).toUpperCase(Locale.ROOT);
        if (coupons.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Mã " + code + " đã có");
        }
        validate(in);
        return CouponResponse.from(coupons.save(new Coupon(code, in.type(), in.value(), in.minOrder(),
                in.maxDiscount(), in.expiresAt(), in.usageLimit(), in.active())));
    }

    public CouponResponse update(Long id, CouponInput in) {
        Coupon c = coupons.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy mã"));
        validate(in);
        c.update(in.type(), in.value(), in.minOrder(), in.maxDiscount(), in.expiresAt(), in.usageLimit(), in.active());
        return CouponResponse.from(c);
    }

    public void delete(Long id) {
        coupons.deleteById(id);
    }

    private static void validate(CouponInput in) {
        if (in.type() == CouponType.PERCENT && in.value() > 100) {
            throw ApiException.badRequest("Giảm theo % thì tối đa 100");
        }
    }

    static String vnd(long amount) {
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(amount) + "đ";
    }
}
