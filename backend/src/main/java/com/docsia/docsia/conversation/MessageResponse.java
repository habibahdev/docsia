package com.docsia.docsia.conversation;

import com.fasterxml.jackson.annotation.JsonRawValue;

import java.time.Instant;
import java.util.UUID;

/** Message exposé par l'API ; sources est du JSON déjà sérialisé par le backend. */
public record MessageResponse(
        UUID id,
        MessageRole role,
        String content,
        @JsonRawValue String sources,
        Boolean answered,
        Instant createdAt
) {

    static MessageResponse from(MessageView view) {
        return new MessageResponse(
                view.id(), view.role(), view.content(), view.sources(), view.answered(), view.createdAt()
        );
    }
}
