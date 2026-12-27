package com.shop.coupon;

import com.shop.cart.CartService;
import com.shop.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class CouponController {

    public record CheckRequest(@NotBlank(message = "Chưa nhập mã") String code) {}

    public record CheckResponse(String code, long subtotal, long discount) {}

    public record CouponRequest(
            @NotBlank(message = "Chưa nhập mã")
            @Pattern(regexp = "[A-Za-z0-9_-]{3,30}", message = "Mã gồm 3–30 chữ cái, số, - hoặc _") String code,
            @NotNull(message = "Chưa chọn loại") CouponType type,
            @NotNull(message = "Chưa nhập mức giảm") @Min(value = 1, message = "Mức giảm phải lớn hơn 0") Long value,
            @Min(value = 0, message = "Đơn tối thiểu không được âm") long minOrder,
            @Min(value = 1, message = "Giảm tối đa phải lớn hơn 0") Long maxDiscount,
            Instant expiresAt,
            @Min(value = 1, message = "Số lượt phải lớn hơn 0") @Max(value = 1_000_000, message = "Số lượt quá lớn")
            Integer usageLimit,
            boolean active) {

        CouponService.CouponInput toInput() {
            return new CouponService.CouponInput(code, type, value, minOrder, maxDiscount, expiresAt, usageLimit, active);
        }
    }

    private final CouponService service;
    private final CartService cart;
    private final CurrentUser currentUser;

    public CouponController(CouponService service, CartService cart, CurrentUser currentUser) {
        this.service = service;
        this.cart = cart;
        this.currentUser = currentUser;
    }

    /** Khách nhập mã ở trang thanh toán: tính thử số tiền được giảm với giỏ hàng hiện tại. */
    @PostMapping("/api/coupons/check")
    public CheckResponse check(@Valid @RequestBody CheckRequest body, Principal principal) {
        long subtotal = cart.get(currentUser.get(principal)).subtotal();
        Coupon c = service.requireUsable(body.code(), subtotal);
        return new CheckResponse(c.getCode(), subtotal, c.discountFor(subtotal));
    }

    @GetMapping("/api/admin/coupons")
    public List<CouponResponse> list() {
        return service.list();
    }

    @PostMapping("/api/admin/coupons")
    @ResponseStatus(HttpStatus.CREATED)
    public CouponResponse create(@Valid @RequestBody CouponRequest body) {
        return service.create(body.toInput());
    }

    @PutMapping("/api/admin/coupons/{id}")
    public CouponResponse update(@PathVariable Long id, @Valid @RequestBody CouponRequest body) {
        return service.update(id, body.toInput());
    }

    @DeleteMapping("/api/admin/coupons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
