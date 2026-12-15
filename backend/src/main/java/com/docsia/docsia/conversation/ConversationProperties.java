package com.docsia.docsia.conversation;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "docsia.conversation")
public record ConversationProperties(
    @DefaultValue("30") @Min(1) int retentionDays,
    @DefaultValue("10") @Min(1) int windowSize,
    @DefaultValue("12") @Min(1) int summaryThreshold) {}
