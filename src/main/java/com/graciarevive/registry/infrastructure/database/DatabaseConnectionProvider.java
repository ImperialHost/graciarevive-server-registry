/*
 * Copyright © 2026 GraciaRevive
 *
 * This file is part of GraciaRevive.
 *
 * GraciaRevive is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * GraciaRevive is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://gnu.org>.
 */
package com.graciarevive.registry.infrastructure.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.config.RegistryConfig;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class DatabaseConnectionProvider {
   private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseConnectionProvider.class);
   private final RegistryConfig config;

   public DatabaseConnectionProvider(RegistryConfig config) {
      this.config = Objects.requireNonNull(config, "config must not be null");
   }

   public Connection getConnection() throws SQLException {
      LOGGER.debug("Opening JDBC connection to URL: {}", RegistryConfig.sanitizeUrl(this.config.dbUrl()));
      return DriverManager.getConnection(this.config.dbUrl(), this.config.dbUser(), this.config.dbPassword());
   }

   public boolean testConnection(int timeoutSeconds) {
      if (timeoutSeconds < 0) {
         throw new IllegalArgumentException("timeoutSeconds must be >= 0");
      }

      String safeUrl = RegistryConfig.sanitizeUrl(this.config.dbUrl());
      LOGGER.info("Testing database connection to {}...", safeUrl);
      int previousLoginTimeout = DriverManager.getLoginTimeout();
      DriverManager.setLoginTimeout(timeoutSeconds);

      try (Connection connection = this.getConnection()) {
         if (connection.isValid(timeoutSeconds)) {
            LOGGER.info("Database connection successfully established.");
            return true;
         } else {
            LOGGER.warn("Database connection validation failed or timed out.");
            return false;
         }
      } catch (SQLException e) {
         LOGGER.error("Database connectivity test failed: {}", e.getMessage());
         LOGGER.debug("Database connectivity test stack trace:", e);
         return false;
      } finally {
         DriverManager.setLoginTimeout(previousLoginTimeout);
      }
   }
}
