package com.shop.wishlist;

import com.shop.product.Product;
import com.shop.user.User;
import jakarta.persistence.*;
import java.time.Instant;

/** Một dòng "người này thích sản phẩm này". Ứng với bảng wishlist_items. */
@Entity
@Table(name = "wishlist_items")
public class WishlistItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private Instant addedAt = Instant.now();

    protected WishlistItem() {}

    public WishlistItem(User user, Product product) {
        this.user = user;
        this.product = product;
    }

    public Product getProduct() { return product; }
}