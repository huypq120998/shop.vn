package com.shop.order;

import java.time.Instant;
import java.util.List;

/** Các record trả về cho web. Gom vào một file vì chúng đi cùng nhau. */
public final class OrderResponses {
    private OrderResponses() {}

    /** Một dòng ở danh sách đơn. */
    public record Summary(Long id, OrderStatus status, String statusLabel, PaymentMethod paymentMethod, boolean paid,
                          long total, int itemCount, String firstItemName, String recipientName,
                          String customerEmail, Instant createdAt) {
        static Summary from(ShopOrder o, boolean withEmail) {
            List<OrderItem> items = o.getItems();
            return new Summary(o.getId(), o.getStatus(), o.getStatus().label(), o.getPaymentMethod(), o.isPaid(),
                    o.getTotal(), items.stream().mapToInt(OrderItem::getQuantity).sum(),
                    items.isEmpty() ? "" : items.get(0).getProductName(), o.getRecipientName(),
                    withEmail ? o.getUser().getEmail() : null, o.getCreatedAt());
        }
    }

    public record Item(Long productId, String productName, long unitPrice, int quantity, long lineTotal,
                       String imageUrl) {}

    public record Event(OrderStatus status, String statusLabel, String note, Instant createdAt) {}

    /** Chi tiết đơn. nextStatuses: các nút trang quản trị được phép hiện. */
    public record Detail(Long id, OrderStatus status, String statusLabel, PaymentMethod paymentMethod, boolean paid,
                         String recipientName, String phone, String address, String note,
                         long subtotal, long discount, long shippingFee, long total, String couponCode,
                         Instant createdAt, List<Item> items, List<Event> events, List<OrderStatus> nextStatuses,
                         boolean canCancel) {
        static Detail from(ShopOrder o) {
            List<Item> items = o.getItems().stream().map(i -> new Item(
                    i.getProduct() == null ? null : i.getProduct().getId(), i.getProductName(), i.getUnitPrice(),
                    i.getQuantity(), i.getLineTotal(), i.getProduct() == null ? null : i.getProduct().imageUrl()))
                    .toList();
            List<Event> events = o.getEvents().stream()
                    .map(e -> new Event(e.getStatus(), e.getStatus().label(), e.getNote(), e.getCreatedAt()))
                    .toList();
            return new Detail(o.getId(), o.getStatus(), o.getStatus().label(), o.getPaymentMethod(), o.isPaid(),
                    o.getRecipientName(), o.getPhone(), o.getAddress(), o.getNote(), o.getSubtotal(), o.getDiscount(),
                    o.getShippingFee(), o.getTotal(), o.getCouponCode(), o.getCreatedAt(), items, events,
                    o.getStatus().next(), o.getStatus() == OrderStatus.PENDING);
        }
    }
}
