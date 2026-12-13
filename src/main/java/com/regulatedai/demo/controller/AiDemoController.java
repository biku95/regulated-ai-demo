package com.regulatedai.demo.controller;

import com.regulatedai.demo.advisor.PiiRedactionAdvisor;
import com.regulatedai.demo.model.ClaimDecision;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/ai")
public class AiDemoController {

    private final ChatClient naiveClient;
    private final ChatClient prodClient;
    private final Validator validator;

    public AiDemoController(ChatClient.Builder builder,
                            PiiRedactionAdvisor piiAdvisor,
                            Validator validator) {
        // Clone cleanly so advisors on prodClient don't leak into naiveClient
        this.naiveClient = builder.clone().build();
        this.prodClient = builder.clone()
                .defaultAdvisors(piiAdvisor, new SimpleLoggerAdvisor())
                .build();
        this.validator = validator;
    }

    // Naive tutorial pattern: raw PII leaves your JVM, unstructured String output
    @PostMapping("/naive")
    public String naive(@RequestBody String claimText) {
        return naiveClient.prompt()
                .user(claimText)
                .call()
                .content();
    }

    // Production baseline: PII scrubbed first, typed JSON contract + validation gate
    @PostMapping("/production")
    public ClaimDecision production(@RequestBody String claimText) {
        ClaimDecision decision = prodClient.prompt()
                .system("""
                        You are a healthcare claims triage assistant.
                        Evaluate the claim and return status as strictly one of:
                        APPROVE, DENY, or MANUAL_REVIEW.
                        Flag requiresComplianceAudit as true if sensitive identifiers were redacted
                        or if the claim amount exceeds $10,000.
                        """)
                .user(claimText)
                .call()
                .entity(ClaimDecision.class);

        if (decision == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "LLM returned empty response");
        }

        var violations = validator.validate(decision);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("LLM violated ClaimDecision contract", violations);
        }
        return decision;
    }
}
