package com.shop.cart;

import com.shop.common.ApiException;
import com.shop.product.Product;
import com.shop.product.ProductService;
import com.shop.user.User;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CartService {
    private final CartItemRepository cart;
    private final ProductService products;

    public CartService(CartItemRepository cart, ProductService products) {
        this.cart = cart;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public CartResponse get(User me) {
        return CartResponse.from(cart.findByUserWithProduct(me.getId()));
    }

    @Transactional(readOnly = true)
    public List<CartItem> items(User me) {
        return cart.findByUserWithProduct(me.getId());
    }

    /** Thêm vào giỏ. Có sẵn trong giỏ thì cộng dồn số lượng. */
    public CartResponse add(Long productId, int quantity, User me) {
        Product p = products.require(productId);
        if (!p.isActive()) {
            throw ApiException.badRequest("Sản phẩm không còn bán");
        }
        CartItem item = cart.findByUser_IdAndProduct_Id(me.getId(), productId).orElse(null);
        int total = (item == null ? 0 : item.getQuantity()) + quantity;
        checkStock(p, total);
        if (item == null) {
            cart.save(new CartItem(me, p, total));
        } else {
            item.setQuantity(total);
        }
        cart.flush();
        return get(me);
    }

    public CartResponse update(Long productId, int quantity, User me) {
        CartItem item = cart.findByUser_IdAndProduct_Id(me.getId(), productId)
                .orElseThrow(() -> ApiException.notFound("Sản phẩm không có trong giỏ"));
        checkStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
        cart.flush();
        return get(me);
    }

    public CartResponse remove(Long productId, User me) {
        cart.findByUser_IdAndProduct_Id(me.getId(), productId).ifPresent(cart::delete);
        cart.flush();
        return get(me);
    }

    public void clear(User me) {
        cart.deleteByUser(me.getId());
    }

    /** Kiểm tra sớm cho người dùng biết. Lúc đặt hàng vẫn kiểm tra lại lần nữa, vì kho có thể đổi. */
    private static void checkStock(Product p, int quantity) {
        if (quantity > p.getStock()) {
            throw ApiException.badRequest(p.getStock() == 0
                    ? "\"" + p.getName() + "\" đã hết hàng"
                    : "\"" + p.getName() + "\" chỉ còn " + p.getStock() + " sản phẩm");
        }
    }
}
