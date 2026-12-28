package com.bank.auth.dto;

import com.bank.auth.entity.User;

/** What callers may see of a user. The password hash is left out on purpose. */
public record UserResponse(Long id, String username, String email, String role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
