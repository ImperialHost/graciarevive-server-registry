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
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class SqlDialectDetector {
   private static final Logger LOGGER = LoggerFactory.getLogger(SqlDialectDetector.class);
   private static final String MARIADB_IDENTIFIER = "mariadb";
   private static final String MYSQL_IDENTIFIER = "mysql";

   private SqlDialectDetector() {
      throw new UnsupportedOperationException("Utility class cannot be instantiated");
   }

   public static DatabaseDialect detectDialect(Connection connection) throws SQLException {
      Objects.requireNonNull(connection, "connection must not be null");
      DatabaseMetaData metaData = connection.getMetaData();
      if (metaData == null) {
         throw new SQLException("DatabaseMetaData returned null for the provided connection");
      }

      String rawProductName = metaData.getDatabaseProductName();
      String rawProductVersion = metaData.getDatabaseProductVersion();
      String productName = rawProductName != null ? rawProductName.toLowerCase(Locale.ROOT) : "";
      String productVersion = rawProductVersion != null ? rawProductVersion.toLowerCase(Locale.ROOT) : "";
      LOGGER.debug("Inspecting database metadata - Product: '{}', Version: '{}'", productName, productVersion);

      if (productName.contains(MARIADB_IDENTIFIER) || productVersion.contains(MARIADB_IDENTIFIER)) {
         LOGGER.debug("Detected database dialect: MariaDB ({})", rawProductVersion);
         return DatabaseDialect.MARIADB;
      }

      if (productName.contains(MYSQL_IDENTIFIER)) {
         LOGGER.debug("Detected database dialect: MySQL ({})", rawProductVersion);
         return DatabaseDialect.MYSQL;
      }

      throw new SQLException(
         String.format(
            "Unsupported database engine (Product: '%s', Version: '%s'). Only MySQL and MariaDB are supported.",
            rawProductName,
            rawProductVersion
         )
      );
   }
}
