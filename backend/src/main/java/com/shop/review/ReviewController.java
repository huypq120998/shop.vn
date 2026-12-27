package com.shop.review;

import com.shop.common.PageResponse;
import com.shop.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
public class ReviewController {

    public record ReviewRequest(@Min(value = 1, message = "Chọn từ 1 đến 5 sao") @Max(value = 5, message = "Chọn từ 1 đến 5 sao")
                                int rating,
                                @Size(max = 2000, message = "Nhận xét tối đa 2000 ký tự") String comment) {}

    private final ReviewService service;
    private final CurrentUser currentUser;

    public ReviewController(ReviewService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** Công khai (GET dưới /api/products). */
    @GetMapping("/api/products/{productId}/reviews")
    public PageResponse<ReviewService.ReviewResponse> list(@PathVariable Long productId,
                                                           @RequestParam(defaultValue = "0") int page) {
        return service.list(productId, page);
    }

    /** Cần đăng nhập: nằm dưới /api/me chứ không dưới /api/products (xem CookieBearerTokenResolver). */
    @GetMapping("/api/me/reviews/{productId}")
    public ReviewService.Eligibility eligibility(@PathVariable Long productId, Principal principal) {
        return service.eligibility(productId, currentUser.get(principal));
    }

    @PutMapping("/api/me/reviews/{productId}")
    public ReviewService.ReviewResponse save(@PathVariable Long productId, @Valid @RequestBody ReviewRequest body,
                                             Principal principal) {
        return service.save(productId, body.rating(), body.comment(), currentUser.get(principal));
    }
}
