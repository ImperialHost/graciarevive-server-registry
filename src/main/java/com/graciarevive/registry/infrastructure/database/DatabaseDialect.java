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

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author ImperialHost
 * @since 1.0
 */
public enum DatabaseDialect {
   MARIADB("jdbc:mariadb:"),
   MYSQL("jdbc:mysql:");

   private static final Set<DatabaseDialect> ALL_DIALECTS = EnumSet.allOf(DatabaseDialect.class);
   private static final String FORMATTED_PREFIXES = ALL_DIALECTS.stream().map(dialect -> "'" + dialect.jdbcPrefix + "'").collect(Collectors.joining(", "));
   private final String jdbcPrefix;

   DatabaseDialect(String jdbcPrefix) {
      this.jdbcPrefix = jdbcPrefix;
   }

   public String jdbcPrefix() {
      return this.jdbcPrefix;
   }

   public static Optional<DatabaseDialect> fromUrl(String url) {
      if (url != null && !url.isBlank()) {
         String normalized = url.strip().toLowerCase(Locale.ROOT);

         for (DatabaseDialect dialect : ALL_DIALECTS) {
            if (normalized.startsWith(dialect.jdbcPrefix)) {
               return Optional.of(dialect);
            }
         }

         return Optional.empty();
      } else {
         return Optional.empty();
      }
   }

   public static boolean isSupportedUrl(String url) {
      return fromUrl(url).isPresent();
   }

   public static String supportedPrefixes() {
      return FORMATTED_PREFIXES;
   }
}
