package com.codereview.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ZipFileExtractorUtil {

    private static final List<String> SUPPORTED_EXTENSIONS = List.of(".java", ".js", ".jsx", ".ts", ".tsx", ".py");
    private static final List<String> IGNORED_DIRS = List.of("node_modules/", "target/", "build/", ".git/", ".idea/", "dist/");

    public static Map<String, String> extractSourceFiles(MultipartFile[] files) throws IOException {
        Map<String, String> sourceMap = new LinkedHashMap<>();
        if (files == null) return sourceMap;

        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) continue;
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "Snippet.java";
            String lower = originalName.toLowerCase();

            if (lower.endsWith(".zip")) {
                extractFromZip(file, sourceMap);
            } else if (isSupportedSourceFile(lower)) {
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                sourceMap.put(originalName, content);
            }
        }
        return sourceMap;
    }

    private static void extractFromZip(MultipartFile zipFile, Map<String, String> sourceMap) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(zipFile.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;

                String name = entry.getName().replace("\\", "/");
                if (name.contains("..")) continue; // Prevent Zip Slip

                String lower = name.toLowerCase();
                if (IGNORED_DIRS.stream().anyMatch(lower::contains)) continue;
                if (!isSupportedSourceFile(lower)) continue;

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int len;
                while ((len = zis.read(buffer)) > 0) {
                    baos.write(buffer, 0, len);
                }
                sourceMap.put(name, baos.toString(StandardCharsets.UTF_8));
                if (sourceMap.size() >= 30) break; // Cap per review for stability
            }
        }
    }

    private static boolean isSupportedSourceFile(String lowerName) {
        return SUPPORTED_EXTENSIONS.stream().anyMatch(lowerName::endsWith);
    }

    public static String detectLanguage(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".py")) return "python";
        if (lower.endsWith(".ts") || lower.endsWith(".tsx")) return "typescript";
        if (lower.endsWith(".js") || lower.endsWith(".jsx")) return "javascript";
        return "java";
    }
}
