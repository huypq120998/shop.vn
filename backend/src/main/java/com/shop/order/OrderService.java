package com.shop.order;

import com.shop.cart.CartItem;
import com.shop.cart.CartService;
import com.shop.common.ApiException;
import com.shop.common.PageResponse;
import com.shop.common.Text;
import com.shop.coupon.Coupon;
import com.shop.coupon.CouponService;
import com.shop.product.Product;
import com.shop.product.ProductRepository;
import com.shop.user.User;
import com.shop.user.UserRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderService {
    /** Đơn từ 500.000đ được miễn phí giao hàng, dưới mức đó tính 30.000đ. */
    public static final long FREE_SHIPPING_FROM = 500_000;
    public static final long SHIPPING_FEE = 30_000;

    public record CheckoutInput(String recipientName, String phone, String address, String note,
                                PaymentMethod paymentMethod, String couponCode) {}

    private final ShopOrderRepository orders;
    private final CartService cart;
    private final ProductRepository products;
    private final CouponService coupons;
    private final UserRepository users;

    public OrderService(ShopOrderRepository orders, CartService cart, ProductRepository products,
                        CouponService coupons, UserRepository users) {
        this.orders = orders;
        this.cart = cart;
        this.products = products;
        this.coupons = coupons;
        this.users = users;
    }

    /**
     * ĐẶT HÀNG. Toàn bộ hàm chạy trong MỘT transaction: bất kỳ bước nào lỗi (hết hàng, mã hết lượt...)
     * thì mọi thứ đã làm trước đó (trừ kho của các món khác, giữ lượt mã) đều bị hủy theo.
     */
    public OrderResponses.Detail place(CheckoutInput in, User me) {
        List<CartItem> items = cart.items(me);
        if (items.isEmpty()) {
            throw ApiException.badRequest("Giỏ hàng đang trống");
        }

        ShopOrder order = new ShopOrder(me, Text.clean(in.recipientName()), Text.clean(in.phone()),
                Text.clean(in.address()), Text.clean(in.note()), in.paymentMethod());
        long subtotal = 0;
        for (CartItem item : items) {
            Product p = item.getProduct();
            // Trừ kho ngay trong câu UPDATE có điều kiện: xem ProductRepository.decreaseStock
            if (products.decreaseStock(p.getId(), item.getQuantity()) == 0) {
                Integer left = products.findStock(p.getId());
                throw ApiException.conflict(!p.isActive() ? "\"" + p.getName() + "\" đã ngừng bán"
                        : "\"" + p.getName() + "\" chỉ còn " + (left == null ? 0 : left) + " sản phẩm");
            }
            order.addItem(p, item.getQuantity());
            subtotal += p.getPrice() * item.getQuantity();
        }

        long discount = 0;
        String code = null;
        if (!Text.clean(in.couponCode()).isEmpty()) {
            Coupon coupon = coupons.requireUsable(in.couponCode(), subtotal);
            if (!coupons.use(coupon)) {
                throw ApiException.conflict("Mã giảm giá vừa hết lượt dùng");
            }
            discount = coupon.discountFor(subtotal);
            code = coupon.getCode();
        }
        long shipping = subtotal >= FREE_SHIPPING_FROM ? 0 : SHIPPING_FEE;
        order.setAmounts(subtotal, discount, shipping, code);

        orders.save(order);       // lưu đơn, kèm luôn các dòng sản phẩm và sự kiện (cascade)
        cart.clear(me);           // đặt xong thì xóa giỏ
        users.findById(me.getId()).ifPresent(u -> u.rememberShipping(order.getPhone(), order.getAddress()));
        return OrderResponses.Detail.from(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponses.Summary> listMine(int page, User me) {
        return PageResponse.of(orders.findByUser_IdOrderByIdDesc(me.getId(), PageRequest.of(Math.max(page, 0), 10))
                .map(o -> OrderResponses.Summary.from(o, false)));
    }

    @Transactional(readOnly = true)
    public OrderResponses.Detail getMine(Long id, User me) {
        return OrderResponses.Detail.from(requireMine(id, me));
    }

    /** Khách chỉ tự hủy được khi đơn còn chờ xác nhận. */
    public OrderResponses.Detail cancelMine(Long id, String reason, User me) {
        ShopOrder order = requireMine(id, me);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw ApiException.conflict("Đơn đã được xác nhận, không tự hủy được nữa. Hãy liên hệ shop");
        }
        String why = Text.clean(reason);
        cancel(order, why.isEmpty() ? "Khách hủy đơn" : "Khách hủy đơn: " + why);
        return OrderResponses.Detail.from(order);
    }

    /** Thanh toán GIẢ LẬP cho đơn chuyển khoản. Dự án thật sẽ nhận kết quả từ cổng thanh toán như VNPay. */
    public OrderResponses.Detail payMine(Long id, User me) {
        ShopOrder order = requireMine(id, me);
        if (order.getPaymentMethod() != PaymentMethod.BANK_TRANSFER) {
            throw ApiException.badRequest("Đơn này trả tiền khi nhận hàng");
        }
        if (order.isPaid()) {
            return OrderResponses.Detail.from(order); // bấm 2 lần cũng không sao (idempotent)
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw ApiException.conflict("Đơn đã hủy");
        }
        order.markPaid("Đã thanh toán chuyển khoản (giả lập)");
        return OrderResponses.Detail.from(order);
    }

    // ---------- Trang quản trị ----------

    @Transactional(readOnly = true)
    public PageResponse<OrderResponses.Summary> search(OrderStatus status, String q, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100),
                Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(orders.search(status, Text.clean(q), Text.likePattern(q), pageable)
                .map(o -> OrderResponses.Summary.from(o, true)));
    }

    @Transactional(readOnly = true)
    public OrderResponses.Detail get(Long id) {
        return OrderResponses.Detail.from(require(id));
    }

    public OrderResponses.Detail changeStatus(Long id, OrderStatus target, String note) {
        ShopOrder order = require(id);
        if (!order.getStatus().canMoveTo(target)) {
            throw ApiException.conflict("Không chuyển được từ \"" + order.getStatus().label()
                    + "\" sang \"" + target.label() + "\"");
        }
        if (target == OrderStatus.CANCELLED) {
            cancel(order, Text.clean(note).isEmpty() ? "Shop hủy đơn" : "Shop hủy đơn: " + Text.clean(note));
        } else {
            order.moveTo(target, Text.clean(note));
        }
        return OrderResponses.Detail.from(order);
    }

    /** Hủy đơn: trả hàng về kho, trả lại lượt dùng mã giảm giá. */
    private void cancel(ShopOrder order, String note) {
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                products.increaseStock(item.getProduct().getId(), item.getQuantity());
            }
        }
        if (order.getCouponCode() != null) {
            coupons.release(order.getCouponCode());
        }
        order.moveTo(OrderStatus.CANCELLED, note);
    }

    private ShopOrder require(Long id) {
        return orders.findWithItemsById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn hàng"));
    }

    /** Đơn của người khác thì báo "không tìm thấy", để không lộ là đơn đó có tồn tại. */
    private ShopOrder requireMine(Long id, User me) {
        ShopOrder order = require(id);
        if (!order.getUser().getId().equals(me.getId())) {
            throw ApiException.notFound("Không tìm thấy đơn hàng");
        }
        return order;
    }
}
