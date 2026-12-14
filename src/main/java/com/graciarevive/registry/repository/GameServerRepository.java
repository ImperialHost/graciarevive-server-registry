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
package com.graciarevive.registry.repository;

import java.util.List;
import java.util.Optional;

import com.graciarevive.registry.model.GameServer;
import com.graciarevive.registry.model.HexId;

/**
 * @author ImperialHost
 * @since 1.0
 */
public interface GameServerRepository {
   List<GameServer> findAll();

   Optional<GameServer> findById(int var1);

   Optional<GameServer> findByHexId(HexId var1);

   void insert(int var1, HexId var2, boolean var3);

   boolean updateStatus(int var1, boolean var2);

   boolean updateHexId(int var1, HexId var2);

   boolean deleteById(int var1);

   boolean existsById(int var1);
}
