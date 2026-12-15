package com.docsia.docsia.conversation;

import java.util.UUID;

/** Portée mémorisée d'une conversation (null = Auto / dernière stable). */
public record ConversationState(UUID id, String technologySlug, String version) {}
