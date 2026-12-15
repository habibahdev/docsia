package com.docsia.docsia.version;

/** latestStableVersion vaut null tant qu'aucune version n'est prête. */
public record TechnologySummary(String slug, String name, String latestStableVersion) {}
