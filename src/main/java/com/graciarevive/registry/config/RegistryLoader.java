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
package com.graciarevive.registry.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.exception.RegistryException;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class RegistryLoader {
   private static final Logger LOGGER = LoggerFactory.getLogger(RegistryLoader.class);
   private static final String ENV_DB_MODE = "GRACIA_DB_MODE";
   private static final String ENV_DB_URL = "GRACIA_DB_URL";
   private static final String ENV_DB_USER = "GRACIA_DB_USER";
   private static final String ENV_DB_PASSWORD = "GRACIA_DB_PASSWORD";

   private RegistryLoader() {
      throw new UnsupportedOperationException("Utility class cannot be instantiated");
   }

   public static RegistryConfig load(Path configPath) {
      Objects.requireNonNull(configPath, "configPath must not be null");

      try {
         Properties props = loadPropertiesIfExists(configPath);
         String mode = resolveTrimmed(ENV_DB_MODE, props, "db.mode", "ipv4").toLowerCase(Locale.ROOT);
         if (!mode.equals("ipv4") && !mode.equals("ipv6")) {
            throw new IllegalArgumentException("Invalid db.mode value: '" + mode + "'. Allowed values: ipv4, ipv6");
         }

         String url = resolveTrimmed(ENV_DB_URL, props, null, null);
         if (url == null || url.isEmpty()) {
            String modeUrlProp = mode.equals("ipv6") ? "db.url.ipv6" : "db.url.ipv4";
            url = requireTrimmed(ENV_DB_URL, props, modeUrlProp);
         }

         String user = requireTrimmed(ENV_DB_USER, props, "db.user");
         String rawPassword = resolveRaw(ENV_DB_PASSWORD, props, "db.password");
         String password = rawPassword != null ? rawPassword : "";
         if (password.isEmpty()) {
            LOGGER.warn("Database password is empty. This is NOT recommended for production.");
         }

         RegistryConfig config = new RegistryConfig(url, user, password);
         LOGGER.info("Registry configuration loaded successfully (mode: {})", mode);
         return config;
      } catch (Exception e) {
         throw new RegistryException("Failed to load registry configuration from " + configPath, e);
      }
   }

   private static Properties loadPropertiesIfExists(Path configPath) throws IOException {
      Properties props = new Properties();
      if (Files.exists(configPath)) {
         try (BufferedReader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            props.load(reader);
         }
      } else {
         LOGGER.debug("Configuration file {} not found; relying on environment variables.", configPath);
      }

      return props;
   }

   private static String resolveTrimmed(String envKey, Properties props, String propKey, String defaultValue) {
      String raw = resolveRaw(envKey, props, propKey);
      return raw != null ? raw.strip() : defaultValue;
   }

   private static String requireTrimmed(String envKey, Properties props, String propKey) {
      String value = resolveTrimmed(envKey, props, propKey, null);
      if (value != null && !value.isEmpty()) {
         return value;
      } else {
         throw new IllegalStateException("Missing required property: " + propKey + " (or env " + envKey + ")");
      }
   }

   private static String resolveRaw(String envKey, Properties props, String propKey) {
      if (envKey != null) {
         String envVal = System.getenv(envKey);
         if (envVal != null) {
            return envVal;
         }
      }

      return propKey != null ? props.getProperty(propKey) : null;
   }
}
