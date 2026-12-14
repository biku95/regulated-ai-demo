# Regulated AI Demo — Spring Boot 4 + Spring AI 2 (Google Gemini)

Production baseline patterns for shipping LLM workflows inside regulated Java and Spring Boot backends (fintech, healthcare, and enterprise systems).

> **Companion repository for [Regulated AI Engineering](https://www.youtube.com/@RegulatedAIEngineering) — Episode 1:**  
> *Spring AI in Production: 5 Things That Break After the Demo*  
> 📺 **Watch the full architecture walkthrough:** [Spring AI Prod demo](https://youtu.be/bwJERUZv-MU)

---

## Why This Repo Exists

Most Spring AI quickstarts end at `chatClient.prompt().user(input).call().content()`. That works on `localhost`, and fails HIPAA, SOC2, or PCI-DSS security review on day one.

This repository contrasts the standard tutorial pattern (`/api/ai/naive`) against a production baseline (`/api/ai/production`) that enforces data redaction, schema validation, client isolation, and token observability before an LLM response ever touches downstream systems.

| Production Failure Mode | Pattern Demonstrated | Location |
|---|---|---|
| **#1: PII / PHI Leakage** | `PiiRedactionAdvisor` (`CallAdvisor` at `Ordered.HIGHEST_PRECEDENCE`) strips SSNs, card numbers, and emails before logging or outbound API calls. | `advisor/PiiRedactionAdvisor.java` |
| **#2: Shared Builder Mutation** | `ChatClient.Builder.clone()` prevents compliance advisors from silently leaking across clients. | `controller/AiDemoController.java` |
| **#3: Broken JSON / Hallucinated Enums** | Typed Java `record` (`ClaimDecision`) via `.entity(...)` paired with a strict Jakarta `Validator` gate. | `model/ClaimDecision.java` |
| **#4: Rate Limits & Thread Starvation** | Covered in the Episode 1 architecture diagram (Resilience4j Circuit Breaker + TimeLimiter + fallback). | Video Walkthrough |
| **#5: Compliance Black Box** | Spring Boot Actuator + Micrometer `gen_ai.*` token and latency metrics out of the box. | `application.yml` |

---

## Tech Stack

- **Java:** 21 LTS
- **Framework:** Spring Boot `4.0.8`
- **AI Abstraction:** Spring AI `2.0.1` (`CallAdvisor` GA API)
- **Default LLM Provider:** Google Gemini (`gemini-2.5-flash` via `spring-ai-starter-model-google-genai`)
- **Validation & Observability:** Jakarta Bean Validation + Spring Boot Actuator / Micrometer

---

## Prerequisites

- **JDK 21** installed and set as `JAVA_HOME` (verify with `mvn -v` — Maven uses `JAVA_HOME`, not `PATH`)
- **Maven 3.8+**
- **Google Gemini API Key** (free tier available via [Google AI Studio](https://aistudio.google.com/))

---

## Quickstart (Windows PowerShell)

### 1. Clone the Repository
```powershell
git clone [https://github.com/biku95/regulated-ai-demo.git](https://github.com/biku95/regulated-ai-demo.git)
cd regulated-ai-demo
```

### 2. Verify JDK 21 & Set Your API Key
```powershell
mvn -v
$env:GEMINI_API_KEY="your-gemini-api-key-here"
```
*(Never commit or hardcode your API key in `application.yml`. If running from IntelliJ IDEA, add `GEMINI_API_KEY` under **Run → Edit Configurations → Environment variables**.)*

### 3. Start the Application
```powershell
mvn clean spring-boot:run
```

> **macOS / Linux equivalent:**
> ```bash
> export GEMINI_API_KEY="your-gemini-api-key-here"
> mvn clean spring-boot:run
> ```

---

## Verify Production Guardrails Locally

Open a second PowerShell window while the app runs on port `8080`.

### 1. Send a Claim Containing Synthetic PII
*Note: On Windows PowerShell, always call `curl.exe` explicitly (`curl` is aliased to `Invoke-WebRequest`).*

```powershell
curl.exe -X POST http://localhost:8080/api/ai/production -H "Content-Type: text/plain" -d "Patient John Doe (SSN: 123-45-6789, email: john.doe@example.com) submitted a $14,500 emergency surgery claim."
```

### 2. Confirm Schema-Validated JSON Response
You should receive clean JSON matching `ClaimDecision` (no markdown fences, strictly validated `status`):

```json
{
  "status": "MANUAL_REVIEW",
  "rationale": "Claim exceeds $10,000 threshold and contains redacted sensitive identifiers.",
  "requiresComplianceAudit": true
}
```

### 3. Confirm PII Redaction in Console Logs
Check the Spring Boot terminal running `mvn spring-boot:run`. Because `PiiRedactionAdvisor` runs at `Ordered.HIGHEST_PRECEDENCE` ahead of `SimpleLoggerAdvisor`, the outgoing prompt log shows:

```text
Patient John Doe (SSN: [SSN_REDACTED], email: [EMAIL_REDACTED]) submitted a $14,500 emergency surgery claim.
```

Raw sensitive identifiers never left the JVM and never leaked into application logs.

### 4. Inspect Micrometer Token & Latency Metrics
After at least one successful request, open these endpoints in your browser:

- **Token Usage:** `http://localhost:8080/actuator/metrics/gen_ai.client.token.usage`  
  *(Filter by input/output cleanly using `?tag=gen_ai.token.type:input` or `?tag=gen_ai.token.type:output`)*
- **Operation Latency:** `http://localhost:8080/actuator/metrics/gen_ai.client.operation`

---

## Swapping LLM Providers (Zero Java Code Changes)

Because this project targets Spring AI's `ChatClient` abstraction, switching from Google Gemini to Anthropic Claude requires zero Java changes:

1. Swap `spring-ai-starter-model-google-genai` for `spring-ai-starter-model-anthropic` in `pom.xml`.
2. Update `spring.ai` configuration in `src/main/resources/application.yml` with `ANTHROPIC_API_KEY`.

---

## Work With Me

Moving an LLM, RAG, or MCP prototype into a regulated Java/Spring Boot backend?

I help engineering leaders and teams in fintech and healthcare harden AI architectures before security and compliance reviews—covering PII/PHI governance, deterministic structured outputs, Resilience4j fallbacks, and auditability.

- **Book a 30-Minute Architecture & Security Audit:** Message me on [LinkedIn](https://www.linkedin.com/in/bikash-panigrahi-674332140)
- **Bi-Weekly Production AI Deep Dives:** Subscribe to [Regulated AI Engineering on YouTube](https://www.youtube.com/@RegulatedAIEngineering)

---

## Disclaimer

All SSNs, emails, and claim payloads used in this repository are synthetic test data. Regex redaction shown here is a baseline architectural pattern; production HIPAA/PCI-DSS deployments should layer deterministic regex with NER/DLP services and reversible vault tokenization (covered in Episode 2).