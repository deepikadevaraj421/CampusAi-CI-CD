package com.campusone.repository;

import com.campusone.entity.AccountStatus;
import com.campusone.entity.Role;
import com.campusone.entity.User;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends MongoRepository<User, Long>, UserRepositoryCustom {
    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    default Optional<User> findByEmailWithDepartment(String email) {
        return findByEmailIgnoreCase(email);
    }

    default Optional<User> findByIdWithDepartment(Long id) {
        return findById(id);
    }

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRole(Role role);

    long countByRoleAndAccountStatus(Role role, AccountStatus status);

    long countByAccountStatus(AccountStatus status);

    long countByDepartmentId(Long departmentId);

    long countByDepartmentIdIsNull();

    long countByCreatedAtGreaterThanEqual(Instant since);

    default long countCreatedSince(Instant since) {
        return countByCreatedAtGreaterThanEqual(since);
    }

    List<User> findTop10ByOrderByCreatedAtDesc();

    Page<User> findByDepartmentId(Long departmentId, Pageable pageable);

    List<User> findByRoleAndDepartmentIdOrderByName(Role role, Long departmentId);
}
