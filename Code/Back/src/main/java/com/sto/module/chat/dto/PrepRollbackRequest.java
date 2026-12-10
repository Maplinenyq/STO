package com.sto.module.chat.dto;

public record PrepRollbackRequest(Integer count) {

    public int safeCount() {
        if (count == null) {
            return 2;
        }
        return Math.max(1, Math.min(count, 10));
    }
}
