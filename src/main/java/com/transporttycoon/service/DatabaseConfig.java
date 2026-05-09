package com.transporttycoon.service;

import java.util.Map;

/**
 * Database connection settings for the save-game repository.
 */
public record DatabaseConfig(String url, String user, String password) {
    public static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/transport_tycoon";
    public static final String DEFAULT_USER = "root";

    public DatabaseConfig {
        if (url == null || url.isBlank()) {
            url = DEFAULT_URL;
        }
        if (user == null || user.isBlank()) {
            user = DEFAULT_USER;
        }
        if (password == null) {
            password = "";
        }
    }

    public static DatabaseConfig fromEnvironment() {
        return from(System.getenv());
    }

    static DatabaseConfig from(Map<String, String> environment) {
        return new DatabaseConfig(
                environment.getOrDefault("MTT_DB_URL", DEFAULT_URL),
                environment.getOrDefault("MTT_DB_USER", DEFAULT_USER),
                environment.getOrDefault("MTT_DB_PASSWORD", ""));
    }
}
