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
package com.graciarevive.registry.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.exception.RegistryException;
import com.graciarevive.registry.infrastructure.file.HexIdFileWriter;
import com.graciarevive.registry.model.GameServer;
import com.graciarevive.registry.model.HexId;
import com.graciarevive.registry.repository.GameServerRepository;
import com.graciarevive.registry.security.identity.ServerIdentityGenerator;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class GameServerService {
   private static final Logger LOGGER = LoggerFactory.getLogger(GameServerService.class);
   private static final int MIN_SERVER_ID = 1;
   private static final int MAX_SERVER_ID = 127;
   private final GameServerRepository repository;
   private final ServerIdentityGenerator identityGenerator;
   private final HexIdFileWriter fileWriter;

   public GameServerService(GameServerRepository repository, ServerIdentityGenerator identityGenerator, HexIdFileWriter fileWriter) {
      this.repository = Objects.requireNonNull(repository, "repository must not be null");
      this.identityGenerator = Objects.requireNonNull(identityGenerator, "identityGenerator must not be null");
      this.fileWriter = Objects.requireNonNull(fileWriter, "fileWriter must not be null");
   }

   public List<GameServer> getAllServers() {
      List<GameServer> servers = this.repository.findAll();
      LOGGER.debug("Loaded {} servers", servers.size());
      return servers;
   }

   public void registerServer(int serverId, Path outputFile) {
      this.validateServerId(serverId);
      this.validateOutputPath(outputFile);
      HexId hexId = this.identityGenerator.generate();
      this.repository.insert(serverId, hexId, true);

      try {
         this.fileWriter.write(outputFile, serverId, hexId);
         LOGGER.info("Server {} registered successfully (file: {})", serverId, outputFile.getFileName());
      } catch (Exception fileEx) {
         LOGGER.error("Failed to write hexid file for server {}. Rolling back database entry...", serverId, fileEx);
         this.rollbackDatabaseInsert(serverId, fileEx);
         throw fileEx;
      }
   }

   public void rotateServerKey(int serverId, Path outputFile) {
      this.validateServerId(serverId);
      this.validateOutputPath(outputFile);
      GameServer existingServer = this.repository
         .findById(serverId)
         .orElseThrow(() -> new RegistryException("Server with ID " + serverId + " does not exist."));
      HexId previousHexId = existingServer.hexId();
      HexId newHexId = this.identityGenerator.generate();
      if (!this.repository.updateHexId(serverId, newHexId)) {
         throw new RegistryException("Failed to rotate key: server " + serverId + " no longer exists.");
      }

      try {
         this.fileWriter.write(outputFile, serverId, newHexId);
         LOGGER.info("Rotated HexId for server {} successfully (file: {})", serverId, outputFile.getFileName());
      } catch (Exception fileEx) {
         LOGGER.error("Failed to write rotated hexid file for server {}. Restoring previous key...", serverId, fileEx);
         this.rollbackDatabaseKeyRotation(serverId, previousHexId, fileEx);
         throw fileEx;
      }
   }

   public void toggleServerStatus(int serverId) {
      this.validateServerId(serverId);
      GameServer server = this.repository.findById(serverId).orElseThrow(() -> new RegistryException("Server with ID " + serverId + " does not exist."));
      boolean newStatus = !server.isEnabled();
      if (!this.repository.updateStatus(serverId, newStatus)) {
         throw new RegistryException("Failed to update status: server " + serverId + " was removed concurrently.");
      }
   }

   public void deleteServer(int serverId) {
      this.validateServerId(serverId);
      if (!this.repository.deleteById(serverId)) {
         throw new RegistryException("Server with ID " + serverId + " does not exist.");
      }

      LOGGER.info("Server {} deleted", serverId);
   }

   private void validateServerId(int serverId) {
      if (serverId < MIN_SERVER_ID || serverId > MAX_SERVER_ID) {
         throw new RegistryException(
            "Invalid Server ID: " + serverId + ". Must be between " + MIN_SERVER_ID + " and " + MAX_SERVER_ID + "."
         );
      }
   }

   private void validateOutputPath(Path outputFile) {
      Objects.requireNonNull(outputFile, "outputFile must not be null");
      if (Files.isDirectory(outputFile)) {
         throw new RegistryException("Target output path is a directory, not a file: " + outputFile);
      }

      Path parentDir = outputFile.toAbsolutePath().getParent();
      if (parentDir != null && Files.exists(parentDir) && !Files.isWritable(parentDir)) {
         throw new RegistryException("Target directory is not writable: " + parentDir);
      }
   }

   private void rollbackDatabaseInsert(int serverId, Exception originalException) {
      try {
         this.repository.deleteById(serverId);
         LOGGER.warn("Rolled back database entry for server {}", serverId);
      } catch (Exception rollbackEx) {
         originalException.addSuppressed(rollbackEx);
         LOGGER.error("Critical: Failed to rollback database entry for server {}", serverId, rollbackEx);
      }
   }

   private void rollbackDatabaseKeyRotation(int serverId, HexId previousHexId, Exception originalException) {
      try {
         this.repository.updateHexId(serverId, previousHexId);
         LOGGER.warn("Restored previous HexId in database for server {}", serverId);
      } catch (Exception rollbackEx) {
         originalException.addSuppressed(rollbackEx);
         LOGGER.error("Critical: Failed to restore previous HexId for server {}", serverId, rollbackEx);
      }
   }
}
