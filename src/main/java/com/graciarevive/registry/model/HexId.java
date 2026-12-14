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

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;

/**
 * @author ImperialHost
 * @since 1.0
 */
public record HexId(byte[] value) {
   public static final int MAX_LENGTH = 32;
   private static final HexFormat HEX_FORMAT = HexFormat.of();
   private static final SecureRandom SECURE_RANDOM = new SecureRandom();

   public HexId(byte[] value) {
      Objects.requireNonNull(value, "hexId must not be null");
      if (value.length != 0 && value.length <= 32) {
         value = value.clone();
         this.value = value;
      } else {
         throw new IllegalArgumentException("hexId length must be between 1 and 32 bytes, got: " + value.length);
      }
   }

   public static HexId generate() {
      byte[] bytes = new byte[32];
      SECURE_RANDOM.nextBytes(bytes);
      return new HexId(bytes);
   }

   public static HexId fromHexString(String hex) {
      Objects.requireNonNull(hex, "hex string must not be null");

      try {
         return new HexId(HEX_FORMAT.parseHex(hex.strip()));
      } catch (IllegalArgumentException e) {
         throw new IllegalArgumentException("Invalid hexadecimal string format or byte length for hexId", e);
      }
   }

   public byte[] value() {
      return this.value.clone();
   }

   public String toHexString() {
      return HEX_FORMAT.formatHex(this.value);
   }

   @Override
   public boolean equals(Object o) {
      return o instanceof HexId other && Arrays.equals(this.value, other.value);
   }

   @Override
   public int hashCode() {
      return Arrays.hashCode(this.value);
   }

   @Override
   public String toString() {
      return "HexId[*** (" + this.value.length + " bytes)]";
   }
}
