package com.shop.order;

import com.shop.product.Product;
import com.shop.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

/**
 * Đơn hàng. Class tên ShopOrder chứ không phải Order, vì ORDER là từ khóa của SQL và JPQL
 * ("order by"). Đặt tên trùng từ khóa dễ làm câu query bị hiểu sai.
 */
@Entity
@Table(name = "orders")
public class ShopOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Column(nullable = false)
    private boolean paid;

    @Column(nullable = false, length = 100)
    private String recipientName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(nullable = false, length = 500)
    private String note = "";

    @Column(nullable = false)
    private long subtotal;

    @Column(nullable = false)
    private long discount;

    @Column(nullable = false)
    private long shippingFee;

    @Column(nullable = false)
    private long total;

    @Column(length = 30)
    private String couponCode;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    /**
     * @OneToMany: một đơn có nhiều dòng sản phẩm. mappedBy = "order": khóa ngoại nằm ở OrderItem.order.
     * cascade = ALL: lưu, xóa đơn thì các dòng cũng được lưu, xóa theo.
     * @BatchSize: hiện danh sách 20 đơn thì tải dòng sản phẩm của cả 20 đơn trong MỘT câu SQL,
     * thay vì 20 câu (lại là cách chữa N+1).
     */
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @BatchSize(size = 50)
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderEvent> events = new ArrayList<>();

    protected ShopOrder() {}

    public ShopOrder(User user, String recipientName, String phone, String address, String note,
                     PaymentMethod paymentMethod) {
        this.user = user;
        this.recipientName = recipientName;
        this.phone = phone;
        this.address = address;
        this.note = note;
        this.paymentMethod = paymentMethod;
        events.add(new OrderEvent(this, OrderStatus.PENDING, "Đặt hàng thành công"));
    }

    /** Chép tên và giá của sản phẩm LÚC NÀY vào đơn. */
    public void addItem(Product product, int quantity) {
        items.add(new OrderItem(this, product, quantity));
    }

    public void setAmounts(long subtotal, long discount, long shippingFee, String couponCode) {
        this.subtotal = subtotal;
        this.discount = discount;
        this.shippingFee = shippingFee;
        this.couponCode = couponCode;
        this.total = subtotal - discount + shippingFee;
    }

    /** Đổi trạng thái. Không kiểm tra luật ở đây: OrderService kiểm tra trước khi gọi. */
    public void moveTo(OrderStatus target, String note) {
        this.status = target;
        events.add(new OrderEvent(this, target, note));
        if (target == OrderStatus.DELIVERED && paymentMethod == PaymentMethod.COD) {
            this.paid = true; // giao hàng thu tiền: giao xong là đã trả
        }
    }

    public void markPaid(String note) {
        this.paid = true;
        events.add(new OrderEvent(this, status, note));
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public OrderStatus getStatus() { return status; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public boolean isPaid() { return paid; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getNote() { return note; }
    public long getSubtotal() { return subtotal; }
    public long getDiscount() { return discount; }
    public long getShippingFee() { return shippingFee; }
    public long getTotal() { return total; }
    public String getCouponCode() { return couponCode; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }
    public List<OrderEvent> getEvents() { return events; }
}
