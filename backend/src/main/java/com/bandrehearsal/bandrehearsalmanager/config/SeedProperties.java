package com.bandrehearsal.bandrehearsalmanager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under "app.seed": demo accounts and a demo group, created on startup when missing. */
@ConfigurationProperties(prefix = "app.seed")
public record SeedProperties(boolean enabled,
                             String adminUsername,
                             String adminPassword,
                             String userUsername,
                             String userPassword) {
}
