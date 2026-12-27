package com.shop.seed;

import com.shop.category.Category;
import com.shop.category.CategoryRepository;
import com.shop.coupon.Coupon;
import com.shop.coupon.CouponRepository;
import com.shop.coupon.CouponType;
import com.shop.order.OrderStatus;
import com.shop.order.PaymentMethod;
import com.shop.order.ShopOrder;
import com.shop.order.ShopOrderRepository;
import com.shop.product.Product;
import com.shop.product.ProductImageStorage;
import com.shop.product.ProductRepository;
import com.shop.review.Review;
import com.shop.review.ReviewRepository;
import com.shop.user.Role;
import com.shop.user.User;
import com.shop.user.UserRepository;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chạy một lần mỗi khi backend khởi động (ApplicationRunner).
 * 1. Chưa có tài khoản quản trị thì tạo (email, mật khẩu lấy từ application.yml).
 * 2. Database còn trống và app.sample-data = true thì tạo dữ liệu mẫu:
 *    danh mục, sản phẩm kèm ảnh, mã giảm giá, 3 khách hàng, khoảng 40 đơn trong 30 ngày qua.
 */
@Component
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    /** Một sản phẩm mẫu: danh mục, tên, giá, số lượng trong kho, tên file ảnh, mô tả. */
    private record SampleProduct(String category, String name, long price, int stock, String image, String description) {}

    private static final List<SampleProduct> PRODUCTS = List.of(
            new SampleProduct("Áo", "Áo thun basic cotton trắng", 149_000, 120, "ao-thun-trang",
                    "Cotton 100%, dày vừa, thấm hút tốt. Form regular, mặc đi học, đi làm đều hợp."),
            new SampleProduct("Áo", "Áo thun oversize đen", 199_000, 80, "ao-thun-den",
                    "Form rộng thoải mái, vai xuôi. Vải cotton co giãn 4 chiều, giặt không bai."),
            new SampleProduct("Áo", "Áo polo xanh navy", 259_000, 45, "ao-polo-navy",
                    "Vải cá sấu thoáng mát, cổ bẻ đứng form. Lịch sự mà vẫn trẻ trung."),
            new SampleProduct("Áo", "Áo hoodie nỉ xám", 389_000, 30, "hoodie-xam",
                    "Nỉ bông dày, lót mềm, giữ ấm tốt. Có túi trước và mũ rộng."),
            new SampleProduct("Áo", "Áo hoodie khóa kéo màu be", 429_000, 3, "hoodie-be",
                    "Khóa kéo YKK chắc chắn, mặc khoác ngoài tiện lợi. Màu be dễ phối đồ."),
            new SampleProduct("Quần", "Quần jean xanh slim fit", 459_000, 60, "jean-xanh",
                    "Jean co giãn nhẹ, ôm vừa phải, không bó. Màu xanh wash cổ điển."),
            new SampleProduct("Quần", "Quần jean đen ống rộng", 489_000, 25, "jean-den",
                    "Ống rộng đứng phom, cạp cao. Phối được với sneaker lẫn giày tây."),
            new SampleProduct("Quần", "Quần short kaki be", 229_000, 70, "short-kaki",
                    "Kaki mềm, dài trên gối. Mùa hè đi chơi, đi biển đều hợp."),
            new SampleProduct("Quần", "Quần jogger thể thao", 279_000, 2, "jogger-xam",
                    "Thun da cá co giãn, bo gấu, có túi khóa kéo. Tập gym hay mặc nhà đều thoải mái."),
            new SampleProduct("Giày dép", "Giày sneaker trắng", 690_000, 40, "sneaker-trang",
                    "Đế cao su êm, chống trơn. Màu trắng tối giản, đi với gì cũng đẹp."),
            new SampleProduct("Giày dép", "Giày sneaker đen", 720_000, 35, "sneaker-den",
                    "Thân vải dệt thoáng khí, đệm gót êm. Bền màu, dễ vệ sinh."),
            new SampleProduct("Giày dép", "Giày chạy bộ màu cam", 850_000, 1, "giay-chay-cam",
                    "Đế đàn hồi, nhẹ chỉ 250g. Hợp chạy bộ đường dài và tập luyện hằng ngày."),
            new SampleProduct("Giày dép", "Dép quai ngang", 129_000, 150, "dep-quai-ngang",
                    "Đế EVA nhẹ, êm, chống nước. Đi trong nhà hay ra ngoài đều được."),
            new SampleProduct("Túi & Phụ kiện", "Balo laptop chống nước", 549_000, 28, "balo-laptop",
                    "Ngăn chống sốc cho laptop 15.6 inch, vải chống thấm, quai đeo êm vai."),
            new SampleProduct("Túi & Phụ kiện", "Túi tote vải canvas", 159_000, 90, "tui-tote",
                    "Canvas dày, đựng vừa A4 và laptop 13 inch. Có túi nhỏ bên trong."),
            new SampleProduct("Túi & Phụ kiện", "Mũ lưỡi trai đen", 129_000, 0, "mu-den",
                    "Vải kaki, khóa điều chỉnh phía sau. Che nắng tốt, form cứng cáp."),
            new SampleProduct("Túi & Phụ kiện", "Mũ lưỡi trai màu be", 129_000, 55, "mu-be",
                    "Vải kaki, khóa điều chỉnh phía sau. Màu be nhẹ nhàng dễ phối."),
            new SampleProduct("Túi & Phụ kiện", "Tất cổ cao (3 đôi)", 89_000, 200, "tat-co-cao",
                    "Combo 3 đôi trắng, đen, xám. Cotton dày, khử mùi, không tuột gót."));

    private static final List<String[]> CUSTOMERS = List.of(
            new String[] {"minhanh@shopvn.vn", "Nguyễn Minh Anh", "0912345678", "12 Lý Thường Kiệt, Hoàn Kiếm, Hà Nội"},
            new String[] {"quocbao@shopvn.vn", "Trần Quốc Bảo", "0987654321", "45 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh"},
            new String[] {"thuha@shopvn.vn", "Lê Thu Hà", "0905123456", "88 Bạch Đằng, Hải Châu, Đà Nẵng"});

    private static final String[] COMMENTS = {
            "Hàng đẹp, giống hình, giao nhanh.", "Chất lượng tốt so với giá tiền.", "Mặc rất thoải mái, sẽ ủng hộ tiếp.",
            "Đóng gói cẩn thận, shop tư vấn nhiệt tình.", "Ổn, nhưng size hơi rộng một chút.", "Tạm được, màu hơi khác ảnh."};

    private final UserRepository users;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final ProductImageStorage images;
    private final CouponRepository coupons;
    private final ShopOrderRepository orders;
    private final ReviewRepository reviews;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean sampleData;

    public DataSeeder(UserRepository users, CategoryRepository categories, ProductRepository products,
                      ProductImageStorage images, CouponRepository coupons, ShopOrderRepository orders,
                      ReviewRepository reviews, PasswordEncoder passwordEncoder, JdbcTemplate jdbc,
                      @Value("${app.admin.email}") String adminEmail,
                      @Value("${app.admin.password}") String adminPassword,
                      @Value("${app.sample-data}") boolean sampleData) {
        this.users = users;
        this.categories = categories;
        this.products = products;
        this.images = images;
        this.coupons = coupons;
        this.orders = orders;
        this.reviews = reviews;
        this.passwordEncoder = passwordEncoder;
        this.jdbc = jdbc;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.sampleData = sampleData;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (!users.existsByRole(Role.ADMIN)) {
            users.save(new User(adminEmail.toLowerCase(), "Quản trị viên", passwordEncoder.encode(adminPassword), Role.ADMIN));
            log.info("Đã tạo tài khoản quản trị: {}", adminEmail);
        }
        if (sampleData && categories.count() == 0) {
            seedSamples();
            log.info("Đã tạo dữ liệu mẫu");
        }
    }

    private void seedSamples() throws IOException {
        Map<String, Category> byName = new LinkedHashMap<>();
        List<Product> saved = new ArrayList<>();
        for (SampleProduct s : PRODUCTS) {
            Category category = byName.computeIfAbsent(s.category(), name -> categories.save(new Category(name)));
            Product p = products.save(new Product(category, s.name(), s.description(), s.price(), s.stock()));
            try (InputStream in = new ClassPathResource("sample-images/" + s.image() + ".png").getInputStream()) {
                images.save(p.getId(), "image/png", in.readAllBytes());
            }
            p.imageChanged();
            saved.add(p);
        }
        // Ghi ngay xuống database. Nếu để đến cuối, Hibernate sẽ ghi đè lên các con số tính bằng SQL bên dưới.
        products.flush();

        Instant now = Instant.now();
        coupons.save(new Coupon("GIAM10", CouponType.PERCENT, 10, 300_000, 50_000L, null, null, true));
        coupons.save(new Coupon("FREESHIP", CouponType.FIXED, 30_000, 200_000, null, null, null, true));
        coupons.save(new Coupon("CHAOBAN50K", CouponType.FIXED, 50_000, 500_000, null,
                now.plus(Duration.ofDays(30)), 100, true));
        coupons.save(new Coupon("HETHAN", CouponType.PERCENT, 20, 0, null, now.minus(Duration.ofDays(1)), null, true));

        String password = passwordEncoder.encode("khach12345");
        List<User> customers = new ArrayList<>();
        for (String[] c : CUSTOMERS) {
            User u = new User(c[0], c[1], password, Role.CUSTOMER);
            u.rememberShipping(c[2], c[3]);
            customers.add(users.save(u));
        }
        seedOrders(saved, customers, now);
    }

    /** Khoảng 40 đơn rải đều 30 ngày qua, để trang quản trị có biểu đồ để xem ngay. */
    private void seedOrders(List<Product> products, List<User> customers, Instant now) {
        Random random = new Random(42); // số cố định: lần nào chạy cũng ra cùng một bộ dữ liệu
        OrderStatus[] statuses = {OrderStatus.DELIVERED, OrderStatus.DELIVERED, OrderStatus.DELIVERED,
                OrderStatus.SHIPPING, OrderStatus.CONFIRMED, OrderStatus.PENDING, OrderStatus.CANCELLED};
        Set<String> reviewed = new HashSet<>();

        for (int n = 0; n < 40; n++) {
            User customer = customers.get(n % customers.size());
            PaymentMethod method = random.nextBoolean() ? PaymentMethod.COD : PaymentMethod.BANK_TRANSFER;
            ShopOrder order = new ShopOrder(customer, customer.getName(), customer.getPhone(), customer.getAddress(),
                    "", method);
            long subtotal = 0;
            int lines = 1 + random.nextInt(3);
            Set<Long> picked = new HashSet<>();
            for (int k = 0; k < lines; k++) {
                Product p = products.get(random.nextInt(products.size()));
                if (!picked.add(p.getId())) {
                    continue;
                }
                int quantity = 1 + random.nextInt(2);
                order.addItem(p, quantity);
                subtotal += p.getPrice() * quantity;
            }
            order.setAmounts(subtotal, 0, subtotal >= 500_000 ? 0 : 30_000, null);

            // Đơn cũ đi xa hơn trong quy trình
            OrderStatus target = n < 4 ? OrderStatus.PENDING : statuses[random.nextInt(statuses.length)];
            if (method == PaymentMethod.BANK_TRANSFER && target != OrderStatus.PENDING && target != OrderStatus.CANCELLED) {
                order.markPaid("Đã thanh toán chuyển khoản (giả lập)");
            }
            for (OrderStatus step : List.of(OrderStatus.CONFIRMED, OrderStatus.SHIPPING, OrderStatus.DELIVERED)) {
                if (target == OrderStatus.CANCELLED || target == OrderStatus.PENDING) {
                    break;
                }
                order.moveTo(step, "");
                if (step == target) {
                    break;
                }
            }
            if (target == OrderStatus.CANCELLED) {
                order.moveTo(OrderStatus.CANCELLED, "Khách hủy đơn");
            }
            orders.save(order);

            // Lùi ngày tạo về quá khứ. Entity luôn đặt createdAt = bây giờ, nên phải sửa bằng SQL.
            Instant createdAt = now.minus(Duration.ofHours(n < 4 ? n * 3L : 12L + random.nextInt(30 * 24)));
            jdbc.update("UPDATE orders SET created_at = ?, updated_at = ? WHERE id = ?",
                    Timestamp.from(createdAt), Timestamp.from(createdAt), order.getId());
            jdbc.update("UPDATE order_events SET created_at = CAST(? AS TIMESTAMPTZ) + (id - (SELECT MIN(id) FROM order_events WHERE order_id = ?)) * INTERVAL '1 day' WHERE order_id = ?",
                    Timestamp.from(createdAt), order.getId(), order.getId());

            if (target == OrderStatus.DELIVERED) {
                order.getItems().forEach(item -> {
                    String key = customer.getId() + "-" + item.getProduct().getId();
                    if (random.nextInt(3) > 0 && reviewed.add(key)) {
                        int rating = 3 + random.nextInt(3);
                        reviews.save(new Review(item.getProduct(), customer, rating,
                                COMMENTS[random.nextInt(COMMENTS.length)]));
                    }
                });
            }
        }
        orders.flush(); // ghi hết mọi thứ còn chờ, trước khi chạy câu UPDATE thẳng bằng SQL

        // Tính lại số đã bán và điểm đánh giá của mọi sản phẩm từ dữ liệu vừa tạo
        jdbc.update("""
                UPDATE products p SET
                  sold_count = COALESCE((SELECT SUM(i.quantity) FROM order_items i JOIN orders o ON o.id = i.order_id
                                         WHERE i.product_id = p.id AND o.status <> 'CANCELLED'), 0),
                  rating_count = (SELECT COUNT(*) FROM reviews r WHERE r.product_id = p.id),
                  rating_avg = COALESCE((SELECT ROUND(AVG(r.rating)::numeric, 1) FROM reviews r WHERE r.product_id = p.id), 0)
                """);
    }
}
