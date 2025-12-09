package app;

import app.model.Anime;
import app.repository.AnimeRepository;
import app.service.*;
import app.service.AnimeService.Summary;
import app.service.AnimeService.YearAverage;
import app.util.EnvLoader;
import app.util.TitleLocalCache;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * 콘솔 기반 메뉴 앱 (단순 출력 버전).
 */
public class App {
    private static final Path CSV_PATH = Path.of("src/mal_anime.csv");
    private final AnimeService service;
    private final Scanner scanner = new Scanner(System.in);
    private final TitleTranslatorService titleTranslator;

    public App(AnimeService service, TitleTranslatorService titleTranslator) {
        this.service = service;
        this.titleTranslator = titleTranslator;
    }

    public static void main(String[] args) {
        Path envPath = Path.of(".env");
        String apiKey = EnvLoader.loadOrCreateTemplate("GROQ_API_KEY", envPath);
        if (apiKey == null || apiKey.isBlank() || "YOUR_GROQ_KEY_HERE".equals(apiKey.trim())) {
            System.out.println("[경고] GROQ_API_KEY가 설정되지 않았습니다.");
            System.out.println("다음 파일에 실제 키를 입력한 뒤 다시 실행하세요: " + envPath.toAbsolutePath());
            return;
        }
        try {
            List<Anime> animeList = AnimeRepository.load(CSV_PATH);
            System.out.println("[알림] CSV 데이터를 성공적으로 불러왔습니다. 총 " + animeList.size() + "개 작품.");
            TitleTranslatorService translatorService = buildTranslator(apiKey);
            new App(new AnimeService(animeList), translatorService).run();
        } catch (IOException e) {
            System.out.println("[에러] 파일을 불러오는데 실패했습니다: " + e.getMessage());
        }
    }

    private static TitleTranslatorService buildTranslator(String apiKey) {
        Translator translator = new GroqTranslator(apiKey);
        TitleLocalCache cache = new TitleLocalCache(Path.of("data/title_cache.properties"));
        return new TitleTranslatorService(translator, cache);
    }

    private void run() {
        boolean running = true;
        while (running) {
            printMenu();
            System.out.print("번호를 선택하세요: ");
            if (!scanner.hasNextLine()) break;
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1" -> showSummary();
                case "2" -> searchByGenre();
                case "3" -> showTopScore();
                case "4" -> showAverageByYear();
                case "5" -> showTopByMembers();
                case "6" -> showEpisodeRange();
                case "0" -> {
                    System.out.println("프로그램을 종료합니다. 고생하셨습니다!");
                    running = false;
                }
                default -> System.out.println("올바른 번호를 입력하세요.");
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("======================");
        System.out.println("  애니메이션 데이터 탐색기");
        System.out.println("======================");
        System.out.println("1. 데이터 요약 보기");
        System.out.println("2. 장르 키워드로 검색 (평점 순)");
        System.out.println("3. 평점 상위 N개 작품 보기");
        System.out.println("4. 연도별 평균 평점 보기 (상위 10년)");
        System.out.println("5. 멤버 수 상위 10개 작품 보기");
        System.out.println("6. 에피소드 수 범위로 필터링");
        System.out.println("0. 종료");
    }

    private void showSummary() {
        Summary s = service.summarize();
        System.out.println("[요약]");
        System.out.println("총 작품 수: " + s.totalCount());
        System.out.println("평점 결측치: " + s.missingScore() + "개");
        System.out.println("에피소드 결측치: " + s.missingEpisode() + "개");
        if (s.averageScore() > 0) {
            System.out.printf(Locale.KOREA, "전체 평균 평점: %.2f%n", s.averageScore());
        } else {
            System.out.println("평점 데이터가 없습니다.");
        }
    }

    private void searchByGenre() {
        System.out.print("찾고 싶은 장르 키워드(예: Action)를 입력하세요: ");
        if (!scanner.hasNextLine()) return;
        String keyword = scanner.nextLine().trim();
        if (keyword.isEmpty()) {
            System.out.println("키워드가 비어 있습니다.");
            return;
        }
        List<String> mappedKeywords = titleTranslator.toEnglishGenreKeywords(keyword);
        List<Anime> results = service.findByGenreKeywords(mappedKeywords, 10);
        if (results.isEmpty()) {
            System.out.println("해당 장르가 포함된 작품이 없습니다.");
            return;
        }
        System.out.println("\n[검색 결과 상위 10개 - 평점 순]");
        int i = 1;
        for (Anime a : results) {
            System.out.printf(Locale.KOREA, "%2d) %s | 평점: %.2f | 연도: %s | 장르: %s%n",
                    i++,
                    displayTitle(a),
                    a.score() >= 0 ? a.score() : 0.0,
                    a.year() > 0 ? a.year() : "미상",
                    displayGenres(a));
        }
    }

    private void showTopScore() {
        System.out.print("몇 개를 보시겠습니까? (예: 10): ");
        int n = readPositiveInt();
        if (n < 0) return;
        List<Anime> list = service.topByScore(n);
        System.out.println("\n[평점 상위 " + n + "개]");
        int idx = 1;
        for (Anime a : list) {
            System.out.printf(Locale.KOREA, "%2d) %s | 평점 %.2f | 타입 %s | 에피소드 %s | 멤버 %,d%n",
                    idx++,
                    displayTitle(a),
                    a.score(),
                    a.type(),
                    a.episodes() >= 0 ? a.episodes() : "미상",
                    a.members() >= 0 ? a.members() : 0);
        }
    }

    private void showAverageByYear() {
        List<YearAverage> list = service.averageByYear(10);
        if (list.isEmpty()) {
            System.out.println("연도별 평균을 계산할 데이터가 없습니다.");
            return;
        }
        System.out.println("\n[연도별 평균 평점 상위 10년]");
        int rank = 1;
        for (YearAverage ya : list) {
            System.out.printf(Locale.KOREA, "%2d) %d년 | 평균 평점: %.2f%n", rank++, ya.year(), ya.averageScore());
        }
    }

    private void showTopByMembers() {
        List<Anime> list = service.topByMembers(10);
        if (list.isEmpty()) {
            System.out.println("멤버 수 정보가 없습니다.");
            return;
        }
        System.out.println("\n[멤버 수 상위 10개]");
        int idx = 1;
        for (Anime a : list) {
            System.out.printf(Locale.KOREA, "%2d) %s | 멤버 %,d | 평점 %.2f | 장르: %s%n",
                    idx++, displayTitle(a), a.members(), a.score() > 0 ? a.score() : 0.0, displayGenres(a));
        }
    }

    private void showEpisodeRange() {
        System.out.print("최소 에피소드 수를 입력하세요(예: 1): ");
        int min = readPositiveInt();
        if (min < 0) return;
        System.out.print("최대 에피소드 수를 입력하세요(예: 26): ");
        int max = readPositiveInt();
        if (max < 0) return;
        if (max < min) {
            System.out.println("최대값이 최소값보다 작습니다.");
            return;
        }
        List<Anime> list = service.filterByEpisodes(min, max, 15);
        if (list.isEmpty()) {
            System.out.println("해당 범위에 해당하는 작품이 없습니다.");
            return;
        }
        System.out.println("\n[에피소드 " + min + "~" + max + "편 작품 (평점 순 상위 15개)]");
        int idx = 1;
        for (Anime a : list) {
            System.out.printf(Locale.KOREA, "%2d) %s | 에피소드 %d | 평점 %.2f%n",
                    idx++, displayTitle(a), a.episodes(), a.score() > 0 ? a.score() : 0.0);
        }
    }

    private int readPositiveInt() {
        if (!scanner.hasNextLine()) return -1;
        String input = scanner.nextLine();
        try {
            int v = Integer.parseInt(input.trim());
            if (v <= 0) {
                System.out.println("양의 정수를 입력하세요.");
                return -1;
            }
            return v;
        } catch (NumberFormatException e) {
            System.out.println("숫자 형식이 잘못되었습니다.");
            return -1;
        }
    }

    private String displayTitle(Anime a) {
        return titleTranslator.toKorean(a.title());
    }

    private String displayGenres(Anime a) {
        return titleTranslator.toKoreanGenres(a.genres());
    }
}
