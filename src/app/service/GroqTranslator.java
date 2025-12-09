package app.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * Groq Cloud OpenAI 호환 API를 이용한 번역기.
 */
public class GroqTranslator implements Translator {
    private static final String ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";
    private final String apiKey;
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final String titlePrompt = """
            You are a professional Japanese-to-Korean translator.

            Translation rules:
            1. Do NOT transliterate romanized Japanese into Korean sounds.
            2. Reconstruct the original Japanese meaning behind the romanized title.
            3. Translate into the official or widely accepted Korean title.
            4. Output ONLY in strict JSON format with no extra text.

            JSON format:
            {
              "korean_title": ""
            }

            Example:
            Input: Sousou no Frieren
            Output:
            {
              "korean_title": "장송의 프리렌"
            }

            Now translate the following title into natural Korean and output only the JSON object.
            """;
    private final String genrePrompt = """
            You are a professional translator. Translate the following comma-separated anime genres into natural Korean.
            Keep the order, trim spaces, and output ONLY JSON.

            JSON format:
            {
              "korean_genres": ["", "", ...]
            }

            Example:
            Input: Action, Adventure, Fantasy
            Output:
            {
              "korean_genres": ["액션", "모험", "판타지"]
            }
            """;
    private final String genreKeywordPrompt = """
            You are a mapping assistant. Map the given genre keyword (any language) to one or more canonical English anime genre labels chosen ONLY from this set:
            [Action, Adventure, Fantasy, Drama, Romance, Sci-Fi, Supernatural, Horror, Comedy, Sports, Mystery, Slice of Life, Music, Mecha, Psychological, Suspense, Thriller, Award Winning, Ecchi, Boys Love, Girls Love, Gourmet].
            Return JSON only.

            JSON format:
            {
              "english_genres": ["Romance"]
            }

            Examples:
            Input: 로맨스 -> {"english_genres": ["Romance"]}
            Input: 공포 -> {"english_genres": ["Horror"]}
            Input: 일상 -> {"english_genres": ["Slice of Life"]}
            """;

    public GroqTranslator(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String translateTitle(String text) throws IOException, InterruptedException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IOException("GROQ_API_KEY가 설정되지 않았습니다.");
        }
        String payload = buildRequestBody(titlePrompt, text);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ENDPOINT))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res;
        try {
            res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (HttpTimeoutException e) {
            throw new IOException("Groq 응답 시간 초과", e);
        }
        if (res.statusCode() / 100 != 2) {
            throw new IOException("Groq API 오류: HTTP " + res.statusCode() + " - " + res.body());
        }
        return extractKoreanTitle(res.body());
    }

    @Override
    public String translateGenres(String csvGenres) throws IOException, InterruptedException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IOException("GROQ_API_KEY가 설정되지 않았습니다.");
        }
        String payload = buildRequestBody(genrePrompt, csvGenres);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ENDPOINT))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new IOException("Groq API 오류: HTTP " + res.statusCode() + " - " + res.body());
        }
        return extractKoreanGenres(res.body());
    }

    @Override
    public String translateGenreKeywordToEnglish(String keyword) throws IOException, InterruptedException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IOException("GROQ_API_KEY가 설정되지 않았습니다.");
        }
        String payload = buildRequestBody(genreKeywordPrompt, keyword);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(ENDPOINT))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new IOException("Groq API 오류: HTTP " + res.statusCode() + " - " + res.body());
        }
        return extractEnglishGenres(res.body());
    }

    private String buildRequestBody(String prompt, String userContent) {
        // 간단 문자열 조립 (외부 JSON 라이브러리 없이)
        return """
                {
                  "messages": [
                    {
                      "role": "system",
                      "content": %s
                    },
                    {
                      "role": "user",
                      "content": %s
                    }
                  ],
                  "model": "openai/gpt-oss-120b",
                  "temperature": 1,
                  "max_completion_tokens": 8192,
                  "top_p": 1,
                  "stream": false,
                  "reasoning_effort": "medium",
                  "response_format": { "type": "json_object" },
                  "stop": null,
                  "tools": []
                }
                """.formatted(quote(prompt), quote(userContent));
    }

    private String extractKoreanTitle(String json) throws IOException {
        String content = extractAssistantContent(json);
        String normalized = content.replace(" ", "")
                .replace("\n", "")
                .replace("\r", "")
                .replace("\t", "");
        String key = "\"korean_title\":\"";
        int start = normalized.indexOf(key);
        if (start < 0) throw new IOException("응답에 korean_title이 없습니다: " + json);
        int from = start + key.length();
        int end = normalized.indexOf('"', from);
        if (end < 0) throw new IOException("응답 파싱 실패: " + json);
        return normalized.substring(from, end);
    }

    private String extractKoreanGenres(String json) throws IOException {
        String content = extractAssistantContent(json);
        String normalized = content.replace(" ", "")
                .replace("\n", "")
                .replace("\r", "")
                .replace("\t", "");
        String key = "\"korean_genres\":[";
        int start = normalized.indexOf(key);
        if (start < 0) throw new IOException("응답에 korean_genres가 없습니다: " + json);
        int from = start + key.length();
        int end = normalized.indexOf(']', from);
        if (end < 0) throw new IOException("장르 파싱 실패: " + json);
        String arrayPart = normalized.substring(from, end);
        String[] parts = arrayPart.split("\",\"");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].replace("\"", "").trim();
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(p);
        }
        return sb.toString();
    }

    private String extractEnglishGenres(String json) throws IOException {
        String content = extractAssistantContent(json);
        String normalized = content.replace(" ", "")
                .replace("\n", "")
                .replace("\r", "")
                .replace("\t", "");
        String key = "\"english_genres\":[";
        int start = normalized.indexOf(key);
        if (start < 0) throw new IOException("응답에 english_genres가 없습니다: " + json);
        int from = start + key.length();
        int end = normalized.indexOf(']', from);
        if (end < 0) throw new IOException("english_genres 파싱 실패: " + json);
        String arrayPart = normalized.substring(from, end);
        String[] parts = arrayPart.split("\",\"");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].replace("\"", "").trim();
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(",");
            sb.append(p);
        }
        return sb.toString();
    }

    private String extractAssistantContent(String json) throws IOException {
        String key = "\"content\":\"";
        int start = json.indexOf(key);
        if (start < 0) throw new IOException("응답에 content 필드가 없습니다.");
        int i = start + key.length();
        StringBuilder sb = new StringBuilder();
        boolean escape = false;
        while (i < json.length()) {
            char c = json.charAt(i++);
            if (escape) {
                sb.append(c);
                escape = false;
                continue;
            }
            if (c == '\\') {
                escape = true;
                continue;
            }
            if (c == '"') break;
            sb.append(c);
        }
        return sb.toString();
    }

    private String quote(String s) {
        String escaped = s
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
        return "\"" + escaped + "\"";
    }
}
