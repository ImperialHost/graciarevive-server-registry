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

import java.nio.file.Path;
import java.util.Objects;

/**
 * @author ImperialHost
 * @since 1.0
 */
public record RegistryPaths(Path databaseConfigFile, Path gameServersSchemaFile, Path hexIdOutputFile) {
   public RegistryPaths {
      databaseConfigFile = Objects.requireNonNull(databaseConfigFile, "databaseConfigFile must not be null").normalize();
      gameServersSchemaFile = Objects.requireNonNull(gameServersSchemaFile, "gameServersSchemaFile must not be null").normalize();
      hexIdOutputFile = Objects.requireNonNull(hexIdOutputFile, "hexIdOutputFile must not be null").normalize();
   }

   public static RegistryPaths defaults() {
      return fromBaseDir(Path.of(System.getProperty("user.dir")));
   }

   public static RegistryPaths fromBaseDir(Path baseDir) {
      Objects.requireNonNull(baseDir, "baseDir must not be null");
      return new RegistryPaths(
         baseDir.resolve("config").resolve("database.properties"),
         baseDir.resolve("schema").resolve("game_servers.sql"),
         baseDir.resolve("hexid").resolve("hexid.properties")
      );
   }
}
