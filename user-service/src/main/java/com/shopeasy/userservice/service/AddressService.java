package com.shopeasy.userservice.service;

import com.shopeasy.userservice.dto.AddressRequest;
import com.shopeasy.userservice.dto.AddressResponse;
import com.shopeasy.userservice.entity.Address;
import com.shopeasy.userservice.exception.BadRequestException;
import com.shopeasy.userservice.exception.ResourceNotFoundException;
import com.shopeasy.userservice.repository.AddressRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** A user can keep up to 10 addresses. Exactly one is the default (used first at checkout). */
@Service
@RequiredArgsConstructor
@Slf4j
public class AddressService {

    public static final int MAX_ADDRESSES = 10;

    private final AddressRepository addressRepository;

    @Transactional(readOnly = true)
    public List<AddressResponse> list(Long userId) {
        return addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId)
                .stream().map(this::toResponse).toList();
    }

    /** Rule: max 10; the first address is the default; a new default replaces the old one. */
    @Transactional
    public AddressResponse add(Long userId, AddressRequest req) {
        long count = addressRepository.countByUserId(userId);
        if (count >= MAX_ADDRESSES) {
            throw new BadRequestException("You can save up to " + MAX_ADDRESSES + " addresses");
        }
        boolean makeDefault = Boolean.TRUE.equals(req.isDefault()) || count == 0;
        if (makeDefault) clearDefault(userId);
        Address address = new Address();
        address.setUserId(userId);
        copy(req, address);
        address.setDefaultAddress(makeDefault);
        Address saved = addressRepository.save(address);
        log.info("Address added id={} userId={} geo={},{}", saved.getId(), userId, req.latitude(), req.longitude());
        return toResponse(saved);
    }

    /** Edit an address. Making it the default un-defaults the others. */
    @Transactional
    public AddressResponse update(Long userId, Long addressId, AddressRequest req) {
        Address address = own(userId, addressId);
        copy(req, address);
        if (Boolean.TRUE.equals(req.isDefault()) && !address.isDefaultAddress()) {
            clearDefault(userId);
            address.setDefaultAddress(true);
        }
        log.info("Address updated id={} userId={}", addressId, userId);
        return toResponse(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse setDefault(Long userId, Long addressId) {
        Address address = own(userId, addressId);
        clearDefault(userId);
        address.setDefaultAddress(true);
        return toResponse(addressRepository.save(address));
    }

    /** Rule: only your own addresses (else 404). Deleting the default makes the oldest remaining one the default. */
    @Transactional
    public void delete(Long userId, Long addressId) {
        Address address = own(userId, addressId);
        boolean wasDefault = address.isDefaultAddress();
        addressRepository.delete(address);
        addressRepository.flush();
        if (wasDefault) {
            addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId).stream().findFirst()
                    .ifPresent(a -> a.setDefaultAddress(true));
        }
        log.info("Address deleted id={} userId={}", addressId, userId);
    }

    private Address own(Long userId, Long addressId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));
    }

    private void clearDefault(Long userId) {
        addressRepository.findByUserIdOrderByDefaultAddressDescIdAsc(userId).forEach(a -> a.setDefaultAddress(false));
    }

    private static void copy(AddressRequest req, Address a) {
        a.setLabel(req.label());
        a.setLine1(req.line1().trim());
        a.setLandmark(blankToNull(req.landmark()));
        a.setCity(blankToNull(req.city()));
        a.setState(blankToNull(req.state()));
        a.setPincode(blankToNull(req.pincode()));
        a.setCountry(blankToNull(req.country()));
        a.setDeliveryInstructions(blankToNull(req.deliveryInstructions()));
        a.setLatitude(req.latitude());
        a.setLongitude(req.longitude());
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    AddressResponse toResponse(Address a) {
        return new AddressResponse(a.getId(), a.getLabel(), a.getLine1(), a.getLandmark(), a.getCity(), a.getState(),
                a.getPincode(), a.getCountry(), a.getDeliveryInstructions(), a.getLatitude(), a.getLongitude(),
                a.isDefaultAddress());
    }
}
