package com.docsia.docsia.version;

import java.util.Comparator;

/** Numéro de version comparable numériquement : 4.10 > 4.9. */
public record VersionNumber(int major, int minor, int patch) implements Comparable<VersionNumber> {
  private static final Comparator<VersionNumber> ORDER =
      Comparator.comparingInt(VersionNumber::major)
          .thenComparingInt(VersionNumber::minor)
          .thenComparingInt(VersionNumber::patch);

  public static VersionNumber parse(String version) {
    VersionPolicy.requireStable(version);
    String[] parts = version.split("\\.");
    return new VersionNumber(
        Integer.parseInt(parts[0]),
        parts.length > 1 ? Integer.parseInt(parts[1]) : 0,
        parts.length > 2 ? Integer.parseInt(parts[2]) : 0);
  }

  @Override
  public int compareTo(VersionNumber other) {
    return ORDER.compare(this, other);
  }
}
