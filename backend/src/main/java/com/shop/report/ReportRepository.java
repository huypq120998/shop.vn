package com.shop.report;

import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Các câu SQL báo cáo cho trang quản trị, viết bằng JdbcTemplate.
 * Báo cáo thường là SQL dài, dùng tính năng riêng của PostgreSQL, và trả về những con số
 * không ứng với entity nào. Viết SQL tay và tự đổ kết quả vào record là cách rõ ràng nhất.
 */
@Repository
public class ReportRepository {

    public record Summary(long revenueToday, long revenueMonth, long ordersToday, long pendingOrders,
                          long customers, long lowStockProducts) {}

    public record DailyRevenue(LocalDate day, long revenue, long orders) {}

    public record StatusCount(String status, long count) {}

    public record TopProduct(Long productId, String name, long sold, long revenue) {}

    public record LowStock(Long id, String name, int stock) {}

    public static final int LOW_STOCK = 5;

    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Một câu SQL, 6 con số. Mỗi con số là một câu SELECT con. Đơn đã hủy không tính doanh thu. */
    public Summary summary() {
        return jdbc.queryForObject("""
                SELECT
                  (SELECT COALESCE(SUM(total), 0) FROM orders
                    WHERE status <> 'CANCELLED' AND created_at >= date_trunc('day', now()))   AS revenue_today,
                  (SELECT COALESCE(SUM(total), 0) FROM orders
                    WHERE status <> 'CANCELLED' AND created_at >= date_trunc('month', now())) AS revenue_month,
                  (SELECT COUNT(*) FROM orders WHERE created_at >= date_trunc('day', now()))  AS orders_today,
                  (SELECT COUNT(*) FROM orders WHERE status = 'PENDING')                      AS pending_orders,
                  (SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER')                        AS customers,
                  (SELECT COUNT(*) FROM products WHERE active AND stock <= ?)                 AS low_stock
                """, (rs, i) -> new Summary(rs.getLong("revenue_today"), rs.getLong("revenue_month"),
                rs.getLong("orders_today"), rs.getLong("pending_orders"), rs.getLong("customers"),
                rs.getLong("low_stock")), LOW_STOCK);
    }

    /**
     * Doanh thu từng ngày trong N ngày gần nhất.
     * generate_series sinh đủ N ngày, LEFT JOIN để ngày không có đơn vẫn có dòng, với doanh thu 0.
     */
    public List<DailyRevenue> dailyRevenue(int days) {
        return jdbc.query("""
                SELECT d.day, COALESCE(SUM(o.total), 0) AS revenue, COUNT(o.id) AS orders
                FROM (SELECT CURRENT_DATE - i AS day FROM generate_series(0, ? - 1) AS i) d
                LEFT JOIN orders o ON CAST(o.created_at AS DATE) = d.day AND o.status <> 'CANCELLED'
                GROUP BY d.day
                ORDER BY d.day
                """, (rs, i) -> new DailyRevenue(rs.getObject("day", LocalDate.class), rs.getLong("revenue"),
                rs.getLong("orders")), days);
    }

    public List<StatusCount> ordersByStatus() {
        return jdbc.query("SELECT status, COUNT(*) AS n FROM orders GROUP BY status",
                (rs, i) -> new StatusCount(rs.getString("status"), rs.getLong("n")));
    }

    /** 5 sản phẩm bán chạy nhất 30 ngày qua, tính theo số lượng. */
    public List<TopProduct> topProducts() {
        return jdbc.query("""
                SELECT i.product_id, i.product_name, SUM(i.quantity) AS sold, SUM(i.line_total) AS revenue
                FROM order_items i
                JOIN orders o ON o.id = i.order_id
                WHERE o.status <> 'CANCELLED' AND o.created_at >= now() - INTERVAL '30 days'
                GROUP BY i.product_id, i.product_name
                ORDER BY sold DESC
                LIMIT 5
                """, (rs, i) -> new TopProduct(rs.getObject("product_id", Long.class), rs.getString("product_name"),
                rs.getLong("sold"), rs.getLong("revenue")));
    }

    public List<LowStock> lowStock() {
        return jdbc.query("""
                SELECT id, name, stock FROM products
                WHERE active AND stock <= ?
                ORDER BY stock, name
                LIMIT 10
                """, (rs, i) -> new LowStock(rs.getLong("id"), rs.getString("name"), rs.getInt("stock")), LOW_STOCK);
    }
}
