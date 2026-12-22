package de.conduit.images;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * An uploaded JPEG or PNG file. {@code articleId} is {@code null} for a profile picture.
 */
@Entity
@Table(name = "images")
public class Image {
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "article_id", updatable = false)
    private UUID articleId;

    @Column(name = "content_type", nullable = false, updatable = false, length = 20)
    private String contentType;

    @Column(nullable = false, updatable = false)
    private byte[] content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Image() {
    }

    public static Image create(UUID ownerId, UUID articleId, byte[] content, Instant now) {
        Image image = new Image();
        image.id = UUID.randomUUID();
        image.ownerId = Objects.requireNonNull(ownerId, "ownerId is required");
        image.articleId = articleId;
        image.contentType = ImageFormat.contentTypeOf(content);
        image.content = content;
        image.createdAt = Objects.requireNonNull(now, "now is required");
        return image;
    }

    public static String url(UUID id) {
        return "/api/images/" + id;
    }

    public String getUrl() {
        return url(id);
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public UUID getArticleId() {
        return articleId;
    }

    public String getContentType() {
        return contentType;
    }

    public byte[] getContent() {
        return content;
    }
}
