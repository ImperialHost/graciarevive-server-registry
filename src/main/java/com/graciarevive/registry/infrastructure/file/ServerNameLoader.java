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
package com.graciarevive.registry.infrastructure.file;

import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.exception.RegistryException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class ServerNameLoader {
   private static final Logger LOGGER = LoggerFactory.getLogger(ServerNameLoader.class);
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static final String DEFAULT_RESOURCE_PATH = "/servername.json";
   private final String resourcePath;
   private volatile Map<Integer, String> cachedServerNames;

   public ServerNameLoader() {
      this(DEFAULT_RESOURCE_PATH);
   }

   public ServerNameLoader(String resourcePath) {
      this.resourcePath = Objects.requireNonNull(resourcePath, "resourcePath must not be null");
      if (resourcePath.isBlank()) {
         throw new IllegalArgumentException("resourcePath must not be blank");
      }
   }

   public Map<Integer, String> load() {
      Map<Integer, String> existing = this.cachedServerNames;
      if (existing != null) {
         return existing;
      }

      try (InputStream in = ServerNameLoader.class.getResourceAsStream(this.resourcePath)) {
         if (in == null) {
            throw new RegistryException("Resource not found: " + this.resourcePath);
         }

         JsonNode serversNode = MAPPER.readTree(in).path("servers_list").path("server");
         if (!serversNode.isArray()) {
            throw new RegistryException("Invalid JSON structure in " + this.resourcePath + ": expected 'server' array");
         }

         Map<Integer, String> map = new LinkedHashMap<>();

         for (JsonNode node : serversNode) {
            int id = node.path("id").asInt(-1);
            String name = node.path("name").asString("").strip();
            if (id >= 0 && !name.isEmpty()) {
               String previous = map.putIfAbsent(id, name);
               if (previous != null) {
                  LOGGER.warn("Duplicate server ID {} in {} (keeping '{}', ignoring '{}')", id, this.resourcePath, previous, name);
               }
            } else {
               LOGGER.warn("Skipping invalid server entry in {}: {}", this.resourcePath, node);
            }
         }

         LOGGER.info("Loaded {} server names from resource {}", map.size(), this.resourcePath);
         Map<Integer, String> unmodifiable = Collections.unmodifiableMap(map);
         this.cachedServerNames = unmodifiable;
         return unmodifiable;
      } catch (RegistryException e) {
         throw e;
      } catch (Exception e) {
         throw new RegistryException("Failed to load server names from " + this.resourcePath, e);
      }
   }
}
