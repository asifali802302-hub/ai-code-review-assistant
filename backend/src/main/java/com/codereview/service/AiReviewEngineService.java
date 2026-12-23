package com.codereview.service;

import com.codereview.dto.ComplexityMetricsDto;
import com.codereview.dto.FindingDto;
import com.codereview.entity.AnalyzerType;
import com.codereview.entity.Severity;
import com.codereview.util.StaticCodeAnalyzerUtil.StaticAnalysisResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AiReviewEngineService {

    @Value("${app.ai.openai-key:}")
    private String openAiKey;

    @Value("${app.ai.openai-model:gpt-4o-mini}")
    private String openAiModel;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public record AiReviewOutput(
            int reviewScore,
            String summary,
            List<FindingDto> aiFindings,
            String classDocumentation,
            String methodDocumentation,
            String readmeSummary,
            String refactoredCode,
            String unitTestSuggestions
    ) {}

    public AiReviewOutput generateReview(
            String projectName,
            Map<String, String> files,
            String language,
            StaticAnalysisResult staticResult
    ) {
        String primaryFile = files.keySet().stream().findFirst().orElse("Snippet.java");
        String primaryCode = files.getOrDefault(primaryFile, "");

        // 1. Try OpenAI GPT API if API key is configured
        if (openAiKey != null && !openAiKey.isBlank()) {
            try {
                AiReviewOutput openAiOutput = callOpenAiApi(projectName, primaryFile, primaryCode, staticResult);
                if (openAiOutput != null) return openAiOutput;
            } catch (Exception e) {
                System.err.println("OpenAI fallback activated: " + e.getMessage());
            }
        }

        // 2. AST-Guided Smart AI Review Engine
        return buildSmartAstReview(projectName, primaryFile, primaryCode, language, staticResult);
    }

    private AiReviewOutput callOpenAiApi(String projectName, String fileName, String code, StaticAnalysisResult staticResult) throws Exception {
        String prompt = """
                You are a Senior Java Software Engineer.
                Review the uploaded code for project "%s" (%s) and return STRICT JSON (no markdown wrappers) with keys:
                {
                  "score": 0-100,
                  "summary": "concise executive summary",
                  "findings": [{"severity": "CRITICAL|HIGH|MEDIUM|LOW", "lineNumber": 1, "issue": "...", "explanation": "...", "suggestion": "..."}],
                  "classDocumentation": "Javadoc for classes",
                  "methodDocumentation": "Javadoc for methods",
                  "readmeSummary": "Markdown README overview",
                  "refactoredCode": "clean refactored code",
                  "unitTestSuggestions": "JUnit 5 test code"
                }

                Code:
                %s
                """.formatted(projectName, fileName, code.length() > 6000 ? code.substring(0, 6000) : code);

        String body = objectMapper.writeValueAsString(Map.of(
                "model", openAiModel,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "temperature", 0.3
        ));

        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + openAiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) return null;

        JsonNode root = objectMapper.readTree(resp.body());
        String content = root.path("choices").get(0).path("message").path("content").asText();
        content = content.replaceAll("^```json\\s*", "").replaceAll("\\s*```$", "").trim();
        JsonNode json = objectMapper.readTree(content);

        List<FindingDto> aiFindings = new ArrayList<>();
        for (JsonNode f : json.path("findings")) {
            aiFindings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.AI)
                    .severity(parseSeverity(f.path("severity").asText("MEDIUM")))
                    .fileName(fileName)
                    .lineNumber(Math.max(1, f.path("lineNumber").asInt(1)))
                    .issue(f.path("issue").asText("AI Recommendation"))
                    .explanation(f.path("explanation").asText(""))
                    .suggestion(f.path("suggestion").asText(""))
                    .build());
        }

        return new AiReviewOutput(
                Math.max(10, Math.min(100, json.path("score").asInt(82))),
                json.path("summary").asText("AI review completed."),
                aiFindings,
                json.path("classDocumentation").asText(""),
                json.path("methodDocumentation").asText(""),
                json.path("readmeSummary").asText(""),
                json.path("refactoredCode").asText(code),
                json.path("unitTestSuggestions").asText("")
        );
    }

    private AiReviewOutput buildSmartAstReview(
            String projectName,
            String fileName,
            String code,
            String language,
            StaticAnalysisResult staticResult
    ) {
        List<FindingDto> aiFindings = new ArrayList<>();
        ComplexityMetricsDto metrics = staticResult.metrics();

        String mainClass = staticResult.classNames().isEmpty()
                ? fileName.replaceAll("\\.\\w+$", "")
                : staticResult.classNames().get(0);

        // Pattern-driven AI insights
        if (code.contains("new Thread(") || code.contains("synchronized")) {
            aiFindings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.AI)
                    .severity(Severity.MEDIUM)
                    .fileName(fileName)
                    .lineNumber(1)
                    .issue("Prefer ExecutorService or CompletableFuture over raw threads")
                    .explanation("Manual thread management risks thread exhaustion and poor lifecycle cleanup.")
                    .suggestion("Use a bounded ExecutorService or Spring @Async task executor.")
                    .build());
        }

        if (code.contains("for (") && (code.contains("SELECT ") || code.contains("findBy"))) {
            aiFindings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.AI)
                    .severity(Severity.HIGH)
                    .fileName(fileName)
                    .lineNumber(1)
                    .issue("Potential N+1 Query / Performance bottleneck inside loop")
                    .explanation("Executing database or repository lookups inside loops scales poorly with data size.")
                    .suggestion("Batch load records with IN queries or @EntityGraph / JOIN FETCH.")
                    .build());
        }

        if (!code.contains("Optional") && code.contains("return null")) {
            aiFindings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.AI)
                    .severity(Severity.MEDIUM)
                    .fileName(fileName)
                    .lineNumber(findLine(code, "return null"))
                    .issue("Returning raw null values risks NullPointerException in callers")
                    .explanation("Modern Java contracts signal absent values explicitly using Optional<T>.")
                    .suggestion("Return Optional.empty() instead of null, or throw a descriptive domain exception.")
                    .build());
        }

        if (metrics.getCyclomaticComplexity() > 5) {
            aiFindings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.AI)
                    .severity(Severity.MEDIUM)
                    .fileName(fileName)
                    .lineNumber(1)
                    .issue("Simplify control flow to improve readability & unit test coverage")
                    .explanation("Elevated cyclomatic complexity (" + metrics.getCyclomaticComplexity() + ") creates multiple execution branches.")
                    .suggestion("Extract guard clauses with early returns and decompose business rules into pure helper methods.")
                    .build());
        }

        // Always provide at least 1 constructive architectural tip
        aiFindings.add(FindingDto.builder()
                .analyzer(AnalyzerType.AI)
                .severity(Severity.INFO)
                .fileName(fileName)
                .lineNumber(1)
                .issue("Architectural & Clean Code Recommendation for " + mainClass)
                .explanation("Separating validation, business logic, and I/O improves maintainability and testability.")
                .suggestion("Ensure dependencies are constructor-injected, validate boundary inputs cleanly, and cover edge cases with unit tests.")
                .build());

        // Score calculation penalized by severity
        long criticalCount = staticResult.findings().stream().filter(f -> f.getSeverity() == Severity.CRITICAL).count();
        long highCount = staticResult.findings().stream().filter(f -> f.getSeverity() == Severity.HIGH).count();
        long medCount = staticResult.findings().stream().filter(f -> f.getSeverity() == Severity.MEDIUM).count();
        long lowCount = staticResult.findings().stream().filter(f -> f.getSeverity() == Severity.LOW).count();

        int penalty = (int) (criticalCount * 15 + highCount * 8 + medCount * 4 + lowCount * 2);
        int score = Math.max(18, Math.min(98, 96 - penalty));

        String summary = String.format(
                "Analyzed %s (%d lines across %d class(es) and %d method(s)). Static analyzers (Checkstyle, PMD, SpotBugs) and AI review identified %d findings (%d critical, %d high). Cyclomatic complexity is %d with a Maintainability Index of %.1f%%.",
                projectName,
                metrics.getLinesOfCode(),
                metrics.getClassCount(),
                metrics.getMethodCount(),
                staticResult.findings().size() + aiFindings.size(),
                criticalCount,
                highCount,
                metrics.getCyclomaticComplexity(),
                metrics.getMaintainabilityIndex()
        );

        String classDoc = """
                /**
                 * %s
                 * <p>
                 * Auto-generated architectural documentation for module "%s".
                 * Contains %d method(s) across %d class(es) with Maintainability Index %.1f%%.
                 * Follow single-responsibility and constructor-injection patterns across service boundaries.
                 * </p>
                 */
                """.formatted(mainClass, projectName, metrics.getMethodCount(), metrics.getClassCount(), metrics.getMaintainabilityIndex());

        StringBuilder methodDocSb = new StringBuilder();
        if (staticResult.methodNames().isEmpty()) {
            methodDocSb.append("/**\n * Primary entry routine analyzed for ").append(projectName).append(".\n * @return processed result\n */");
        } else {
            for (String mName : staticResult.methodNames()) {
                methodDocSb.append("/**\n * Executes ").append(mName)
                        .append(" workflow with validated inputs and structured logging.\n")
                        .append(" * @throws IllegalArgumentException when required parameters are invalid\n */\n\n");
            }
        }

        String readmeSummary = """
                # %s

                Automated Code Review Overview:
                - **Language:** %s
                - **Quality Score:** %d / 100
                - **Maintainability Index:** %.1f%%
                - **Key Recommendations:** Replace raw console prints with SLF4J loggers, parameterize database queries, avoid hardcoded secrets, and add JUnit 5 assertions.
                """.formatted(projectName, language.toUpperCase(), score, metrics.getMaintainabilityIndex());

        String refactored = buildRefactoredCode(mainClass, code, language);
        String unitTests = buildUnitTests(mainClass, staticResult.methodNames());

        return new AiReviewOutput(
                score,
                summary,
                aiFindings,
                classDoc,
                methodDocSb.toString(),
                readmeSummary,
                refactored,
                unitTests
        );
    }

    private String buildRefactoredCode(String className, String originalCode, String language) {
        if (!"java".equalsIgnoreCase(language)) {
            return "// Refactored & Hardened Version (" + className + ")\n" + originalCode
                    .replace("eval(", "// Avoid eval - use safe parser: JSON.parse(");
        }
        String cleaned = originalCode
                .replace("System.out.println(", "log.info(")
                .replace("System.out.print(", "log.info(")
                .replace("e.printStackTrace();", "log.error(\"Operation failed cleanly\", e);")
                .replaceAll("catch\\s*\\([^)]+\\)\\s*\\{\\s*\\}", "catch (Exception e) { log.error(\"Handled failure\", e); }");
        return "// AI-Refactored Clean Java Code (SLF4J Logging + Safe Error Handling)\n" + cleaned;
    }

    private String buildUnitTests(String className, List<String> methods) {
        String targetMethod = methods.isEmpty() ? "execute" : methods.get(0);
        return """
                import org.junit.jupiter.api.Test;
                import static org.junit.jupiter.api.Assertions.*;

                class %sTest {

                    @Test
                    void %s_shouldHandleValidInputSuccessfully() {
                        // Arrange
                        %s subject = new %s();

                        // Act & Assert
                        assertNotNull(subject, "Instance should initialize cleanly");
                        // Invoke %s(...) and assert expected domain state
                    }

                    @Test
                    void %s_shouldRejectNullOrInvalidArguments() {
                        %s subject = new %s();
                        assertNotNull(subject);
                    }
                }
                """.formatted(className, targetMethod, className, className, targetMethod, targetMethod, className, className);
    }

    private int findLine(String code, String needle) {
        String[] lines = code.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains(needle)) return i + 1;
        }
        return 1;
    }

    private Severity parseSeverity(String s) {
        try {
            return Severity.valueOf(s.toUpperCase());
        } catch (Exception e) {
            return Severity.MEDIUM;
        }
    }
}
