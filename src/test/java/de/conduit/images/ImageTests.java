package de.conduit.images;

import com.jayway.jsonpath.JsonPath;
import de.conduit.PostgresTestConfiguration;
import de.conduit.articles.Article;
import de.conduit.articles.ArticleRepository;
import de.conduit.security.TokenIssuer;
import de.conduit.users.User;
import de.conduit.users.UserRepository;
import de.conduit.users.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.config.import=",
        "conduit.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@Import(PostgresTestConfiguration.class)
class ImageTests {
    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired UserRepository users;
    @Autowired ArticleRepository articles;
    @Autowired ImageRepository images;
    @Autowired TokenIssuer tokens;
    @Autowired JdbcTemplate jdbc;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @Test
    void profilePictureIsPublicAndReplacesThePreviousUpload() throws Exception {
        User user = user(UserRole.USER);
        String first = url(upload("/api/images", user, PNG));
        mvc.perform(get(first)).andExpect(status().isOk())
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", "max-age=3600, public"));
        String second = url(upload("/api/images/", user, JPEG));
        mvc.perform(get(second)).andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        mvc.perform(get(first)).andExpect(status().isNotFound());
        mvc.perform(get("/api/profiles/" + user.getUsername())).andExpect(jsonPath("$.profile.image").value(second));
        assertThat(images.countByOwnerId(user.getId())).isEqualTo(1);
    }

    @Test
    void rejectsOtherFormatsLargeFilesAndIncompleteRequests() throws Exception {
        User user = user(UserRole.USER);
        for (byte[] content : List.of(new byte[0], "<svg onload=\"alert(1)\"/>".getBytes(), "GIF89a......".getBytes())) {
            // The declared name and type are not trusted.
            upload("/api/images", user, content).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.body").isArray());
        }
        byte[] limit = Arrays.copyOf(PNG, ImageFormat.MAX_BYTES);
        upload("/api/images", user, limit).andExpect(status().isCreated());
        upload("/api/images", user, Arrays.copyOf(PNG, ImageFormat.MAX_BYTES + 1)).andExpect(status().is(413));
        mvc.perform(multipart("/api/images").header("Authorization", auth(user))).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/images").file(file(PNG))).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/images").file(file(PNG))
                .header("Authorization", "Token " + tokens.issue(UUID.randomUUID()))).andExpect(status().isUnauthorized());
        for (String id : List.of("not-a-uuid", UUID.randomUUID().toString())) {
            mvc.perform(get("/api/images/" + id)).andExpect(status().isNotFound());
        }
    }

    @Test
    void articleImagesAppearInUploadOrderAndDisappearWithTheArticle() throws Exception {
        User author = user(UserRole.USER), admin = user(UserRole.ADMIN);
        Article article = article(author);
        String path = "/api/images/articles/" + article.getSlug();
        String first = url(upload(path, author, PNG));
        String second = url(upload(path, admin, JPEG));
        mvc.perform(get("/api/articles/" + article.getSlug()))
                .andExpect(jsonPath("$.article.images[0]").value(first))
                .andExpect(jsonPath("$.article.images[1]").value(second));
        mvc.perform(get("/api/articles").param("author", author.getUsername()))
                .andExpect(jsonPath("$.articles[0].images.length()").value(2));
        mvc.perform(delete("/api/articles/" + article.getSlug()).header("Authorization", auth(author)))
                .andExpect(status().isOk());
        mvc.perform(get(first)).andExpect(status().isNotFound());
        upload(path, author, PNG).andExpect(status().isNotFound());
    }

    @Test
    void articleImagesHaveOwnershipRules() throws Exception {
        User author = user(UserRole.USER), other = user(UserRole.USER), moderator = user(UserRole.MODERATOR), admin = user(UserRole.ADMIN);
        Article article = article(author);
        String path = "/api/images/articles/" + article.getSlug();
        upload(path, other, PNG).andExpect(status().isForbidden());
        upload(path, moderator, PNG).andExpect(status().isForbidden());
        String image = url(upload(path, author, PNG));
        remove(image, other, 403);
        remove(image, author, 200);
        remove(image, author, 404);
        // The author also controls what an administrator attached.
        remove(url(upload(path, admin, PNG)), author, 200);
        remove(url(upload(path, author, PNG)), admin, 200);
        // A profile picture is replaced or cleared, not deleted as an article image.
        remove(url(upload("/api/images", author, PNG)), author, 404);
    }

    @Test
    void administratorClearsUploadedAndLinkedProfilePictures() throws Exception {
        User user = user(UserRole.USER), moderator = user(UserRole.MODERATOR), admin = user(UserRole.ADMIN);
        String path = "/api/images/profiles/" + user.getUsername();
        String uploaded = url(upload("/api/images", user, PNG));
        remove(path, moderator, 403);
        remove(path, user, 403);
        remove(path, admin, 200);
        mvc.perform(get(uploaded)).andExpect(status().isNotFound());
        assertThat(users.findById(user.getId()).orElseThrow().getImageUrl()).isEmpty();
        User linked = users.findById(user.getId()).orElseThrow();
        linked.changeImage("https://example.com/avatar.png", CREATED);
        users.saveAndFlush(linked);
        remove(path, admin, 200);
        assertThat(users.findById(user.getId()).orElseThrow().getImageUrl()).isEmpty();
        remove("/api/images/profiles/missing", admin, 404);
    }

    @Test
    void limitsStoredImagesPerAccount() throws Exception {
        User author = user(UserRole.USER);
        Article article = article(author);
        jdbc.update("""
                insert into images (id, owner_id, article_id, content_type, content, created_at)
                select gen_random_uuid(), ?, ?, 'image/png', '\\x01', now() from generate_series(1, ?)
                """, author.getId(), article.getId(), ImageService.MAX_IMAGES_PER_USER);
        upload("/api/images/articles/" + article.getSlug(), author, PNG).andExpect(status().isConflict());
        // One more row at most, so a full account can still change its picture.
        upload("/api/images", author, PNG).andExpect(status().isCreated());
    }

    private ResultActions upload(String path, User user, byte[] content) throws Exception {
        return mvc.perform(multipart(path).file(file(content)).header("Authorization", auth(user)));
    }
    private void remove(String path, User user, int status) throws Exception {
        mvc.perform(delete(path).header("Authorization", auth(user))).andExpect(status().is(status));
    }
    private static MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "picture.png", "image/png", content);
    }
    private static String url(ResultActions result) throws Exception {
        return JsonPath.read(result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.image");
    }
    private Article article(User author) {
        return articles.saveAndFlush(Article.create(UUID.randomUUID(), author.getId(), "Image test", "Description", "Body", List.of(), CREATED));
    }
    private String auth(User user) { return "Token " + tokens.issue(user.getId()); }
    private User user(UserRole role) {
        String name = "image-" + UUID.randomUUID();
        User user = User.register(UUID.randomUUID(), name, name + "@example.com", "not-used", CREATED);
        user.changeRole(role, CREATED);
        return users.saveAndFlush(user);
    }
}
