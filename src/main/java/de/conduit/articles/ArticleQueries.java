package de.conduit.articles;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class ArticleQueries {
    private final EntityManager entityManager;

    public ArticleQueries(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    long count(ArticleFilter filter) {
        Number total = (Number) filteredQuery(
                "select count(*)", Long.class, filter, ""
        ).getSingleResult();
        return total.longValue();
    }


    List<Article> findPage(ArticleFilter filter, int limit, int offset) {
        List<UUID> ids = filteredQuery(
                "select a.id", UUID.class, filter,
                " order by a.created_at desc, a.id desc"
        )
                .setFirstResult(offset)
                .setMaxResults(limit)
                .getResultList();
        if (ids.isEmpty()) {
            return List.of();
        }

        List<Article> loaded = entityManager.createQuery("""
                        select distinct a from Article a left join fetch a.tags
                        where a.id in :ids
                        """, Article.class)
                .setParameter("ids", ids)
                .getResultList();

        var byId = loaded.stream()
                .collect(Collectors.toMap(Article::getId, Function.identity()));
        return ids.stream()
                .map(byId::get)
                .filter(Objects::nonNull)
                .toList();
    }

    private Query filteredQuery(
            String selection, Class<?> resultType, ArticleFilter filter, String ordering
    ) {
        String sql = selection + " from articles a where 1 = 1";
        if (filter.tag() != null) {
            sql += """
                     and exists (
                        select 1 from article_tags t
                        where t.article_id = a.id and t.tag = :tag
                     )
                    """;
        }
        if (filter.authorId() != null) {
            sql += " and a.author_id = :authorId";
        }
        if (filter.favoritedById() != null) {
            sql += """
                     and exists (
                        select 1 from article_favorites f
                        where f.article_id = a.id and f.user_id = :favoritedById
                     )
                    """;
        }

        if (filter.followedById() != null) {
            sql += """
                     and exists (
                        select 1 from user_follows f
                        where f.followed_id = a.author_id and f.follower_id = :followedById
                     )
                    """;
        }

        // strpos() treats "%" and "_" as ordinary characters, unlike LIKE.
        for (int i = 0; i < filter.keywords().size(); i++) {
            sql += """
                     and (
                        strpos(lower(a.title), :keyword%1$d) > 0
                        or strpos(lower(a.description), :keyword%1$d) > 0
                        or strpos(lower(a.body), :keyword%1$d) > 0
                        or exists (
                            select 1 from article_tags k
                            where k.article_id = a.id and strpos(lower(k.tag), :keyword%1$d) > 0
                        )
                     )
                    """.formatted(i);
        }

        Query query = entityManager.createNativeQuery(sql + ordering, resultType);
        if (filter.tag() != null) {
            query.setParameter("tag", filter.tag());
        }
        if (filter.authorId() != null) {
            query.setParameter("authorId", filter.authorId());
        }
        if (filter.favoritedById() != null) {
            query.setParameter("favoritedById", filter.favoritedById());
        }
        if (filter.followedById() != null) {
            query.setParameter("followedById", filter.followedById());
        }
        for (int i = 0; i < filter.keywords().size(); i++) {
            query.setParameter("keyword" + i, filter.keywords().get(i));
        }
        return query;
    }
}
