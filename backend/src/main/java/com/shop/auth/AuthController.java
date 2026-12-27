package com.shop.auth;

import com.shop.common.ApiException;
import com.shop.common.Text;
import com.shop.config.JwtService;
import com.shop.user.CurrentUser;
import com.shop.user.Role;
import com.shop.user.User;
import com.shop.user.UserRepository;
import com.shop.user.UserResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record RegisterRequest(
            @NotBlank(message = "Chưa nhập email") @Email(message = "Email không hợp lệ")
            @Size(max = 255, message = "Email quá dài") String email,
            @NotBlank(message = "Chưa nhập tên") @Size(max = 100, message = "Tên quá dài") String name,
            @NotBlank(message = "Chưa nhập mật khẩu")
            @Size(min = 8, message = "Mật khẩu cần ít nhất 8 ký tự") String password) {}

    public record LoginRequest(
            @NotBlank(message = "Chưa nhập email") String email,
            @NotBlank(message = "Chưa nhập mật khẩu") String password) {}

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;
    private final CurrentUser currentUser;

    public AuthController(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwt,
                          CurrentUser currentUser) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwt = jwt;
        this.currentUser = currentUser;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest body) {
        String email = normalize(body.email());
        if (body.password().getBytes(StandardCharsets.UTF_8).length > 72) { // giới hạn của BCrypt
            throw ApiException.badRequest("Mật khẩu quá dài");
        }
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("Email này đã được đăng ký");
        }
        User user = users.save(new User(email, Text.clean(body.name()),
                passwordEncoder.encode(body.password()), Role.CUSTOMER));
        return withToken(HttpStatus.CREATED, user);
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest body) {
        User user = users.findByEmail(normalize(body.email()))
                .filter(u -> passwordEncoder.matches(body.password(), u.getPasswordHash()))
                // Không nói rõ sai email hay sai mật khẩu, để kẻ xấu không dò được email nào có tài khoản
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"));
        return withToken(HttpStatus.OK, user);
    }

    /**
     * Với JWT, server không nhớ ai đang đăng nhập, nên "đăng xuất" chỉ là xóa cookie ở trình duyệt.
     * Token cũ (nếu bị lộ) vẫn dùng được đến lúc hết hạn: đó là lý do token chỉ sống 1 ngày.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, jwt.clearCookie().toString()).build();
    }

    @GetMapping("/me")
    public UserResponse me(Principal principal) {
        return UserResponse.from(currentUser.get(principal));
    }

    private ResponseEntity<UserResponse> withToken(HttpStatus status, User user) {
        String token = jwt.createToken(user);
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, jwt.cookie(token).toString())
                .body(UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
