package com.campusone.repository;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepositoryCustom {
    Page<User> search(Role role, String search, Long departmentId, AccountStatus status, Pageable pageable);
}
