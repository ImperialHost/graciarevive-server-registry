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
package com.graciarevive.registry.infrastructure.i18n;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;

/**
 * @author ImperialHost
 * @since 1.0
 */
public final class MessageService {
   private static final String BUNDLE_BASE_NAME = "messages";
   private static final Set<String> SUPPORTED_LANGUAGES = Set.of("ro", "en", "es", "el", "ru", "pt", "it", "de", "nl");
   private final Locale locale;
   private final ResourceBundle bundle;

   public MessageService(String languageCode) {
      String normalized = normalizeLanguage(languageCode);
      this.locale = Locale.of(normalized);
      this.bundle = ResourceBundle.getBundle(BUNDLE_BASE_NAME, this.locale);
   }

   public String get(String key, Object... args) {
      Objects.requireNonNull(key, "key must not be null");
      String pattern;
      try {
         pattern = this.bundle.getString(key);
      } catch (MissingResourceException e) {
         return '!' + key + '!';
      }

      if (args != null && args.length > 0) {
         MessageFormat formatter = new MessageFormat(pattern, this.locale);
         return formatter.format(args);
      }
      return pattern;
   }

   public boolean isConfirmed(String input) {
      if (input == null) {
         return false;
      }
      String trimmed = input.strip().toLowerCase(this.locale);
      if (trimmed.equals("y") || trimmed.equals("yes")) {
         return true;
      }
      return switch (this.locale.getLanguage()) {
         case "ro" -> trimmed.equals("d") || trimmed.equals("da");
         case "es", "it" -> trimmed.equals("s") || trimmed.equals("si") || trimmed.equals("sí") || trimmed.equals("sì");
         case "pt" -> trimmed.equals("s") || trimmed.equals("sim");
         case "de", "nl" -> trimmed.equals("j") || trimmed.equals("ja");
         case "el" -> trimmed.equals("ν") || trimmed.equals("ναι");
         case "ru" -> trimmed.equals("д") || trimmed.equals("да");
         default -> false;
      };
   }

   public Locale getLocale() {
      return this.locale;
   }

   private static String normalizeLanguage(String languageCode) {
      if (languageCode != null && !languageCode.isBlank()) {
         String lower = languageCode.strip().toLowerCase(Locale.ROOT);
         return SUPPORTED_LANGUAGES.contains(lower) ? lower : "en";
      }
      return "en";
   }
}
