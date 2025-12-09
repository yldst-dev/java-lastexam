package app.service;

import app.model.Anime;

import java.util.*;
import java.util.stream.Collectors;

public class AnimeService {
    private final List<Anime> data;

    public AnimeService(List<Anime> data) {
        this.data = Objects.requireNonNull(data);
    }

    /** 데이터 요약 결과 */
    public record Summary(int totalCount, long missingScore, long missingEpisode, double averageScore) { }
    /** 연도별 평균 결과 */
    public record YearAverage(int year, double averageScore) { }

    public Summary summarize() {
        long missingScore = data.stream().filter(a -> a.score() < 0).count();
        long missingEpisode = data.stream().filter(a -> a.episodes() < 0).count();
        OptionalDouble avg = data.stream().filter(a -> a.score() > 0).mapToDouble(Anime::score).average();
        return new Summary(data.size(), missingScore, missingEpisode, avg.orElse(-1));
    }

    public List<Anime> findByGenre(String keyword, int limit) {
        String lower = keyword.toLowerCase(Locale.ROOT);
        return data.stream()
                .filter(a -> a.genres().toLowerCase(Locale.ROOT).contains(lower))
                .sorted(Comparator.comparingDouble(Anime::score).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    public List<Anime> findByGenreKeywords(List<String> keywords, int limit) {
        List<String> lowers = keywords.stream()
                .filter(Objects::nonNull)
                .map(k -> k.toLowerCase(Locale.ROOT).trim())
                .filter(k -> !k.isEmpty())
                .toList();
        return data.stream()
                .filter(a -> matchesAny(a.genres().toLowerCase(Locale.ROOT), lowers))
                .sorted(Comparator.comparingDouble(Anime::score).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private boolean matchesAny(String genresLower, List<String> lowers) {
        for (String k : lowers) {
            if (genresLower.contains(k)) return true;
        }
        return false;
    }

    public List<Anime> topByScore(int n) {
        return data.stream()
                .filter(a -> a.score() > 0)
                .sorted(Comparator.comparingDouble(Anime::score).reversed())
                .limit(n)
                .collect(Collectors.toList());
    }

    public List<YearAverage> averageByYear(int limit) {
        Map<Integer, List<Double>> map = new HashMap<>();
        for (Anime a : data) {
            if (a.year() > 0 && a.score() > 0) {
                map.computeIfAbsent(a.year(), k -> new ArrayList<>()).add(a.score());
            }
        }
        return map.entrySet().stream()
                .map(e -> new YearAverage(e.getKey(), e.getValue().stream().mapToDouble(d -> d).average().orElse(0)))
                .sorted((a, b) -> Double.compare(b.averageScore(), a.averageScore()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public List<Anime> topByMembers(int limit) {
        return data.stream()
                .filter(a -> a.members() > 0)
                .sorted(Comparator.comparingInt(Anime::members).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    public List<Anime> filterByEpisodes(int min, int max, int limit) {
        return data.stream()
                .filter(a -> a.episodes() >= min && a.episodes() <= max)
                .sorted(Comparator.comparingDouble(Anime::score).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }
}
