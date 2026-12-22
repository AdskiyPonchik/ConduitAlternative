package de.conduit.images;

import de.conduit.articles.ArticleImages;
import de.conduit.images.ImageRepository.ArticleImageKey;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
class StoredArticleImages implements ArticleImages {
    private final ImageRepository images;

    StoredArticleImages(ImageRepository images) {
        this.images = images;
    }

    @Override
    public Map<UUID, List<String>> findUrls(Set<UUID> articleIds) {
        if (articleIds.isEmpty()) {
            return Map.of();
        }
        return images.findKeys(articleIds).stream().collect(Collectors.groupingBy(
                ArticleImageKey::getArticleId,
                Collectors.mapping(key -> Image.url(key.getId()), Collectors.toUnmodifiableList())
        ));
    }
}
