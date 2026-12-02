package com.sto.module.auth.dto;

public record LoginResponse(String token, Long userId, String username, String role, String realName) {
}
