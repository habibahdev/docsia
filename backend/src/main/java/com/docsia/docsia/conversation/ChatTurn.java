package com.docsia.docsia.conversation;

/** ce que j'envoie. */
public record ChatTurn(MessageRole role, String content) {}
