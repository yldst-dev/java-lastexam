package app.service;

import app.util.TitleLocalCache;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * 캐시 + 외부 번역기를 조합해 한국어 제목을 제공.
 */
public class TitleTranslatorService {
    private final Translator translator; // null 가능 (API 키 없는 경우)
    private final TitleLocalCache cache;
    private boolean warnedOnce = false;

    public TitleTranslatorService(Translator translator, TitleLocalCache cache) {
        this.translator = translator;
        this.cache = Objects.requireNonNull(cache);
    }

    public String toKorean(String englishTitle) {
        if (englishTitle == null || englishTitle.isBlank()) return englishTitle;
        String cached = cache.get(englishTitle);
        if (cached != null && !cached.isBlank()) return cached;
        if (translator == null) return englishTitle; // 키 없으면 패스
        try {
            String ko = translator.translateTitle(englishTitle);
            if (ko != null && !ko.isBlank()) {
                cache.put(englishTitle, ko);
                cache.saveQuietly();
                return ko;
            }
        } catch (IOException | InterruptedException e) {
            warnOnce("[경고] 번역 실패: " + e.getMessage());
            return englishTitle;
        }
        warnOnce("[경고] 번역 결과가 비었습니다. 원문 사용: " + englishTitle);
        return englishTitle;
    }

    public String toKoreanGenres(String englishCsv) {
        if (englishCsv == null || englishCsv.isBlank()) return englishCsv;
        String key = "genre:" + englishCsv;
        String cached = cache.get(key);
        if (cached != null && !cached.isBlank()) return cached;
        if (translator == null) return englishCsv;
        try {
            String ko = translator.translateGenres(englishCsv);
            if (ko != null && !ko.isBlank()) {
                cache.put(key, ko);
                cache.saveQuietly();
                return ko;
            }
        } catch (IOException | InterruptedException e) {
            warnOnce("[경고] 장르 번역 실패: " + e.getMessage());
            return englishCsv;
        }
        warnOnce("[경고] 장르 번역 결과가 비었습니다. 원문 사용.");
        return englishCsv;
    }

    public List<String> toEnglishGenreKeywords(String userKeyword) {
        if (userKeyword == null || userKeyword.isBlank()) return List.of();
        String key = "genrekw:" + userKeyword;
        String cached = cache.get(key);
        if (cached != null && !cached.isBlank()) {
            return List.of(cached.split(","));
        }
        if (translator == null) return List.of(userKeyword);
        try {
            String csv = translator.translateGenreKeywordToEnglish(userKeyword);
            if (csv != null && !csv.isBlank()) {
                cache.put(key, csv);
                cache.saveQuietly();
                return List.of(csv.split(","));
            }
        } catch (IOException | InterruptedException e) {
            warnOnce("[경고] 장르 키워드 변환 실패: " + e.getMessage());
            return List.of(userKeyword);
        }
        return List.of(userKeyword);
    }

    private void warnOnce(String msg) {
        if (warnedOnce) return;
        System.out.println(msg);
        warnedOnce = true;
    }
}
