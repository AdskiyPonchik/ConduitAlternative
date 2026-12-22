package de.conduit.images;

import de.conduit.articles.Article;
import de.conduit.articles.ArticleRepository;
import de.conduit.articles.exception.ArticleNotFoundException;
import de.conduit.images.exception.ImageAccessDeniedException;
import de.conduit.images.exception.ImageLimitReachedException;
import de.conduit.images.exception.ImageNotFoundException;
import de.conduit.images.exception.ImageUserNotFoundException;
import de.conduit.users.User;
import de.conduit.users.UserRepository;
import de.conduit.users.UserRoles;
import de.conduit.users.exception.ProfileNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class ImageService {
    static final int MAX_IMAGES_PER_USER = 100;

    private final ImageRepository images;
    private final UserRepository users;
    private final ArticleRepository articles;
    private final UserRoles roles;
    private final Clock clock;

    public ImageService(ImageRepository images, UserRepository users, ArticleRepository articles,
                        UserRoles roles, Clock clock) {
        this.images = images;
        this.users = users;
        this.articles = articles;
        this.roles = roles;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Image get(UUID id) {
        return images.findById(id).orElseThrow(ImageNotFoundException::new);
    }

    /**
     * Stores the file, makes it the account's picture and removes the previous upload.
     */
    @Transactional
    public String uploadProfileImage(UUID actorId, byte[] content) {
        User user = users.findById(actorId).orElseThrow(ImageUserNotFoundException::new);
        Image image = Image.create(actorId, null, content, clock.instant());
        user.changeImage(image.getUrl(), clock.instant());
        images.deleteProfileImage(actorId);
        images.saveAndFlush(image);
        return image.getUrl();
    }

    @Transactional
    public String uploadArticleImage(UUID actorId, String slug, byte[] content) {
        if (!users.existsById(actorId)) {
            throw new ImageUserNotFoundException();
        }
        Article article = articles.findBySlug(slug).orElseThrow(ArticleNotFoundException::new);
        if (!article.isAuthoredBy(actorId) && !roles.isAdmin(actorId)) {
            throw new ImageAccessDeniedException();
        }
        Image image = Image.create(actorId, article.getId(), content, clock.instant());
        if (images.countByOwnerId(actorId) >= MAX_IMAGES_PER_USER) {
            throw new ImageLimitReachedException();
        }
        images.saveAndFlush(image);
        return image.getUrl();
    }

    /**
     * Removes an article image. Its uploader, the article's author and administrators may do it.
     */
    @Transactional
    public void deleteArticleImage(UUID actorId, UUID imageId) {
        Image image = images.findById(imageId)
                .filter(found -> found.getArticleId() != null)
                .orElseThrow(ImageNotFoundException::new);
        boolean allowed = image.getOwnerId().equals(actorId)
                || articles.findById(image.getArticleId()).filter(article -> article.isAuthoredBy(actorId)).isPresent()
                || roles.isAdmin(actorId);
        if (!allowed) {
            throw new ImageAccessDeniedException();
        }
        images.delete(image);
        images.flush();
    }

    /**
     * Moderation: clears another account's picture, whether it was uploaded or linked.
     */
    @Transactional
    public void deleteProfileImage(UUID actorId, String username) {
        if (!roles.isAdmin(actorId)) {
            throw new ImageAccessDeniedException();
        }
        User user = users.findByUsernameIgnoreCase(username.strip()).orElseThrow(ProfileNotFoundException::new);
        user.changeImage("", clock.instant());
        images.deleteProfileImage(user.getId());
    }
}
