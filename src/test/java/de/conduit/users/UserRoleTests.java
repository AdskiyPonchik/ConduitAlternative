package de.conduit.users;

import de.conduit.PostgresTestConfiguration;
import de.conduit.articles.Article;
import de.conduit.articles.ArticleRepository;
import de.conduit.comments.Comment;
import de.conduit.comments.CommentRepository;
import de.conduit.security.TokenIssuer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.config.import=",
        "conduit.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@Import(PostgresTestConfiguration.class)
class UserRoleTests {
    private static final Instant CREATED = Instant.parse("2026-01-01T00:00:00Z");
    @Autowired ConfigurableApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired UserRepository users;
    @Autowired ArticleRepository articles;
    @Autowired CommentRepository comments;
    @Autowired TokenIssuer tokens;
    @Autowired TransactionTemplate transactions;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).addFilters(security).build();
        jdbc.update("update users set role = 'USER'");
    }

    @Test
    void administratorChangesARoleAndExistingTokensFollowIt() throws Exception {
        User admin = user(UserRole.ADMIN), target = user(UserRole.USER);
        String targetToken = auth(target);
        changeRole(targetToken, admin, "User").andExpect(status().isForbidden());
        changeRole(auth(admin), target, "Admin").andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value(target.getUsername()))
                .andExpect(jsonPath("$.user.role").value("Admin"))
                // The earlier .NET version returned a working token of the changed account here.
                .andExpect(jsonPath("$.user.token").doesNotExist())
                .andExpect(jsonPath("$.user.email").doesNotExist());
        mvc.perform(get("/api/user").header("Authorization", targetToken))
                .andExpect(jsonPath("$.user.role").value("Admin"));
        changeRole(targetToken, admin, "User").andExpect(status().isOk());
        changeRole(auth(admin), target, "User").andExpect(status().isForbidden());
    }

    @Test
    void rejectsOtherCallersInvalidRolesAndOwnRole() throws Exception {
        User admin = user(UserRole.ADMIN), moderator = user(UserRole.MODERATOR), target = user(UserRole.USER);
        changeRole(auth(target), target, "Admin").andExpect(status().isForbidden());
        changeRole(auth(moderator), target, "Moderator").andExpect(status().isForbidden());
        changeRole("Token " + tokens.issue(UUID.randomUUID()), target, "Admin").andExpect(status().isUnauthorized());
        mvc.perform(put("/api/user/" + target.getUsername() + "/role").contentType(MediaType.APPLICATION_JSON)
                .content("{\"user\":{\"role\":\"Admin\"}}")).andExpect(status().isUnauthorized());
        for (String role : List.of("Owner", "", "ADMIN")) {
            changeRole(auth(admin), target, role).andExpect(status().isBadRequest());
        }
        mvc.perform(put("/api/user/missing/role").header("Authorization", auth(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"user\":{\"role\":\"Admin\"}}"))
                .andExpect(status().isNotFound());
        changeRole(auth(admin), admin, "User").andExpect(status().isBadRequest());
        assertThat(role(admin)).isEqualTo(UserRole.ADMIN);
        assertThat(role(target)).isEqualTo(UserRole.USER);
    }

    @Test
    void administratorsDemotingEachOtherLeaveOneAdministrator() throws Exception {
        for (int round = 0; round < 5; round++) {
            User first = user(UserRole.ADMIN), second = user(UserRole.ADMIN);
            var barrier = new CyclicBarrier(2);
            List<Integer> statuses;
            try (var pool = Executors.newFixedThreadPool(2)) {
                Callable<Integer> one = () -> demote(barrier, first, second);
                Callable<Integer> two = () -> demote(barrier, second, first);
                var results = List.of(pool.submit(one), pool.submit(two));
                statuses = List.of(results.get(0).get(), results.get(1).get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 403);
            assertThat(List.of(role(first), role(second))).containsExactlyInAnyOrder(UserRole.ADMIN, UserRole.USER);
        }
    }

    private int demote(CyclicBarrier barrier, User actor, User target) throws Exception {
        String token = auth(actor);
        barrier.await();
        return changeRole(token, target, "User").andReturn().getResponse().getStatus();
    }

    @Test
    void onlyAdministratorsEditOrDeleteArticlesOfOthers() throws Exception {
        User author = user(UserRole.USER), moderator = user(UserRole.MODERATOR), admin = user(UserRole.ADMIN);
        Article article = article(author);
        String path = "/api/articles/" + article.getSlug();
        String update = "{\"article\":{\"body\":\"Edited by another account\"}}";
        mvc.perform(put(path).header("Authorization", auth(moderator)).contentType(MediaType.APPLICATION_JSON)
                .content(update)).andExpect(status().isForbidden());
        mvc.perform(delete(path).header("Authorization", auth(moderator))).andExpect(status().isForbidden());
        mvc.perform(put(path).header("Authorization", auth(admin)).contentType(MediaType.APPLICATION_JSON)
                        .content(update)).andExpect(status().isOk())
                .andExpect(jsonPath("$.article.body").value("Edited by another account"))
                .andExpect(jsonPath("$.article.author.username").value(author.getUsername()));
        mvc.perform(delete(path).header("Authorization", auth(admin))).andExpect(status().isOk());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void moderatorsAndAdministratorsDeleteCommentsOfOthers() throws Exception {
        User author = user(UserRole.USER), reader = user(UserRole.USER);
        Article article = article(author);
        Comment comment = comments.saveAndFlush(Comment.create(article.getId(), reader.getId(), "Comment", CREATED));
        String path = "/api/articles/" + article.getSlug() + "/comments/";
        // Writing the article gives no right over comments of other people.
        mvc.perform(delete(path + comment.getId()).header("Authorization", auth(author))).andExpect(status().isForbidden());
        for (UserRole role : List.of(UserRole.MODERATOR, UserRole.ADMIN)) {
            Comment next = comments.saveAndFlush(Comment.create(article.getId(), reader.getId(), "Comment", CREATED));
            mvc.perform(delete(path + next.getId()).header("Authorization", auth(user(role)))).andExpect(status().isOk());
            assertThat(comments.existsById(next.getId())).isFalse();
        }
    }

    @Test
    void initialAdministratorIsChosenOnlyWhileThereIsNone() {
        User first = user(UserRole.USER), second = user(UserRole.USER);
        bootstrap("");
        bootstrap("missing-" + UUID.randomUUID());
        assertThat(users.existsByRole(UserRole.ADMIN)).isFalse();
        bootstrap(first.getUsername());
        bootstrap(second.getUsername());
        assertThat(role(first)).isEqualTo(UserRole.ADMIN);
        assertThat(role(second)).isEqualTo(UserRole.USER);
    }

    private void bootstrap(String username) {
        new AdminBootstrap(users, transactions, clock, context, username).run(new DefaultApplicationArguments());
    }

    private org.springframework.test.web.servlet.ResultActions changeRole(String token, User target, String role) throws Exception {
        return mvc.perform(put("/api/user/" + target.getUsername() + "/role").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"user\":{\"role\":\"" + role + "\"}}"));
    }

    private Article article(User author) {
        return articles.saveAndFlush(Article.create(UUID.randomUUID(), author.getId(), "Role test", "Description", "Body", List.of(), CREATED));
    }

    private UserRole role(User user) { return users.findById(user.getId()).orElseThrow().getRole(); }
    private String auth(User user) { return "Token " + tokens.issue(user.getId()); }
    private User user(UserRole role) {
        String name = "role-" + UUID.randomUUID();
        User user = User.register(UUID.randomUUID(), name, name + "@example.com", "not-used", CREATED);
        user.changeRole(role, CREATED);
        return users.saveAndFlush(user);
    }
}
