package com.shopeasy.userservice.dto;

import java.util.List;

public record PreferencesResponse(String language, String currency, List<String> favouriteCategories,
                                  boolean orderUpdates, boolean marketingEmails,
                                  boolean smsNotifications, boolean whatsappNotifications) {
}
