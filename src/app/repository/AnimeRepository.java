package app.repository;

import app.model.Anime;
import app.util.CsvParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class AnimeRepository {
    private AnimeRepository() {}

    public static List<Anime> load(Path csvPath) throws IOException {
        List<Anime> list = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(csvPath)) {
            String header = br.readLine(); // 헤더 제거
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] cols = CsvParser.splitCsvLine(line);
                Anime a = new Anime(
                        parseIntSafe(cols, 0),
                        getOrDefault(cols, 1, "제목 없음"),
                        getOrDefault(cols, 4, "정보 없음"),
                        parseIntSafe(cols, 5),
                        parseIntSafe(cols, 9),
                        getOrDefault(cols, 11, "정보 없음"),
                        parseDoubleSafe(cols, 18),
                        parseIntFromHash(cols, 19),
                        parseIntFromHash(cols, 20),
                        parseIntWithComma(cols, 21),
                        parseIntWithComma(cols, 22)
                );
                list.add(a);
            }
        }
        return list;
    }

    private static String getOrDefault(String[] cols, int idx, String defaultVal) {
        if (idx >= cols.length) return defaultVal;
        String v = cols[idx].trim();
        if (v.isEmpty()) return defaultVal;
        if (v.startsWith("\"") && v.endsWith("\"")) {
            v = v.substring(1, v.length() - 1);
        }
        return v;
    }

    private static int parseIntSafe(String[] cols, int idx) {
        try {
            String v = getOrDefault(cols, idx, "");
            if (v.isEmpty()) return -1;
            if (v.contains(".")) {
                double d = Double.parseDouble(v);
                return (int) Math.round(d);
            }
            return Integer.parseInt(v);
        } catch (Exception e) {
            return -1;
        }
    }

    private static double parseDoubleSafe(String[] cols, int idx) {
        try {
            String v = getOrDefault(cols, idx, "");
            if (v.isEmpty()) return -1;
            return Double.parseDouble(v);
        } catch (Exception e) {
            return -1;
        }
    }

    private static int parseIntFromHash(String[] cols, int idx) {
        String raw = getOrDefault(cols, idx, "");
        raw = raw.replace("#", "").trim();
        return parseIntSafe(new String[]{raw}, 0);
    }

    private static int parseIntWithComma(String[] cols, int idx) {
        String raw = getOrDefault(cols, idx, "");
        raw = raw.replace(",", "").trim();
        return parseIntSafe(new String[]{raw}, 0);
    }
}
