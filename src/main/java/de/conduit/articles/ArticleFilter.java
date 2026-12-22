package de.conduit.articles;

import java.util.List;
import java.util.UUID;

/** Conditions for an article list. A {@code null} field or an empty keyword list means no restriction. */
record ArticleFilter(String tag, List<String> keywords, UUID authorId, UUID favoritedById, UUID followedById) {
}
