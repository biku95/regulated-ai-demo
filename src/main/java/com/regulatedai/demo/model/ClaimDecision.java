package com.regulatedai.demo.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ClaimDecision(
        @Pattern(regexp = "APPROVE|DENY|MANUAL_REVIEW") String status,
        @NotBlank String rationale,
        boolean requiresComplianceAudit
) {}
