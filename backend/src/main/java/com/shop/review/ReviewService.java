package com.shop.review;

import com.shop.common.ApiException;
import com.shop.common.PageResponse;
import com.shop.common.Text;
import com.shop.product.Product;
import com.shop.product.ProductService;
import com.shop.user.User;
import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReviewService {

    public record ReviewResponse(Long id, int rating, String comment, String userName, Instant createdAt) {
        static ReviewResponse from(Review r) {
            return new ReviewResponse(r.getId(), r.getRating(), r.getComment(), r.getUser().getName(), r.getCreatedAt());
        }
    }

    /** Trang chi tiết sản phẩm hỏi: tôi có được đánh giá không, và tôi đã đánh giá gì. */
    public record Eligibility(boolean canReview, ReviewResponse myReview) {}

    private final ReviewRepository reviews;
    private final ProductService products;

    public ReviewService(ReviewRepository reviews, ProductService products) {
        this.reviews = reviews;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> list(Long productId, int page) {
        return PageResponse.of(reviews.findByProduct_IdOrderByIdDesc(productId, PageRequest.of(Math.max(page, 0), 5))
                .map(ReviewResponse::from));
    }

    @Transactional(readOnly = true)
    public Eligibility eligibility(Long productId, User me) {
        return new Eligibility(reviews.hasReceived(me.getId(), productId),
                reviews.findByProduct_IdAndUser_Id(productId, me.getId()).map(ReviewResponse::from).orElse(null));
    }

    /** Chỉ người đã nhận hàng mới được đánh giá. Đánh giá lại thì sửa bài cũ. */
    public ReviewResponse save(Long productId, int rating, String comment, User me) {
        Product product = products.require(productId);
        if (!reviews.hasReceived(me.getId(), productId)) {
            throw ApiException.forbidden("Chỉ khách đã nhận được hàng mới đánh giá được");
        }
        Review review = reviews.findByProduct_IdAndUser_Id(productId, me.getId())
                .orElseGet(() -> new Review(product, me, rating, Text.clean(comment)));
        review.update(rating, Text.clean(comment));
        reviews.saveAndFlush(review);

        // Tính lại điểm trung bình và lưu sẵn vào sản phẩm, để trang danh sách khỏi phải tính mỗi lần
        Double avg = reviews.averageRating(productId);
        product.updateRating(avg == null ? 0 : avg, (int) reviews.countByProduct_Id(productId));
        return ReviewResponse.from(review);
    }
}
