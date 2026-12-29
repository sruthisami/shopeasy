package com.shopeasy.userservice.repository;

import com.shopeasy.userservice.entity.User;
import com.shopeasy.userservice.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// JpaRepository gives save, findById, findAll, delete... for free
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);   // Spring writes the SQL from the method name
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);

    /** Admin search: matches email, first name, last name or phone; optional status filter. */
    @Query("""
            select u from User u
            where (:status is null or u.status = :status)
              and (:q is null
                   or lower(u.email) like lower(concat('%', :q, '%'))
                   or lower(u.firstName) like lower(concat('%', :q, '%'))
                   or lower(u.lastName) like lower(concat('%', :q, '%'))
                   or u.phone like concat('%', :q, '%'))
            """)
    Page<User> search(@Param("q") String q, @Param("status") UserStatus status, Pageable pageable);
}
