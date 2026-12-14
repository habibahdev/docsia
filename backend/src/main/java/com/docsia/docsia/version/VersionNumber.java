package com.docsia.docsia.version;

import java.math.BigInteger;
import java.util.Comparator;

/** Numéro de version comparable numériquement : 4.10 > 4.9. */
public record VersionNumber(BigInteger major, BigInteger minor, BigInteger patch)
    implements Comparable<VersionNumber> {
  private static final Comparator<VersionNumber> ORDER =
      Comparator.comparing(VersionNumber::major)
          .thenComparing(VersionNumber::minor)
          .thenComparing(VersionNumber::patch);

  public static VersionNumber parse(String version) {
    VersionPolicy.requireStable(version);
    String[] parts = version.split("\\.");
    return new VersionNumber(
        new BigInteger(parts[0]),
        parts.length > 1 ? new BigInteger(parts[1]) : BigInteger.ZERO,
        parts.length > 2 ? new BigInteger(parts[2]) : BigInteger.ZERO);
  }

  @Override
  public int compareTo(VersionNumber other) {
    return ORDER.compare(this, other);
  }
}
