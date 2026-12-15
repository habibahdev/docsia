package com.docsia.docsia.version;

import java.time.LocalDate;

public record VersionSummary(String version, boolean latest, boolean lts, LocalDate releasedAt) {}
