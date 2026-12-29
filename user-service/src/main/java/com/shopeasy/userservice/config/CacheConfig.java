package com.shopeasy.userservice.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching      // switches on @Cacheable / @CacheEvict
public class CacheConfig {
}