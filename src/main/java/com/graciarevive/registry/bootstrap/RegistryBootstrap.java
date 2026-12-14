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
package com.graciarevive.registry.bootstrap;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.cli.RegistryCli;
import com.graciarevive.registry.config.RegistryConfig;
import com.graciarevive.registry.config.RegistryLoader;
import com.graciarevive.registry.config.RegistryPaths;
import com.graciarevive.registry.exception.RegistryException;
import com.graciarevive.registry.infrastructure.database.DatabaseConnectionProvider;
import com.graciarevive.registry.infrastructure.database.DatabaseDialect;
import com.graciarevive.registry.infrastructure.database.DatabaseSchemaInitializer;
import com.graciarevive.registry.infrastructure.database.SqlDialectDetector;
import com.graciarevive.registry.infrastructure.file.FileSystemHexIdWriter;
import com.graciarevive.registry.infrastructure.file.HexIdFileWriter;
import com.graciarevive.registry.infrastructure.file.ServerNameLoader;
import com.graciarevive.registry.infrastructure.i18n.MessageService;
import com.graciarevive.registry.repository.GameServerRepository;
import com.graciarevive.registry.repository.JdbcGameServerRepository;
import com.graciarevive.registry.security.identity.SecureServerIdentityGenerator;
import com.graciarevive.registry.security.identity.ServerIdentityGenerator;
import com.graciarevive.registry.service.GameServerService;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class RegistryBootstrap {
   private static final Logger LOGGER = LoggerFactory.getLogger(RegistryBootstrap.class);
   private static final int CONNECTION_TIMEOUT_SECONDS = 5;

   public static void main(String[] args) {
      int exitCode = new RegistryBootstrap().run(args);
      if (exitCode != 0) {
         System.exit(exitCode);
      }
   }

   private int run(String[] args) {
      LOGGER.info("Starting GraciaRevive Server Registry...");

      try {
         BootstrapOptions options = this.parseArguments(args);
         RegistryPaths paths = options.baseDir() != null ? RegistryPaths.fromBaseDir(options.baseDir()) : RegistryPaths.defaults();
         RegistryConfig config = RegistryLoader.load(paths.databaseConfigFile());
         DatabaseConnectionProvider connectionProvider = new DatabaseConnectionProvider(config);
         DatabaseDialect dialect = this.verifyDatabaseConnection(connectionProvider);
         LOGGER.info("Connected to database engine: {}", dialect);
         DatabaseSchemaInitializer schemaInitializer = new DatabaseSchemaInitializer(connectionProvider);
         GameServerRepository gameServerRepository = new JdbcGameServerRepository(connectionProvider);
         ServerIdentityGenerator identityGenerator = new SecureServerIdentityGenerator();
         HexIdFileWriter hexIdFileWriter = new FileSystemHexIdWriter();
         GameServerService gameServerService = new GameServerService(gameServerRepository, identityGenerator, hexIdFileWriter);
         MessageService messageService = new MessageService(options.language());
         ServerNameLoader serverNameLoader = new ServerNameLoader();
         RegistryCli cli = new RegistryCli(gameServerService, schemaInitializer, serverNameLoader, messageService, paths);
         cli.start();
         LOGGER.info("Registry stopped cleanly.");
         return 0;
      } catch (Exception e) {
         LOGGER.error("Registry failed to start or encountered a fatal error: {}", e.getMessage(), e);
         return 1;
      }
   }

   private DatabaseDialect verifyDatabaseConnection(DatabaseConnectionProvider connectionProvider) {
      try (Connection connection = connectionProvider.getConnection()) {
         if (!connection.isValid(CONNECTION_TIMEOUT_SECONDS)) {
            throw new RegistryException("Database connection validation timed out after " + CONNECTION_TIMEOUT_SECONDS + " seconds.");
         } else {
            return SqlDialectDetector.detectDialect(connection);
         }
      } catch (SQLException e) {
         throw new RegistryException("Failed to verify database connection and dialect", e);
      }
   }

   private BootstrapOptions parseArguments(String[] args) {
	      String osLanguage = Locale.getDefault().getLanguage().toLowerCase(Locale.ROOT);
	      String defaultLanguage = switch (osLanguage) {
	         case "ro", "es", "el", "ru", "pt", "it", "de", "nl" -> osLanguage;
	         default -> "en";
	      };
	      String language = System.getProperty("app.language", defaultLanguage).toLowerCase(Locale.ROOT);
	      Path baseDir = null;

	      if (args != null) {
	         for (String arg : args) {
	            if (arg.startsWith("--lang=")) {
	               String requestedLang = arg.substring("--lang=".length()).strip().toLowerCase(Locale.ROOT);
	               if (!requestedLang.isEmpty()) {
	                  language = requestedLang;
	               }
	            } else if (arg.startsWith("--base-dir=")) {
	               String dir = arg.substring("--base-dir=".length()).strip();
	               if (!dir.isEmpty()) {
	                  baseDir = Path.of(dir);
	               }
	            }
	         }
	      }

	      return new BootstrapOptions(language, baseDir);
	   }

   private record BootstrapOptions(String language, Path baseDir) {
   }
}
