package com.campusone.repository;

public interface RefreshTokenRepositoryCustom {
    void revokeAllByUserId(Long userId);
}
