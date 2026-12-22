package de.conduit.articles;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Batch lookup of the image addresses attached to articles.
 */
public interface ArticleImages {
    Map<UUID, List<String>> findUrls(Set<UUID> articleIds);
}
