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
package com.graciarevive.registry.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @author ImperialHost
 * @since 1.0
 */
public record GameServer(int serverId, HexId hexId, boolean isEnabled, LocalDateTime createdAt) {
   public GameServer {
      if (serverId <= 0) {
         throw new IllegalArgumentException("serverId must be positive");
      }

      Objects.requireNonNull(hexId, "hexId must not be null");
   }

   @Override
   public String toString() {
      return "GameServer[serverId=" + this.serverId + ", hexId=****, isEnabled=" + this.isEnabled + ", createdAt=" + this.createdAt + "]";
   }
}
