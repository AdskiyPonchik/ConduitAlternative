package de.conduit.articles;

import de.conduit.PostgresTestConfiguration;
import de.conduit.users.User;
import de.conduit.users.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.config.import=",
        "conduit.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@Import(PostgresTestConfiguration.class)
class ArticleSearchTests {
    private static final Instant CREATED = Instant.parse("2026-01-01T12:00:00Z");

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired UserRepository users;
    @Autowired ArticleRepository articles;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @Test
    void requiresEveryWordAndSearchesTitleDescriptionBodyAndTags() throws Exception {
        User author = author("search-fields");
        article(author, 1, "Zebrafish basics", "Description", "Body", List.of());
        article(author, 2, "Second", "About a zebrafish", "Body", List.of());
        article(author, 3, "Third", "Description", "The ZEBRAFISH swims", List.of("aquarium-test"));
        article(author, 4, "Fourth", "Description", "Body", List.of("zebrafish-tag"));

        expectTitles("zebraFISH", "Fourth", "Third", "Second", "Zebrafish basics");
        expectTitles("  zebrafish   aquarium ", "Third");
        expectTitles("zebrafish missing-word");
    }

    @Test
    void ignoresCaseInCyrillicAndTreatsWildcardsAsText() throws Exception {
        User author = author("search-text");
        article(author, 1, "Жирафы в саванне", "Description", "Body", List.of());
        article(author, 2, "Growth of 73%x", "Description", "snake_quokka", List.of());
        article(author, 3, "Growth of 73 x", "Description", "snakeZquokka", List.of());

        expectTitles("жИРАФ", "Жирафы в саванне");
        expectTitles("73%x", "Growth of 73%x");
        expectTitles("snake_quokka", "Growth of 73%x");
        expectTitles("' or 1=1 --");
    }

    @Test
    void returnsPagesWithTotalAndPersonalizedFieldsWithoutRequiringSignIn() throws Exception {
        User author = author("search-pages");
        for (int i = 1; i <= 3; i++) {
            article(author, i, "Capybara " + i, "Description", "Body", List.of());
        }
        mvc.perform(get("/api/search/").param("query", "capybara").param("limit", "1").param("offset", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.articlesCount").value(3))
                .andExpect(jsonPath("$.articles", hasSize(1)))
                .andExpect(jsonPath("$.articles[0].title").value("Capybara 2"))
                .andExpect(jsonPath("$.articles[0].favorited").value(false))
                .andExpect(jsonPath("$.articles[0].author.username").value(author.getUsername()));
    }

    @Test
    void rejectsInvalidSearches() throws Exception {
        expectBadRequest(get("/api/search"));
        expectBadRequest(get("/api/search").param("query", "  "));
        expectBadRequest(get("/api/search").param("query", "a".repeat(201)));
        expectBadRequest(get("/api/search").param("query", "a b c d e f g h i j k"));
        expectBadRequest(get("/api/search").param("query", "a\0b"));
        expectBadRequest(get("/api/search").param("query", "java").param("limit", "0"));
        expectBadRequest(get("/api/search").param("query", "java").param("offset", "word"));
    }

    private void expectTitles(String query, String... titles) throws Exception {
        mvc.perform(get("/api/search").param("query", query))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.articlesCount").value(titles.length))
                .andExpect(jsonPath("$.articles[*].title").value(is(List.of(titles))));
    }

    private void expectBadRequest(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.body[0]").isString());
    }

    private User author(String username) {
        return users.saveAndFlush(User.register(
                UUID.nameUUIDFromBytes(username.getBytes(StandardCharsets.UTF_8)),
                username, username + "@example.com", "unused-test-password-hash", CREATED));
    }

    private void article(User author, int order, String title, String description, String body, List<String> tags) {
        articles.saveAndFlush(Article.create(
                UUID.randomUUID(), author.getId(), title, description, body, tags, CREATED.plusSeconds(order)));
    }
}
