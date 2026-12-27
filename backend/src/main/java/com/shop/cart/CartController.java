package com.shop.cart;

import com.shop.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    public record AddRequest(@NotNull(message = "Thiếu sản phẩm") Long productId,
                             @Min(value = 1, message = "Số lượng ít nhất là 1")
                             @Max(value = 99, message = "Tối đa 99 sản phẩm mỗi loại") int quantity) {}

    public record QuantityRequest(@Min(value = 1, message = "Số lượng ít nhất là 1")
                                  @Max(value = 99, message = "Tối đa 99 sản phẩm mỗi loại") int quantity) {}

    private final CartService service;
    private final CurrentUser currentUser;

    public CartController(CartService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public CartResponse get(Principal principal) {
        return service.get(currentUser.get(principal));
    }

    @PostMapping("/items")
    public CartResponse add(@Valid @RequestBody AddRequest body, Principal principal) {
        return service.add(body.productId(), body.quantity(), currentUser.get(principal));
    }

    @PutMapping("/items/{productId}")
    public CartResponse update(@PathVariable Long productId, @Valid @RequestBody QuantityRequest body,
                               Principal principal) {
        return service.update(productId, body.quantity(), currentUser.get(principal));
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse remove(@PathVariable Long productId, Principal principal) {
        return service.remove(productId, currentUser.get(principal));
    }
}
