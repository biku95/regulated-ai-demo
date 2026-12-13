package com.regulatedai.demo.advisor;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PiiRedactionAdvisor implements CallAdvisor {

    private static final Pattern SSN = Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b");
    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]*?){13,16}\\b");
    private static final Pattern EMAIL = Pattern.compile("[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}");

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        Prompt sanitizedPrompt = request.prompt().augmentUserMessage(userMsg ->
                userMsg.mutate()
                       .text(redact(userMsg.getText()))
                       .build()
        );

        ChatClientRequest sanitizedRequest = request.mutate()
                .prompt(sanitizedPrompt)
                .build();

        return chain.nextCall(sanitizedRequest);
    }

    private String redact(String input) {
        if (input == null) {
            return "";
        }
        String clean = SSN.matcher(input).replaceAll("[SSN_REDACTED]");
        clean = CARD.matcher(clean).replaceAll("[CARD_REDACTED]");
        return EMAIL.matcher(clean).replaceAll("[EMAIL_REDACTED]");
    }

    @Override
    public String getName() {
        return "PiiRedactionAdvisor";
    }

    @Override
    public int getOrder() {
        // Must execute BEFORE SimpleLoggerAdvisor and the external LLM call
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
