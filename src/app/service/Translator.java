package app.service;

import java.io.IOException;

public interface Translator {
    String translateTitle(String text) throws IOException, InterruptedException;
    String translateGenres(String csvGenres) throws IOException, InterruptedException;
    String translateGenreKeywordToEnglish(String keyword) throws IOException, InterruptedException;
}
