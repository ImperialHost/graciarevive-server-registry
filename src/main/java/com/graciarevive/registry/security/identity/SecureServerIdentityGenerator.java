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
package com.graciarevive.registry.security.identity;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Objects;

import com.graciarevive.registry.model.HexId;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class SecureServerIdentityGenerator implements ServerIdentityGenerator {
   private static final SecureRandom DEFAULT_RANDOM = new SecureRandom();
   private final SecureRandom secureRandom;

   public SecureServerIdentityGenerator() {
      this(DEFAULT_RANDOM);
   }

   public SecureServerIdentityGenerator(SecureRandom secureRandom) {
      this.secureRandom = Objects.requireNonNull(secureRandom, "secureRandom must not be null");
   }

   @Override
   public HexId generate() {
      byte[] buffer = new byte[32];
      this.secureRandom.nextBytes(buffer);

      try {
         return new HexId(buffer);
      } finally {
         Arrays.fill(buffer, (byte)0);
      }
   }
}
