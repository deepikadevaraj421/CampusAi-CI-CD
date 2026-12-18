package com.campusone.service;

import com.campusone.entity.Role;
import com.campusone.entity.User;
import com.campusone.exception.ApiException;
import com.campusone.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {
    private final UserRepository userRepository;

    public User current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw ApiException.unauthorized("Not authenticated");
        }
        return userRepository.findByEmailWithDepartment(auth.getName())
                .orElseThrow(() -> ApiException.unauthorized("User not found"));
    }

    public User requireRole(Role role) {
        User u = current();
        if (u.getRole() != role) {
            throw ApiException.unauthorized("Insufficient privileges");
        }
        return u;
    }
}
