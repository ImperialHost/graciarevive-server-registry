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

import com.graciarevive.registry.exception.RegistryException;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class FileIOException extends RegistryException {
   private static final long serialVersionUID = 1L;

   public FileIOException(String message) {
      super(message);
   }

   public FileIOException(String message, Throwable cause) {
      super(message, cause);
   }

   public FileIOException(Throwable cause) {
      super(cause);
   }
}
