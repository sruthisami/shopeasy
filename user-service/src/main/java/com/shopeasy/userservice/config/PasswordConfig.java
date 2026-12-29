package com.shopeasy.userservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration                      // Spring reads this class at startup
public class PasswordConfig {

    @Bean                           // one shared PasswordEncoder object for the whole app
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();   // one-way hash with a random salt
    }
}