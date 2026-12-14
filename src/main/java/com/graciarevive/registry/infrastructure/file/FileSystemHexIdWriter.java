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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;

import com.graciarevive.registry.exception.RegistryException;
import com.graciarevive.registry.model.HexId;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class FileSystemHexIdWriter implements HexIdFileWriter {
   private static final int MIN_SERVER_ID = 1;
   private static final int MAX_SERVER_ID = 71;
   private static final String OWNER_ONLY_PERMISSIONS = "rw-------";

   @Override
   public void write(Path outputFile, int serverId, HexId hexId) {
      Objects.requireNonNull(outputFile, "outputFile must not be null");
      Objects.requireNonNull(hexId, "hexId must not be null");

      if (serverId < MIN_SERVER_ID || serverId > MAX_SERVER_ID) {
         throw new IllegalArgumentException(
            "serverId must be between %d and %d, got: %d".formatted(MIN_SERVER_ID, MAX_SERVER_ID, serverId)
         );
      }

      String content = """
            # GraciaRevive game-engine Identity
            HexID=%s
            ServerID=%d
            """.formatted(hexId.toHexString(), serverId);

      Path targetPath = outputFile.toAbsolutePath();
      Path parentDir = targetPath.getParent();
      Path tempFile = null;

      try {
         if (parentDir != null) {
            Files.createDirectories(parentDir);
         }

         tempFile = this.createSecureTempFile(parentDir, targetPath.getFileName().toString());
         Files.writeString(tempFile, content, StandardCharsets.UTF_8);
         this.moveAtomically(tempFile, targetPath);
         tempFile = null;
      } catch (IOException e) {
         throw new RegistryException("Failed to securely write HexId file to " + targetPath, e);
      } finally {
         if (tempFile != null) {
            try {
               Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
            }
         }
      }
   }

   private Path createSecureTempFile(Path directory, String prefix) throws IOException {
      Path dir = directory != null ? directory : Path.of(".");
      String tempPrefix = "." + prefix + ".";
      if (this.isPosixSupported(dir)) {
         FileAttribute<?> attr = PosixFilePermissions.asFileAttribute(
            PosixFilePermissions.fromString(OWNER_ONLY_PERMISSIONS)
         );
         return Files.createTempFile(dir, tempPrefix, ".tmp", attr);
      } else {
         Path tempFile = Files.createTempFile(dir, tempPrefix, ".tmp");
         this.applyWindowsOwnerOnlyAcl(tempFile);
         return tempFile;
      }
   }

   private void applyWindowsOwnerOnlyAcl(Path file) throws IOException {
      AclFileAttributeView aclView = Files.getFileAttributeView(file, AclFileAttributeView.class);
      if (aclView != null) {
         UserPrincipal owner = aclView.getOwner();
         AclEntry ownerFullControl = AclEntry.newBuilder()
            .setType(AclEntryType.ALLOW)
            .setPrincipal(owner)
            .setPermissions(EnumSet.allOf(AclEntryPermission.class))
            .build();
         aclView.setAcl(List.of(ownerFullControl));
      }
   }

   private void moveAtomically(Path source, Path target) throws IOException {
      try {
         Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException e) {
         Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private boolean isPosixSupported(Path path) {
      return path.getFileSystem().supportedFileAttributeViews().contains("posix");
   }
}
