package com.docsia.docsia.conversation;

public record MetadataResponse(
    String sourcesJson, String technologySlug, String version, boolean answered, int latencyMs) {}
