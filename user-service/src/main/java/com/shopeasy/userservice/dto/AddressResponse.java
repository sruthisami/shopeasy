package com.shopeasy.userservice.dto;

import java.math.BigDecimal;

public record AddressResponse(Long id, String label, String line1, String landmark, String city, String state,
                              String pincode, String country, String deliveryInstructions,
                              BigDecimal latitude, BigDecimal longitude, boolean isDefault) {
}
