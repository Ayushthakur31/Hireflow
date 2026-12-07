package com.hireflow.repository;

import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Page<User> findByRole(Role role, Pageable pageable);

    Page<User> findByAccountStatus(AccountStatus accountStatus, Pageable pageable);

    long countByRole(Role role);

    long countByAccountStatus(AccountStatus accountStatus);

    @Query("select u.createdAt from User u where u.createdAt >= :since order by u.createdAt asc")
    List<Instant> findCreatedAtSince(@Param("since") Instant since);
}
