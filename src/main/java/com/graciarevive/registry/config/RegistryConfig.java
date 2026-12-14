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

import java.util.Objects;

import com.graciarevive.registry.infrastructure.database.DatabaseDialect;

/**
 * @author ImperialHost
 * @since 1.0
 */
public record RegistryConfig(String dbUrl, String dbUser, String dbPassword) {
   public RegistryConfig {
      Objects.requireNonNull(dbUrl, "dbUrl must not be null");
      Objects.requireNonNull(dbUser, "dbUser must not be null");
      Objects.requireNonNull(dbPassword, "dbPassword must not be null");
      dbUrl = dbUrl.strip();
      dbUser = dbUser.strip();
      if (dbUrl.isEmpty()) {
         throw new IllegalArgumentException("dbUrl must not be blank");
      }

      if (!DatabaseDialect.isSupportedUrl(dbUrl)) {
         throw new IllegalArgumentException("Invalid database URL. Expected one of [" + DatabaseDialect.supportedPrefixes() + "], got: " + sanitizeUrl(dbUrl));
      }

      if (dbUser.isEmpty()) {
         throw new IllegalArgumentException("dbUser must not be blank");
      }
   }

   public static String sanitizeUrl(String url) {
      if (url == null) {
         return "null";
      }

      int queryIndex = url.indexOf(63);
      String cleanUrl = queryIndex != -1 ? url.substring(0, queryIndex) : url;
      int atIndex = cleanUrl.lastIndexOf(64);
      int schemeEndIndex = cleanUrl.indexOf("://");
      return atIndex != -1 && schemeEndIndex != -1 && atIndex > schemeEndIndex + 3
         ? cleanUrl.substring(0, schemeEndIndex + 3) + "***@" + cleanUrl.substring(atIndex + 1)
         : cleanUrl;
   }

   @Override
   public String toString() {
      return "RegistryConfig[dbUrl=" + sanitizeUrl(this.dbUrl) + ", dbUser=" + this.dbUser + ", dbPassword=***]";
   }
}
