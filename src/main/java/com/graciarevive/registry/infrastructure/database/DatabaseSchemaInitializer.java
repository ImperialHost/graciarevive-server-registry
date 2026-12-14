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
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.exception.RegistryException;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class DatabaseSchemaInitializer {
   private static final Logger LOGGER = LoggerFactory.getLogger(DatabaseSchemaInitializer.class);
   private static final String TABLE_GAME_SERVERS = "game_servers";
   private static final String COLUMN_IS_ENABLED = "is_enabled";
   private static final Pattern SQL_COMMENT_PATTERN = Pattern.compile("(?m)^\\s*--.*$");
   private static final String ADD_IS_ENABLED_COLUMN_SQL = """
         ALTER TABLE game_servers
         ADD COLUMN is_enabled TINYINT(1)
         NOT NULL DEFAULT 1
         COMMENT 'Flag status: 1 = Active, 0 = Disabled'
         AFTER hexid
         """;
   private final DatabaseConnectionProvider connectionProvider;

   public DatabaseSchemaInitializer(DatabaseConnectionProvider connectionProvider) {
      this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider must not be null");
   }

   public void initialize(String schemaSql) {
      this.validateSchemaSql(schemaSql);

      try (
         Connection connection = this.connectionProvider.getConnection();
         Statement statement = connection.createStatement()
      ) {
         this.executeSqlScript(statement, schemaSql);
         this.ensureIsEnabledColumnExists(connection, statement);
         LOGGER.info("Database schema initialization completed successfully.");
      } catch (SQLException e) {
         throw new RegistryException("Failed to initialize or migrate database schema.", e);
      }
   }

   private void validateSchemaSql(String schemaSql) {
      if (schemaSql == null || schemaSql.isBlank()) {
         throw new RegistryException("Database schema SQL script must not be null or blank.");
      }
   }

   private void executeSqlScript(Statement statement, String schemaSql) throws SQLException {
      String sanitizedSql = SQL_COMMENT_PATTERN.matcher(schemaSql).replaceAll("");
      String[] statements = sanitizedSql.split(";");

      for (String rawStatement : statements) {
         String sql = rawStatement.strip();
         if (!sql.isEmpty()) {
            statement.execute(sql);
         }
      }
   }

   private void ensureIsEnabledColumnExists(Connection connection, Statement statement) throws SQLException {
      DatabaseMetaData metaData = connection.getMetaData();
      String catalog = connection.getCatalog();
      String tableName = this.normalizeIdentifier(metaData, TABLE_GAME_SERVERS);
      String columnName = this.normalizeIdentifier(metaData, COLUMN_IS_ENABLED);

      try (ResultSet resultSet = metaData.getColumns(catalog, null, tableName, columnName)) {
         if (resultSet.next()) {
            return;
         }
      }

      LOGGER.warn("Column '{}' is missing in table '{}'. Applying migration.", COLUMN_IS_ENABLED, TABLE_GAME_SERVERS);
      statement.execute(ADD_IS_ENABLED_COLUMN_SQL);
      LOGGER.info("Migration completed successfully. Column '{}' added to '{}'.", COLUMN_IS_ENABLED, TABLE_GAME_SERVERS);
   }

   private String normalizeIdentifier(DatabaseMetaData metaData, String identifier) throws SQLException {
      if (metaData.storesUpperCaseIdentifiers()) {
         return identifier.toUpperCase(Locale.ROOT);
      }
      return metaData.storesLowerCaseIdentifiers() ? identifier.toLowerCase(Locale.ROOT) : identifier;
   }
}
