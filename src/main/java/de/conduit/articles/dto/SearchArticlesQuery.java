package de.conduit.articles.dto;

import de.conduit.articles.exception.InvalidArticleQueryException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Every keyword must occur in the article's title, description, body or tags. */
public record SearchArticlesQuery(List<String> keywords, int limit, int offset) {
    public static final int TEXT_MAX_LENGTH = 200;
    public static final int MAX_KEYWORDS = 10;

    public SearchArticlesQuery {
        ListArticlesQuery.requireValidPage(limit, offset);
        keywords = List.copyOf(keywords);
        if (keywords.isEmpty()) {
            throw new InvalidArticleQueryException("Search query must not be blank");
        }
        if (keywords.size() > MAX_KEYWORDS) {
            throw new InvalidArticleQueryException("Search query must have at most " + MAX_KEYWORDS + " words");
        }
    }

    public static SearchArticlesQuery parse(String text, int limit, int offset) {
        String value = text == null ? "" : text.strip();
        if (value.length() > TEXT_MAX_LENGTH) {
            throw new InvalidArticleQueryException(
                    "Search query must be at most " + TEXT_MAX_LENGTH + " characters");
        }
        // PostgreSQL text cannot contain NUL.
        if (value.indexOf('\0') >= 0) {
            throw new InvalidArticleQueryException("Search query contains an invalid character");
        }
        List<String> keywords = Arrays.stream(value.split("\\s+"))
                .filter(word -> !word.isEmpty())
                .map(word -> word.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
        return new SearchArticlesQuery(keywords, limit, offset);
    }
}
