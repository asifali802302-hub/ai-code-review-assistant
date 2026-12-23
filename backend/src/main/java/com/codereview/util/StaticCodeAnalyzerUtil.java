package com.codereview.util;

import com.codereview.dto.ComplexityMetricsDto;
import com.codereview.dto.FindingDto;
import com.codereview.entity.AnalyzerType;
import com.codereview.entity.Severity;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.stmt.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class StaticCodeAnalyzerUtil {

    public record StaticAnalysisResult(
            ComplexityMetricsDto metrics,
            List<FindingDto> findings,
            List<String> classNames,
            List<String> methodNames
    ) {}

    public static StaticAnalysisResult analyze(Map<String, String> files, String defaultLang) {
        List<FindingDto> findings = new ArrayList<>();
        List<String> classNames = new ArrayList<>();
        List<String> methodNames = new ArrayList<>();

        int totalClasses = 0;
        int totalMethods = 0;
        int totalComplexity = 0;
        int totalLoc = 0;
        int totalMethodLines = 0;

        for (Map.Entry<String, String> entry : files.entrySet()) {
            String fileName = entry.getKey();
            String code = entry.getValue() != null ? entry.getValue() : "";
            String[] lines = code.split("\\r?\\n");
            totalLoc += lines.length;

            String lang = fileName.endsWith(".java") ? "java" : defaultLang;
            if ("java".equalsIgnoreCase(lang) || fileName.endsWith(".java")) {
                JavaAstCounts counts = analyzeJavaFile(fileName, code, lines, findings, classNames, methodNames);
                totalClasses += counts.classes;
                totalMethods += counts.methods;
                totalComplexity += counts.complexity;
                totalMethodLines += counts.methodLines;
            } else {
                analyzeGenericFile(fileName, lines, findings);
                totalClasses += 1;
                totalMethods += Math.max(1, countGenericFunctions(code));
                totalComplexity += Math.max(1, countGenericBranches(code));
                totalMethodLines += Math.max(1, lines.length / 2);
            }

            // Common line-level security & hygiene checks across all languages
            runLineChecks(fileName, lines, lang, findings);
        }

        double avgMethodLen = totalMethods > 0
                ? Math.round(((double) totalMethodLines / totalMethods) * 10.0) / 10.0
                : linesAvgFallback(totalLoc);

        int finalComplexity = Math.max(1, totalComplexity);
        double rawMi = 100.0
                - Math.min(45.0, finalComplexity * 1.6)
                - Math.min(25.0, (totalLoc / 25.0))
                - Math.min(20.0, findings.size() * 2.2);
        double maintainabilityIndex = Math.max(15.0, Math.min(99.0, Math.round(rawMi * 10.0) / 10.0));

        ComplexityMetricsDto metrics = ComplexityMetricsDto.builder()
                .classCount(totalClasses)
                .methodCount(totalMethods)
                .cyclomaticComplexity(finalComplexity)
                .linesOfCode(totalLoc)
                .avgMethodLength(avgMethodLen)
                .maintainabilityIndex(maintainabilityIndex)
                .build();

        return new StaticAnalysisResult(metrics, findings, classNames, methodNames);
    }

    private record JavaAstCounts(int classes, int methods, int complexity, int methodLines) {}

    private static JavaAstCounts analyzeJavaFile(
            String fileName,
            String code,
            String[] lines,
            List<FindingDto> findings,
            List<String> classNames,
            List<String> methodNames
    ) {
        int classes = 0;
        int methods = 0;
        int complexity = 0;
        int methodLines = 0;

        try {
            CompilationUnit cu = StaticJavaParser.parse(code);

            // Checkstyle: Wildcard imports
            for (ImportDeclaration imp : cu.getImports()) {
                if (imp.isAsterisk()) {
                    int line = imp.getBegin().map(p -> p.line).orElse(1);
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.CHECKSTYLE)
                            .severity(Severity.LOW)
                            .fileName(fileName)
                            .lineNumber(line)
                            .issue("Avoid wildcard import: " + imp.getNameAsString() + ".*")
                            .explanation("Wildcard imports pollute the class namespace and may introduce naming collisions.")
                            .suggestion("Replace wildcard import with explicit class imports.")
                            .build());
                }
            }

            // Class analysis
            for (ClassOrInterfaceDeclaration cls : cu.findAll(ClassOrInterfaceDeclaration.class)) {
                classes++;
                String clsName = cls.getNameAsString();
                classNames.add(clsName);
                int clsLine = cls.getBegin().map(p -> p.line).orElse(1);

                if (!Character.isUpperCase(clsName.charAt(0))) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.CHECKSTYLE)
                            .severity(Severity.MEDIUM)
                            .fileName(fileName)
                            .lineNumber(clsLine)
                            .issue("Class name '" + clsName + "' violates PascalCase convention")
                            .explanation("Java naming conventions require class identifiers to begin with an uppercase letter.")
                            .suggestion("Rename class to '" + Character.toUpperCase(clsName.charAt(0)) + clsName.substring(1) + "'.")
                            .build());
                }

                if (cls.isPublic() && cls.getJavadocComment().isEmpty()) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.CHECKSTYLE)
                            .severity(Severity.INFO)
                            .fileName(fileName)
                            .lineNumber(clsLine)
                            .issue("Public class '" + clsName + "' is missing Javadoc")
                            .explanation("Public API classes should include clear Javadoc summarizing responsibilities.")
                            .suggestion("Add /** ... */ Javadoc above class " + clsName + ".")
                            .build());
                }
            }

            // Method analysis
            for (MethodDeclaration m : cu.findAll(MethodDeclaration.class)) {
                methods++;
                String mName = m.getNameAsString();
                methodNames.add(mName);
                int startLine = m.getBegin().map(p -> p.line).orElse(1);
                int endLine = m.getEnd().map(p -> p.line).orElse(startLine);
                int len = Math.max(1, endLine - startLine + 1);
                methodLines += len;

                int cc = 1
                        + m.findAll(IfStmt.class).size()
                        + m.findAll(ForStmt.class).size()
                        + m.findAll(ForEachStmt.class).size()
                        + m.findAll(WhileStmt.class).size()
                        + m.findAll(DoStmt.class).size()
                        + m.findAll(CatchClause.class).size()
                        + m.findAll(ConditionalExpr.class).size()
                        + (int) m.findAll(BinaryExpr.class).stream()
                                .filter(b -> b.getOperator() == BinaryExpr.Operator.AND || b.getOperator() == BinaryExpr.Operator.OR)
                                .count();
                complexity += cc;

                if (Character.isUpperCase(mName.charAt(0))) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.CHECKSTYLE)
                            .severity(Severity.LOW)
                            .fileName(fileName)
                            .lineNumber(startLine)
                            .issue("Method '" + mName + "' should use camelCase")
                            .explanation("Method names in Java must start with a lowercase letter.")
                            .suggestion("Rename to '" + Character.toLowerCase(mName.charAt(0)) + mName.substring(1) + "'.")
                            .build());
                }

                if (len > 30) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.PMD)
                            .severity(Severity.MEDIUM)
                            .fileName(fileName)
                            .lineNumber(startLine)
                            .issue("Long method '" + mName + "' (" + len + " lines)")
                            .explanation("Methods exceeding 30 lines increase cognitive load and reduce testability.")
                            .suggestion("Decompose '" + mName + "' into smaller, single-responsibility helper methods.")
                            .build());
                }

                if (cc > 8) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.PMD)
                            .severity(Severity.HIGH)
                            .fileName(fileName)
                            .lineNumber(startLine)
                            .issue("High Cyclomatic Complexity (" + cc + ") in method '" + mName + "'")
                            .explanation("High branching complexity increases defect likelihood and makes unit testing brittle.")
                            .suggestion("Simplify nested conditionals using early returns or Strategy/Guard patterns.")
                            .build());
                }
            }

            // PMD: Empty Catch Blocks
            for (CatchClause c : cu.findAll(CatchClause.class)) {
                if (c.getBody().isEmpty()) {
                    int line = c.getBegin().map(p -> p.line).orElse(1);
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.PMD)
                            .severity(Severity.HIGH)
                            .fileName(fileName)
                            .lineNumber(line)
                            .issue("Empty catch block swallows exception silently")
                            .explanation("Ignoring exceptions hides runtime failures and makes root-cause debugging very difficult.")
                            .suggestion("Log the exception with SLF4J or rethrow a domain-specific exception.")
                            .build());
                }
            }

        } catch (Exception parseError) {
            findings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.SPOTBUGS)
                    .severity(Severity.CRITICAL)
                    .fileName(fileName)
                    .lineNumber(1)
                    .issue("Java Syntax / Compilation Error detected")
                    .explanation("Parser encountered invalid Java syntax: " + parseError.getMessage().split("\\r?\\n")[0])
                    .suggestion("Verify matching braces, semicolons, and valid Java class/method declarations.")
                    .build());
            classes = Math.max(1, countMatches(code, "\\bclass\\s+\\w+"));
            methods = Math.max(1, lines.length / 10);
            complexity = Math.max(1, countGenericBranches(code));
            methodLines = Math.max(1, lines.length / 2);
        }

        return new JavaAstCounts(classes, methods, complexity, methodLines);
    }

    private static void analyzeGenericFile(String fileName, String[] lines, List<FindingDto> findings) {
        if (lines.length > 150) {
            findings.add(FindingDto.builder()
                    .analyzer(AnalyzerType.PMD)
                    .severity(Severity.LOW)
                    .fileName(fileName)
                    .lineNumber(1)
                    .issue("Large source module (" + lines.length + " lines)")
                    .explanation("Splitting modules keeps components focused and maintainable.")
                    .suggestion("Extract cohesive helpers into dedicated submodules.")
                    .build());
        }
    }

    private static void runLineChecks(String fileName, String[] lines, String lang, List<FindingDto> findings) {
        Pattern secretPattern = Pattern.compile("(password|secret|api_key|apikey|token)\\s*=\\s*\"[^\"]+\"", Pattern.CASE_INSENSITIVE);
        Pattern sqlConcatPattern = Pattern.compile("\"(SELECT|INSERT|UPDATE|DELETE)\\s+[^\"]*\"\\s*\\+", Pattern.CASE_INSENSITIVE);
        Pattern stringEqPattern = Pattern.compile("\\b\\w+\\s*==\\s*\"[^\"]*\"|\"[^\"]*\"\\s*==\\s*\\w+");

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int lineNum = i + 1;

            if (line.length() > 120) {
                findings.add(FindingDto.builder()
                        .analyzer(AnalyzerType.CHECKSTYLE)
                        .severity(Severity.LOW)
                        .fileName(fileName)
                        .lineNumber(lineNum)
                        .issue("Line exceeds 120 characters (" + line.length() + " chars)")
                        .explanation("Long lines reduce side-by-side diff readability during code reviews.")
                        .suggestion("Wrap expression across lines to comply with 120-character line width.")
                        .build());
            }

            if (secretPattern.matcher(line).find()) {
                findings.add(FindingDto.builder()
                        .analyzer(AnalyzerType.SPOTBUGS)
                        .severity(Severity.CRITICAL)
                        .fileName(fileName)
                        .lineNumber(lineNum)
                        .issue("Hardcoded credential or secret literal detected")
                        .explanation("Hardcoding passwords or API tokens exposes sensitive credentials in source control.")
                        .suggestion("Move secrets to environment variables (@Value or System.getenv).")
                        .build());
            }

            if (sqlConcatPattern.matcher(line).find()) {
                findings.add(FindingDto.builder()
                        .analyzer(AnalyzerType.SPOTBUGS)
                        .severity(Severity.CRITICAL)
                        .fileName(fileName)
                        .lineNumber(lineNum)
                        .issue("Potential SQL Injection via string concatenation")
                        .explanation("Concatenating unescaped input into SQL statements enables SQL injection attacks.")
                        .suggestion("Use PreparedStatement parameter placeholders (?) or Spring Data JPA bound queries.")
                        .build());
            }

            if ("java".equalsIgnoreCase(lang)) {
                if (line.contains("System.out.print")) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.PMD)
                            .severity(Severity.LOW)
                            .fileName(fileName)
                            .lineNumber(lineNum)
                            .issue("Direct System.out.println usage found")
                            .explanation("Console output bypasses structured logging levels, rotation, and monitoring.")
                            .suggestion("Use an SLF4J Logger (log.info / log.debug) instead of System.out.")
                            .build());
                }

                if (stringEqPattern.matcher(line).find()) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.SPOTBUGS)
                            .severity(Severity.HIGH)
                            .fileName(fileName)
                            .lineNumber(lineNum)
                            .issue("String comparison using '==' instead of .equals()")
                            .explanation("In Java, '==' compares object references rather than string character contents.")
                            .suggestion("Use Objects.equals(str1, str2) or \"literal\".equals(variable) for null-safe comparison.")
                            .build());
                }

                if (line.contains("printStackTrace()")) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.PMD)
                            .severity(Severity.MEDIUM)
                            .fileName(fileName)
                            .lineNumber(lineNum)
                            .issue("Avoid e.printStackTrace() in production code")
                            .explanation("printStackTrace writes raw traces to stderr without contextual metadata.")
                            .suggestion("Log errors via log.error(\"Context message\", e).")
                            .build());
                }
            } else {
                if (line.contains("eval(")) {
                    findings.add(FindingDto.builder()
                            .analyzer(AnalyzerType.SPOTBUGS)
                            .severity(Severity.CRITICAL)
                            .fileName(fileName)
                            .lineNumber(lineNum)
                            .issue("Unsafe eval() execution detected")
                            .explanation("Dynamic code evaluation introduces arbitrary code execution vulnerabilities.")
                            .suggestion("Replace eval() with safe JSON parsing or deterministic dispatch tables.")
                            .build());
                }
            }
        }
    }

    private static int countGenericFunctions(String code) {
        return countMatches(code, "\\b(def|function)\\s+\\w+");
    }

    private static int countGenericBranches(String code) {
        return 1 + countMatches(code, "\\b(if|elif|else if|for|while|catch)\\b");
    }

    private static int countMatches(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    private static double linesAvgFallback(int loc) {
        return Math.min(20.0, Math.max(1.0, Math.round((loc / 2.0) * 10.0) / 10.0));
    }
}
