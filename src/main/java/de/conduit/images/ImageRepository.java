package de.conduit.images;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ImageRepository extends JpaRepository<Image, UUID> {
    long countByOwnerId(UUID ownerId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Image i where i.ownerId = :ownerId and i.articleId is null")
    void deleteProfileImage(@Param("ownerId") UUID ownerId);

    // Only the keys: loading entities would read every file.
    @Query("select i.articleId as articleId, i.id as id from Image i where i.articleId in :articleIds order by i.createdAt, i.id")
    List<ArticleImageKey> findKeys(@Param("articleIds") Set<UUID> articleIds);

    interface ArticleImageKey {
        UUID getArticleId();

        UUID getId();
    }
}
