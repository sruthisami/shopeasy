package com.shopeasy.userservice.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record AddressRequest(
        @NotBlank @Pattern(regexp = "^(Home|Office|Other)$", message = "must be Home, Office or Other") String label,
        @NotBlank @Size(max = 255) String line1,
        @Size(max = 120) String landmark,
        @Size(max = 100) String city,
        @Size(max = 100) String state,
        @Pattern(regexp = "^\\d{6}$", message = "must be a 6-digit pincode") String pincode,
        @Size(max = 60) String country,
        @Size(max = 255) String deliveryInstructions,
        @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
        Boolean isDefault) {
}
