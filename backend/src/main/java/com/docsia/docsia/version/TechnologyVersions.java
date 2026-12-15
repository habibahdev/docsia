package com.docsia.docsia.version;

import java.util.List;

public record TechnologyVersions(
    String technology, String latestStable, List<VersionSummary> versions) {}
