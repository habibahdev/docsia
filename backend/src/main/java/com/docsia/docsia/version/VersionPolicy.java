package com.docsia.docsia.version;

import java.util.regex.Pattern;

/**
 * Règles sur les numéros de version (ADR-009). Doit rester cohérent avec la contrainte SQL
 * ck_doc_version_stable.
 */
public final class VersionPolicy {
  private static final Pattern STABLE = Pattern.compile("[0-9]+(\\.[0-9]+){0,2}");

  private VersionPolicy() {}

  /** Stable = numérique pointé (21, 4.1, 4.1.3). Rejette -RC1, -SNAPSHOT, -ea, etc. */
  public static boolean isStable(String version) {
    return version != null && STABLE.matcher(version).matches();
  }

  public static void requireStable(String version) {
    if (!isStable(version)) {
      throw new IllegalArgumentException("Version non stable ou invalide : « \" + version + \" »");
    }
  }

  /** Une version n'a de sens qu'avec une technologie. */
  public static void requireTechnologyWhenVersionGiven(String technologySlug, String version) {
    boolean hasVersion = version != null && !version.isBlank();
    boolean hasTechnology = technologySlug != null && !technologySlug.isBlank();
    if (hasVersion && !hasTechnology) {
      throw new VersionRequiresTechnologyException();
    }
  }
}
