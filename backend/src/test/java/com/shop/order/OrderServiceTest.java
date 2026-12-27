package com.shop.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.shop.cart.CartItem;
import com.shop.cart.CartService;
import com.shop.category.Category;
import com.shop.common.ApiException;
import com.shop.coupon.Coupon;
import com.shop.coupon.CouponService;
import com.shop.coupon.CouponType;
import com.shop.product.Product;
import com.shop.product.ProductRepository;
import com.shop.user.User;
import com.shop.user.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** Unit test: thay database bằng đối tượng giả (mock), chạy rất nhanh, không cần PostgreSQL. */
class OrderServiceTest {
    private final ShopOrderRepository orders = mock(ShopOrderRepository.class);
    private final CartService cart = mock(CartService.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final CouponService coupons = mock(CouponService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final OrderService service = new OrderService(orders, cart, products, coupons, users);

    private final User me = mock(User.class);
    private final Category category = new Category("Áo");
    private final Product shirt = new Product(category, "Áo thun", "", 150_000, 10);

    @BeforeEach
    void setUp() {
        when(me.getId()).thenReturn(1L);
        when(orders.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static OrderService.CheckoutInput checkout(String coupon) {
        return new OrderService.CheckoutInput("An", "0912345678", "Hà Nội", "", PaymentMethod.COD, coupon);
    }

    @Test
    void gioTrongThiKhongDatDuoc() {
        when(cart.items(me)).thenReturn(List.of());

        ApiException e = assertThrows(ApiException.class, () -> service.place(checkout(null), me));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void hetHangThiBaoLoiVaKhongLuuDon() {
        when(cart.items(me)).thenReturn(List.of(new CartItem(me, shirt, 3)));
        when(products.decreaseStock(any(), eq(3))).thenReturn(0);   // câu UPDATE không trừ được kho
        when(products.findStock(any())).thenReturn(2);

        ApiException e = assertThrows(ApiException.class, () -> service.place(checkout(null), me));
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertTrue(e.getMessage().contains("chỉ còn 2"));
        verify(orders, never()).save(any());
    }

    @Test
    void tinhTienDungKhiDuoiMucMienPhiShip() {
        when(cart.items(me)).thenReturn(List.of(new CartItem(me, shirt, 2)));
        when(products.decreaseStock(any(), eq(2))).thenReturn(1);

        OrderResponses.Detail d = service.place(checkout(null), me);

        assertEquals(300_000, d.subtotal());
        assertEquals(OrderService.SHIPPING_FEE, d.shippingFee());   // dưới 500k: tính phí ship
        assertEquals(330_000, d.total());
        verify(cart).clear(me);
    }

    @Test
    void apMaGiamGiaVaMienPhiShip() {
        when(cart.items(me)).thenReturn(List.of(new CartItem(me, shirt, 4)));   // 600k
        when(products.decreaseStock(any(), eq(4))).thenReturn(1);
        Coupon coupon = new Coupon("GIAM10", CouponType.PERCENT, 10, 0, 50_000L, null, null, true);
        when(coupons.requireUsable("GIAM10", 600_000)).thenReturn(coupon);
        when(coupons.use(coupon)).thenReturn(true);

        OrderResponses.Detail d = service.place(checkout("GIAM10"), me);

        assertEquals(50_000, d.discount());   // 10% là 60k, tối đa 50k
        assertEquals(0, d.shippingFee());     // từ 500k: miễn phí
        assertEquals(550_000, d.total());
    }

    @Test
    void huyDonThiTraHangVeKho() {
        ShopOrder order = new ShopOrder(me, "An", "0912345678", "Hà Nội", "", PaymentMethod.COD);
        order.addItem(shirt, 2);
        when(orders.findWithItemsById(5L)).thenReturn(Optional.of(order));

        OrderResponses.Detail d = service.cancelMine(5L, null, me);

        assertEquals(OrderStatus.CANCELLED, d.status());
        verify(products).increaseStock(any(), eq(2));
    }

    @Test
    void khongXemDuocDonCuaNguoiKhac() {
        User other = mock(User.class);
        when(other.getId()).thenReturn(2L);
        ShopOrder order = new ShopOrder(other, "Bình", "0912345678", "Huế", "", PaymentMethod.COD);
        when(orders.findWithItemsById(5L)).thenReturn(Optional.of(order));

        ApiException e = assertThrows(ApiException.class, () -> service.getMine(5L, me));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
