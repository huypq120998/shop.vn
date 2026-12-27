package com.shop.product;

import com.shop.category.Category;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 5000)
    private String description = "";

    /** Giá tính bằng đồng. Tiền Việt không có số lẻ nên dùng long. Tiền có số lẻ (USD) thì dùng BigDecimal. */
    @Column(nullable = false)
    private long price;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false)
    private int soldCount;

    @Column(nullable = false)
    private double ratingAvg;

    @Column(nullable = false)
    private int ratingCount;

    @Column(nullable = false)
    private boolean active = true;

    private Instant imageUpdatedAt;

    /**
     * Khóa lạc quan (optimistic locking). Mỗi lần sửa, Hibernate tăng version lên 1 và chỉ UPDATE
     * khi version trong database còn đúng như lúc đọc. Hai người cùng sửa thì người lưu sau bị báo lỗi,
     * thay vì lặng lẽ ghi đè lên thay đổi của người trước.
     */
    @Version
    private long version;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected Product() {}

    public Product(Category category, String name, String description, long price, int stock) {
        this.category = category;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
    }

    public void update(Category category, String name, String description, long price, int stock, boolean active) {
        this.category = category;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.active = active;
    }

    public void imageChanged() {
        this.imageUpdatedAt = Instant.now();
    }

    public void updateRating(double avg, int count) {
        this.ratingAvg = Math.round(avg * 10) / 10.0; // làm tròn 1 chữ số: 4.33 thành 4.3
        this.ratingCount = count;
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    /** Đường dẫn ảnh. Có ?v=... để ảnh mới không bị trình duyệt dùng lại bản cũ đã lưu (cache). */
    public String imageUrl() {
        return imageUpdatedAt == null ? null : "/api/products/" + id + "/image?v=" + imageUpdatedAt.toEpochMilli();
    }

    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public long getPrice() { return price; }
    public int getStock() { return stock; }
    public int getSoldCount() { return soldCount; }
    public double getRatingAvg() { return ratingAvg; }
    public int getRatingCount() { return ratingCount; }
    public boolean isActive() { return active; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
}
