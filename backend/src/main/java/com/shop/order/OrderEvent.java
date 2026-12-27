package com.shop.order;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "order_events")
public class OrderEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private ShopOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, length = 500)
    private String note;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected OrderEvent() {}

    OrderEvent(ShopOrder order, OrderStatus status, String note) {
        this.order = order;
        this.status = status;
        this.note = note == null ? "" : note;
    }

    public OrderStatus getStatus() { return status; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
