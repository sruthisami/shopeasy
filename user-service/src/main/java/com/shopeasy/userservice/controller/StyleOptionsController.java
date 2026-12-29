package com.shopeasy.userservice.controller;

import com.shopeasy.userservice.style.StyleOptions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Public list of size & beauty choices per gender, so the React form never hard-codes them. */
@RestController
public class StyleOptionsController {

    @GetMapping("/api/v1/style-options")
    public Map<String, StyleOptions.GenderOptions> options() {
        return StyleOptions.BY_GENDER;
    }
}
