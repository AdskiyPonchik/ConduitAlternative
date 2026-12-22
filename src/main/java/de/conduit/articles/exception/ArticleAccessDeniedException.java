package de.conduit.articles.exception;

public class ArticleAccessDeniedException extends RuntimeException {
    public ArticleAccessDeniedException() {
        super("Only the author or an administrator can change or delete this article");
    }
}
