package com.sto.module.auth.dto;

public record UserInfo(Long userId, String username, String realName, String role, String phone, String email) {
}
