package com.shop.user;

import com.shop.common.ApiException;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Lấy user đang đăng nhập.
 * Với JWT, principal.getName() là trường "sub" (subject) trong token, ở đây là id của user.
 */
@Component
public class CurrentUser {
    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User get(Principal principal) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Bạn chưa đăng nhập");
        }
        return users.findById(Long.valueOf(principal.getName()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại"));
    }
}
