package com.shopeasy.userservice.repository;

import com.shopeasy.userservice.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserIdOrderByDefaultAddressDescIdAsc(Long userId);   // default address first
    Optional<Address> findByIdAndUserId(Long id, Long userId);              // ownership check
    long countByUserId(Long userId);
    void deleteByUserId(Long userId);                                       // privacy: remove all on account deletion
}
