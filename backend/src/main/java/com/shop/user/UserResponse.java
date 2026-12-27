package com.shop.user;

/** Thông tin user an toàn để gửi ra ngoài: không có passwordHash. */
public record UserResponse(Long id, String email, String name, String phone, String address, Role role) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getName(), u.getPhone(), u.getAddress(), u.getRole());
    }
}
