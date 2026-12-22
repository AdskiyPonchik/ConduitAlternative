package de.conduit.articles;

import de.conduit.articles.dto.ArticleListView;
import de.conduit.articles.dto.SearchArticlesQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static de.conduit.security.JwtPrincipals.viewerId;

@RestController
@RequestMapping("/api/search")
@Tag(name = "Search")
public class ArticleSearchController {
    private final ArticleService articles;

    public ArticleSearchController(ArticleService articles) {
        this.articles = articles;
    }

    @GetMapping({"", "/"})
    @Operation(summary = "Search articles by keywords in title, description, body and tags")
    public ArticleListView search(
            @RequestParam(name = "query", defaultValue = "") String query,
            @RequestParam(name = "limit", defaultValue = "20") int limit,
            @RequestParam(name = "offset", defaultValue = "0") int offset,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return articles.search(SearchArticlesQuery.parse(query, limit, offset), viewerId(jwt));
    }
}
