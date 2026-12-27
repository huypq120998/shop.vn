package com.shop.order;

import com.shop.common.PageResponse;
import com.shop.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class OrderController {

    public record CheckoutRequest(
            @NotBlank(message = "Chưa nhập tên người nhận") @Size(max = 100, message = "Tên quá dài") String recipientName,
            @NotBlank(message = "Chưa nhập số điện thoại")
            @Pattern(regexp = "0\\d{9}", message = "Số điện thoại gồm 10 số, bắt đầu bằng 0") String phone,
            @NotBlank(message = "Chưa nhập địa chỉ") @Size(max = 500, message = "Địa chỉ quá dài") String address,
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự") String note,
            @NotNull(message = "Chưa chọn cách thanh toán") PaymentMethod paymentMethod,
            String couponCode) {}

    public record CancelRequest(@Size(max = 200, message = "Lý do tối đa 200 ký tự") String reason) {}

    public record StatusRequest(@NotNull(message = "Chưa chọn trạng thái") OrderStatus status,
                                @Size(max = 200, message = "Ghi chú tối đa 200 ký tự") String note) {}

    private final OrderService service;
    private final CurrentUser currentUser;

    public OrderController(OrderService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping("/api/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponses.Detail place(@Valid @RequestBody CheckoutRequest b, Principal principal) {
        return service.place(new OrderService.CheckoutInput(b.recipientName(), b.phone(), b.address(), b.note(),
                b.paymentMethod(), b.couponCode()), currentUser.get(principal));
    }

    @GetMapping("/api/orders")
    public PageResponse<OrderResponses.Summary> mine(@RequestParam(defaultValue = "0") int page, Principal principal) {
        return service.listMine(page, currentUser.get(principal));
    }

    @GetMapping("/api/orders/{id}")
    public OrderResponses.Detail get(@PathVariable Long id, Principal principal) {
        return service.getMine(id, currentUser.get(principal));
    }

    @PostMapping("/api/orders/{id}/cancel")
    public OrderResponses.Detail cancel(@PathVariable Long id, @Valid @RequestBody(required = false) CancelRequest b,
                                        Principal principal) {
        return service.cancelMine(id, b == null ? null : b.reason(), currentUser.get(principal));
    }

    @PostMapping("/api/orders/{id}/pay")
    public OrderResponses.Detail pay(@PathVariable Long id, Principal principal) {
        return service.payMine(id, currentUser.get(principal));
    }

    // ---------- Trang quản trị ----------

    @GetMapping("/api/admin/orders")
    public PageResponse<OrderResponses.Summary> search(@RequestParam(required = false) OrderStatus status,
                                                       @RequestParam(defaultValue = "") String q,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return service.search(status, q, page, size);
    }

    @GetMapping("/api/admin/orders/{id}")
    public OrderResponses.Detail adminGet(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/api/admin/orders/{id}/status")
    public OrderResponses.Detail changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest b) {
        return service.changeStatus(id, b.status(), b.note());
    }
}
