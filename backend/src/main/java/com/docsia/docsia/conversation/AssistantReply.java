package com.docsia.docsia.conversation;

public record AssistantReply(
    String content,
    String sourcesJson,
    String technologySlug,
    String version,
    boolean answered,
    int latencyMs) {}
