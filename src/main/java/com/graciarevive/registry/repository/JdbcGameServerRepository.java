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

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.graciarevive.registry.exception.RegistryException;
import com.graciarevive.registry.infrastructure.database.DatabaseConnectionProvider;
import com.graciarevive.registry.model.GameServer;
import com.graciarevive.registry.model.HexId;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class JdbcGameServerRepository implements GameServerRepository {
   private static final Logger LOGGER = LoggerFactory.getLogger(JdbcGameServerRepository.class);
   private static final String SQLSTATE_INTEGRITY_CONSTRAINT_VIOLATION = "23";
   private static final String SELECT_ALL_SERVERS_SQL = "SELECT server_id, hexid, is_enabled, created_at FROM game_servers ORDER BY server_id ASC";
   private static final String SELECT_SERVER_BY_ID_SQL = "SELECT server_id, hexid, is_enabled, created_at FROM game_servers WHERE server_id = ?";
   private static final String SELECT_SERVER_BY_HEXID_SQL = "SELECT server_id, hexid, is_enabled, created_at FROM game_servers WHERE hexid = ?";
   private static final String INSERT_SERVER_SQL = "INSERT INTO game_servers (server_id, hexid, is_enabled) VALUES (?, ?, ?)";
   private static final String UPDATE_SERVER_STATUS_SQL = "UPDATE game_servers SET is_enabled = ? WHERE server_id = ?";
   private static final String UPDATE_SERVER_HEXID_SQL = "UPDATE game_servers SET hexid = ? WHERE server_id = ?";
   private static final String DELETE_SERVER_SQL = "DELETE FROM game_servers WHERE server_id = ?";
   private static final String EXISTS_SERVER_SQL = "SELECT 1 FROM game_servers WHERE server_id = ? LIMIT 1";
   private final DatabaseConnectionProvider connectionProvider;

   public JdbcGameServerRepository(DatabaseConnectionProvider connectionProvider) {
      this.connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider must not be null");
   }

   @Override
   public List<GameServer> findAll() {
      List<GameServer> servers = new ArrayList<>();

      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(SELECT_ALL_SERVERS_SQL);
         ResultSet rs = ps.executeQuery()
      ) {
         while (rs.next()) {
            servers.add(this.mapRowToGameServer(rs));
         }

         return List.copyOf(servers);
      } catch (SQLException e) {
         throw new RegistryException("Failed to fetch registered servers", e);
      }
   }

   @Override
   public Optional<GameServer> findById(int serverId) {
      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(SELECT_SERVER_BY_ID_SQL)
      ) {
         ps.setInt(1, serverId);

         try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(this.mapRowToGameServer(rs)) : Optional.empty();
         }
      } catch (SQLException e) {
         throw new RegistryException("Failed to fetch server with ID " + serverId, e);
      }
   }

   @Override
   public Optional<GameServer> findByHexId(HexId hexId) {
      Objects.requireNonNull(hexId, "hexId must not be null");
      byte[] hexBytes = hexId.value();

      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(SELECT_SERVER_BY_HEXID_SQL)
      ) {
         ps.setBytes(1, hexBytes);

         try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(this.mapRowToGameServer(rs)) : Optional.empty();
         }
      } catch (SQLException e) {
         throw new RegistryException("Failed to fetch server by HexId", e);
      } finally {
         Arrays.fill(hexBytes, (byte)0);
      }
   }

   @Override
   public void insert(int serverId, HexId hexId, boolean isEnabled) {
      Objects.requireNonNull(hexId, "hexId must not be null");
      byte[] hexBytes = hexId.value();

      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(INSERT_SERVER_SQL)
      ) {
         ps.setInt(1, serverId);
         ps.setBytes(2, hexBytes);
         ps.setBoolean(3, isEnabled);
         ps.executeUpdate();
         LOGGER.info("Successfully registered new game server with ID: {}", serverId);
      } catch (SQLException e) {
         if (this.isConstraintViolation(e)) {
            throw new RegistryException("Server ID " + serverId + " or its HexId is already registered in the database.", e);
         }

         throw new RegistryException("Failed to insert server " + serverId, e);
      } finally {
         Arrays.fill(hexBytes, (byte)0);
      }
   }

   @Override
   public boolean updateStatus(int serverId, boolean isEnabled) {
      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(UPDATE_SERVER_STATUS_SQL)
      ) {
         ps.setBoolean(1, isEnabled);
         ps.setInt(2, serverId);
         boolean updated = ps.executeUpdate() > 0;
         if (updated) {
            LOGGER.info("Updated status for game server ID {} to: {}", serverId, isEnabled ? "ENABLED" : "DISABLED");
         }

         return updated;
      } catch (SQLException e) {
         throw new RegistryException("Failed to update status for server " + serverId, e);
      }
   }

   @Override
   public boolean updateHexId(int serverId, HexId newHexId) {
      Objects.requireNonNull(newHexId, "newHexId must not be null");
      byte[] hexBytes = newHexId.value();

      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(UPDATE_SERVER_HEXID_SQL)
      ) {
         ps.setBytes(1, hexBytes);
         ps.setInt(2, serverId);
         boolean updated = ps.executeUpdate() > 0;
         if (updated) {
            LOGGER.info("Rotated HexId for game server ID: {}", serverId);
         }

         return updated;
      } catch (SQLException e) {
         if (this.isConstraintViolation(e)) {
            throw new RegistryException("Generated HexId collided with an existing server entry.", e);
         }
         throw new RegistryException("Failed to update HexId for server " + serverId, e);
      } finally {
         Arrays.fill(hexBytes, (byte)0);
      }
   }

   @Override
   public boolean deleteById(int serverId) {
      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(DELETE_SERVER_SQL)
      ) {
         ps.setInt(1, serverId);
         boolean deleted = ps.executeUpdate() > 0;
         if (deleted) {
            LOGGER.info("Deleted game server with ID: {}", serverId);
         }

         return deleted;
      } catch (SQLException e) {
         throw new RegistryException("Failed to delete server " + serverId, e);
      }
   }

   @Override
   public boolean existsById(int serverId) {
      try (
         Connection con = this.connectionProvider.getConnection();
         PreparedStatement ps = con.prepareStatement(EXISTS_SERVER_SQL)
      ) {
         ps.setInt(1, serverId);

         try (ResultSet rs = ps.executeQuery()) {
            return rs.next();
         }
      } catch (SQLException e) {
         throw new RegistryException("Failed to check existence for server " + serverId, e);
      }
   }

   private GameServer mapRowToGameServer(ResultSet rs) throws SQLException {
      Timestamp createdAtTs = rs.getTimestamp("created_at");
      LocalDateTime createdAt = createdAtTs != null ? createdAtTs.toLocalDateTime() : null;
      byte[] rawHex = rs.getBytes("hexid");

      HexId hexId;
      try {
         hexId = new HexId(rawHex);
      } finally {
         if (rawHex != null) {
            Arrays.fill(rawHex, (byte)0);
         }
      }

      return new GameServer(rs.getInt("server_id"), hexId, rs.getBoolean("is_enabled"), createdAt);
   }

   private boolean isConstraintViolation(SQLException e) {
      String sqlState = e.getSQLState();
      return sqlState != null && sqlState.startsWith(SQLSTATE_INTEGRITY_CONSTRAINT_VIOLATION);
   }
}
