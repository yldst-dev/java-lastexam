package app.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 간단한 .env 로더 (KEY=VALUE 형태, #으로 시작하면 주석).
 */
public final class EnvLoader {
    private EnvLoader() {}

    public static String loadOrCreateTemplate(String key, Path envPath) {
        Map<String, String> fileEnv = loadFromFile(envPath);
        if (fileEnv.containsKey(key)) {
            return fileEnv.get(key);
        }
        if (!Files.exists(envPath)) {
            createTemplate(envPath, key);
        }
        return System.getenv(key);
    }

    private static Map<String, String> loadFromFile(Path path) {
        Map<String, String> map = new HashMap<>();
        if (!Files.exists(path)) return map;
        try {
            for (String line : Files.readAllLines(path)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int eq = trimmed.indexOf('=');
                if (eq < 1) continue;
                String k = trimmed.substring(0, eq).trim();
                String v = trimmed.substring(eq + 1).trim();
                // 따옴표 감싸기 제거
                if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                    v = v.substring(1, v.length() - 1);
                }
                map.put(k, v);
            }
        } catch (IOException ignored) { }
        return map;
    }

    private static void createTemplate(Path envPath, String key) {
        List<String> template = List.of(
                "# Groq API key를 여기에 입력하세요.",
                key + "=YOUR_GROQ_KEY_HERE"
        );
        try {
            Files.write(envPath, template);
        } catch (IOException ignored) { }
    }
}
