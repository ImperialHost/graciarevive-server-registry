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
package com.graciarevive.registry.cli;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Scanner;

import com.graciarevive.registry.config.RegistryPaths;
import com.graciarevive.registry.exception.RegistryException;
import com.graciarevive.registry.infrastructure.database.DatabaseSchemaInitializer;
import com.graciarevive.registry.infrastructure.file.FileIO;
import com.graciarevive.registry.infrastructure.file.ServerNameLoader;
import com.graciarevive.registry.infrastructure.i18n.MessageService;
import com.graciarevive.registry.model.GameServer;
import com.graciarevive.registry.model.HexId;
import com.graciarevive.registry.service.GameServerService;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class RegistryCli {
   private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
   private final GameServerService gameServerService;
   private final DatabaseSchemaInitializer schemaInitializer;
   private final ServerNameLoader serverNameLoader;
   private final MessageService messages;
   private final RegistryPaths paths;
   private final Scanner scanner;

   public RegistryCli(
      GameServerService gameServerService,
      DatabaseSchemaInitializer schemaInitializer,
      ServerNameLoader serverNameLoader,
      MessageService messages,
      RegistryPaths paths
   ) {
      this.gameServerService = Objects.requireNonNull(gameServerService, "gameServerService must not be null");
      this.schemaInitializer = Objects.requireNonNull(schemaInitializer, "schemaInitializer must not be null");
      this.serverNameLoader = Objects.requireNonNull(serverNameLoader, "serverNameLoader must not be null");
      this.messages = Objects.requireNonNull(messages, "messages must not be null");
      this.paths = Objects.requireNonNull(paths, "paths must not be null");
      this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
   }

   public void start() {
      while (true) {
         this.printMenu();
         System.out.print("👉 " + this.messages.get("prompt.select") + " ");
         if (!this.scanner.hasNext()) {
            System.out.println();
            return;
         }

         OptionalInt option = this.readIntOrWarn(this.messages.get("prompt.invalid"));
         if (option.isPresent()) {
            try {
               switch (option.getAsInt()) {
                  case 1 -> this.initializeDatabaseSchema();
                  case 2 -> this.showAvailableServerNames();
                  case 3 -> this.registerServer();
                  case 4 -> this.listRegisteredServers();
                  case 5 -> this.deleteServer();
                  case 6 -> this.toggleServerStatus();
                  case 7 -> this.rotateServerKey();
                  case 8 -> {
                     System.out.println("👋 " + this.messages.get("menu.exitMessage"));
                     return;
                  }
                  default -> System.out.println(this.messages.get("prompt.invalid"));
               }
            } catch (RegistryException e) {
               System.out.println(this.messages.get("error.operationFailed", e.getMessage()));
            }
         }
      }
   }

   private void initializeDatabaseSchema() {
      String sql = FileIO.readString(this.paths.gameServersSchemaFile());
      this.schemaInitializer.initialize(sql);
      System.out.println(this.messages.get("schema.initialized"));
   }

   private void printMenu() {
      System.out.println("\n===== " + this.messages.get("menu.title") + " =====\n");
      System.out.println("📂 1. " + this.messages.get("menu.option1"));
      System.out.println("📄 2. " + this.messages.get("menu.option2"));
      System.out.println("💾 3. " + this.messages.get("menu.option3"));
      System.out.println("📋 4. " + this.messages.get("menu.option4"));
      System.out.println("🗑️ 5. " + this.messages.get("menu.option5"));
      System.out.println("⚙️ 6. " + this.messages.get("menu.option6"));
      System.out.println("🔑 7. " + this.messages.get("menu.option7"));
      System.out.println("👋 8. " + this.messages.get("menu.option8"));
   }

   private void showAvailableServerNames() {
      this.serverNameLoader.load().forEach((id, name) -> System.out.println(id + " → " + name));
   }

   private void listRegisteredServers() {
      List<GameServer> servers = this.gameServerService.getAllServers();
      if (servers.isEmpty()) {
         System.out.println(this.messages.get("list.empty"));
         return;
      }

      for (GameServer server : servers) {
         String formattedDate = server.createdAt() != null ? server.createdAt().format(DATE_FORMATTER) : "N/A";
         String statusLabel = server.isEnabled() ? this.messages.get("status.enabled") : this.messages.get("status.disabled");
         System.out.println(this.messages.get("list.row", server.serverId(), this.maskHexId(server.hexId()), statusLabel, formattedDate));
      }
   }

   private void registerServer() {
      System.out.print(this.messages.get("server.chooseId") + " ");
      OptionalInt idOpt = this.readIntOrWarn(this.messages.get("server.invalidNumber"));
      if (idOpt.isPresent()) {
         int id = idOpt.getAsInt();
         System.out.print(this.messages.get("server.confirmRegister", id) + " ");
         if (this.scanner.hasNext()) {
            String confirm = this.scanner.next();
            if (!this.messages.isConfirmed(confirm)) {
               System.out.println(this.messages.get("server.cancelled"));
            } else {
               this.gameServerService.registerServer(id, this.paths.hexIdOutputFile());
               System.out.println(this.messages.get("server.registered"));
            }
         }
      }
   }

   private void deleteServer() {
      System.out.print(this.messages.get("delete.chooseId") + " ");
      OptionalInt idOpt = this.readIntOrWarn(this.messages.get("server.invalidNumber"));
      if (idOpt.isPresent()) {
         int id = idOpt.getAsInt();
         System.out.print(this.messages.get("delete.confirm", id) + " ");
         if (this.scanner.hasNext()) {
            String confirm = this.scanner.next();
            if (!this.messages.isConfirmed(confirm)) {
               System.out.println(this.messages.get("delete.cancelled"));
            } else {
               this.gameServerService.deleteServer(id);
               System.out.println(this.messages.get("delete.success"));
            }
         }
      }
   }

   private void toggleServerStatus() {
      System.out.print(this.messages.get("status.chooseId") + " ");
      OptionalInt idOpt = this.readIntOrWarn(this.messages.get("server.invalidNumber"));
      if (idOpt.isPresent()) {
         int id = idOpt.getAsInt();
         this.gameServerService.toggleServerStatus(id);
         System.out.println(this.messages.get("status.success"));
      }
   }

   private void rotateServerKey() {
      System.out.print(this.messages.get("rotate.chooseId") + " ");
      OptionalInt idOpt = this.readIntOrWarn(this.messages.get("server.invalidNumber"));
      if (idOpt.isPresent()) {
         int id = idOpt.getAsInt();
         System.out.print(this.messages.get("rotate.confirm", id) + " ");
         if (this.scanner.hasNext()) {
            String confirm = this.scanner.next();
            if (!this.messages.isConfirmed(confirm)) {
               System.out.println(this.messages.get("rotate.cancelled"));
            } else {
               this.gameServerService.rotateServerKey(id, this.paths.hexIdOutputFile());
               System.out.println(this.messages.get("rotate.success"));
            }
         }
      }
   }

   private OptionalInt readIntOrWarn(String invalidMessage) {
      if (!this.scanner.hasNext()) {
         return OptionalInt.empty();
      }
      if (!this.scanner.hasNextInt()) {
         System.out.println(invalidMessage);
         this.scanner.next();
         return OptionalInt.empty();
      }
      return OptionalInt.of(this.scanner.nextInt());
   }

   private String maskHexId(HexId hexId) {
      String hex = hexId.toHexString();
      return hex.length() <= 16 ? "****" : hex.substring(0, 8) + "..." + hex.substring(hex.length() - 8);
   }
}
