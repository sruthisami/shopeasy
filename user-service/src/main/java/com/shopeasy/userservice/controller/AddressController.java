package com.shopeasy.userservice.controller;

import com.shopeasy.userservice.dto.AddressRequest;
import com.shopeasy.userservice.dto.AddressResponse;
import com.shopeasy.userservice.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Multiple addresses with geo location (latitude/longitude picked on the map in the React app)
@RestController
@RequestMapping("/api/v1/users/me/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    private static Long me(Jwt jwt) { return Long.valueOf(jwt.getSubject()); }

    @GetMapping
    public List<AddressResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return addressService.list(me(jwt));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.add(me(jwt), request));
    }

    @PutMapping("/{id}")
    public AddressResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody AddressRequest request) {
        return addressService.update(me(jwt), id, request);
    }

    @PatchMapping("/{id}/default")
    public AddressResponse makeDefault(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return addressService.setDefault(me(jwt), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        addressService.delete(me(jwt), id);
        return ResponseEntity.noContent().build();
    }
}
