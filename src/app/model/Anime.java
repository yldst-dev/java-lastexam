package app.model;

/**
 * CSV 한 행을 표현하는 불변 데이터 객체.
 */
public record Anime(
        int id,
        String title,
        String type,
        int episodes,
        int year,
        String genres,
        double score,
        int rank,
        int popularity,
        int members,
        int favorites
) { }
