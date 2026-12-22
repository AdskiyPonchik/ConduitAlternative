-- article_id is null for a profile picture.
CREATE TABLE images (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL,
    article_id UUID,
    content_type VARCHAR(20) NOT NULL,
    content BYTEA NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_images_owner
        FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_images_article
        FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE,
    CONSTRAINT ck_images_content_type CHECK (content_type IN ('image/jpeg', 'image/png')),
    CONSTRAINT ck_images_content_size CHECK (octet_length(content) BETWEEN 1 AND 2097152)
);

CREATE INDEX ix_images_article_id ON images(article_id, created_at, id);

-- One stored profile picture per account.
CREATE UNIQUE INDEX ux_images_profile_owner ON images(owner_id) WHERE article_id IS NULL;
CREATE INDEX ix_images_owner_id ON images(owner_id);
