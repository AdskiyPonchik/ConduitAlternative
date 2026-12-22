# ConduitAlternative

A Conduit / RealWorld-style publishing app built with Java, Spring Boot and Vue. I use this project to learn Spring by rebuilding the backend of an earlier .NET application and connecting it to a Vue client.

Users can write articles with images, leave comments, save favorites and follow other authors. Moderators and administrators manage content. The personal feed shows articles from followed authors.

## Stack

- Java 21, Spring Boot 4.1.4, Maven Wrapper
- Spring MVC, Spring Security and JWT authentication
- Spring Data JPA / Hibernate, PostgreSQL 16, Flyway
- Vue 3, TypeScript, Pinia, Vue Router and Vite
- JUnit Jupiter, Testcontainers and Vitest

## Run locally

You need JDK 21, Docker, Node.js 24 or newer, and pnpm 10.17.1. Maven is downloaded by the wrapper. An existing PostgreSQL 16 instance can replace the database container below; backend tests still need Docker.

### 1. Start PostgreSQL

From the repository root:

```sh
docker run --name conduit-postgres \
  -e POSTGRES_DB=conduit \
  -e POSTGRES_USER=conduit \
  -e POSTGRES_PASSWORD=conduit \
  -p 127.0.0.1:5434:5432 \
  -v conduit-postgres-data:/var/lib/postgresql/data \
  -d postgres:16-alpine
```

The host port is 5434, so the container does not collide with another PostgreSQL on 5432. These credentials are for local development. On later runs, start the existing container with `docker start conduit-postgres`.

### 2. Configure the backend

Copy `.env.example` to `.env` in the repository root and replace its placeholders. The backend reads it as a properties file:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5434/conduit
spring.datasource.username=conduit
spring.datasource.password=conduit
CONDUIT_JWT_SECRET=replace-with-a-base64-key
```

Generate a signing key and paste its output in place of `replace-with-a-base64-key`:

```sh
openssl rand -base64 32
```

`.env` is ignored by Git. Flyway applies the database migrations at startup; Hibernate validates the resulting schema.

### 3. Start the backend

Run from the repository root so the application can find `.env`:

```sh
./mvnw spring-boot:run
```

The API is available at `http://localhost:8080/api`. Browse the endpoints at [Swagger UI](http://localhost:8080/swagger-ui/index.html); the OpenAPI document is at [api-docs](http://localhost:8080/v3/api-docs).

### 4. Start the frontend

In a second terminal:

```sh
cd frontend
pnpm install --frozen-lockfile
pnpm dev
```

Open [localhost:4173](http://localhost:4173). Vite forwards `/api` requests to `http://127.0.0.1:8080`, so the default setup needs no frontend environment file.

If the backend runs elsewhere, create `frontend/.env.local` with `VITE_API_PROXY_TARGET=http://host:port` and restart Vite. Leave `VITE_API_HOST` unset for this proxy setup.

## API

| Area | Endpoints |
| --- | --- |
| Accounts | `POST /api/users`, `POST /api/users/login`, `GET/PUT /api/user` |
| Profiles | `GET /api/profiles/{username}`, `POST/DELETE /api/profiles/{username}/follow` |
| Articles | `GET/POST /api/articles`, `GET/PUT/DELETE /api/articles/{slug}` |
| Feed | `GET /api/articles/feed` |
| Favorites | `POST/DELETE /api/articles/{slug}/favorite` |
| Comments | `GET/POST /api/articles/{slug}/comments`, `DELETE /api/articles/{slug}/comments/{id}` |
| Tags | `GET /api/tags` |
| Search | `GET /api/search?query=...` |
| Roles | `PUT /api/user/{username}/role` |
| Images | `GET/DELETE /api/images/{id}`, `POST /api/images`, `POST /api/images/articles/{slug}`, `DELETE /api/images/profiles/{username}` |

Search returns articles that contain every word of the query in the title, description, body or tags. It ignores case and matches parts of words.

Article lists accept `tag`, `author`, `favorited`, `limit` and `offset`. Public reads work without a token; writing content and reading the personal feed require authentication. An article can be edited or deleted by its author or an administrator. A comment can be deleted by its author, a moderator or an administrator.

### Roles

Every new account has the role `User`. An administrator assigns `User`, `Moderator` or `Admin` on the Admin page or with `PUT /api/user/{username}/role` and the body `{"user":{"role":"Moderator"}}`. Roles are read from the database for each check, so a change also applies to tokens issued earlier. Administrators cannot change their own role, which keeps at least one administrator.

To create the first administrator, register an account, set `CONDUIT_ADMIN_USERNAME=<username>` in `.env` and restart the backend. The setting has no effect once an administrator exists.

### Images

Uploads are multipart forms with one `file` field: JPEG or PNG, at most 2 MB, checked by the file's first bytes. `POST /api/images` replaces the caller's profile picture. `POST /api/images/articles/{slug}` attaches an image to an existing article; its address is listed in `article.images` and can be used in the Markdown text. Deleting an article deletes its images. One account can store 100 images.

Files are stored in PostgreSQL. This keeps them in the same transaction and backup as the rest of the data, at the cost of a larger database. Images are not resized, and metadata such as a photo's location is not removed.

For example, registration expects a `user` wrapper:

```sh
curl -i http://localhost:8080/api/users \
  -H 'Content-Type: application/json' \
  -d '{"user":{"username":"reader","email":"reader@example.com","password":"local-test-password-123"}}'
```

The response contains `user.token`. Send it in the `Authorization` header on subsequent requests:

```http
Authorization: Token <JWT>
```

`Bearer <JWT>` also works. In Swagger's **Authorize** dialog, enter the complete header value, including `Token` or `Bearer`. Tokens expire after 15 minutes by default; there is no refresh-token flow.

## Tests and builds

Backend, from the repository root:

```sh
./mvnw test
./mvnw package
```

Database tests start their own PostgreSQL container through Testcontainers. You do not need to start the application or the development database first. Docker must be running; the first test run may download the database image. `package` also runs the tests and produces `target/conduit-backend-0.0.1-SNAPSHOT.jar`.

Frontend, from `frontend/` (type checking also checks the browser tests):

```sh
pnpm test:unit
pnpm type-check
pnpm build
```

The frontend build goes to `frontend/dist`. It is not bundled into the backend JAR. Deployment needs a web server for the frontend and routing for `/api`; the Vite development proxy is not part of the production build.

## Browser tests and CI

The Playwright suite starts a real Spring Boot application and a disposable PostgreSQL 16 container. From `frontend/`:

```sh
pnpm exec playwright install chromium
pnpm test:e2e
```

Docker must be reachable. Test servers use ports 18080 and 14173 and never reuse a running development server. See [verification](docs/verification.md) for the scenarios and commands.

GitHub Actions runs backend verification, frontend checks/build and then browser tests on pushes and pull requests. The workflow does not deploy the app.

## Demo environment

The optional `demo` Spring profile provides fifteen sample articles, authors, comments, favorites, follows and configurable request limits. It requires a dedicated database with a name ending in `_demo` and an explicit database-name confirmation. Ordinary startup preserves visitor changes; restoring the dataset is a separate, non-web maintenance command.

See [demo setup and reset policy](docs/demo.md) before enabling this profile. [Implementation notes](docs/completion-notes.md) explain request ordering, sessions, drafts and demo safeguards. Normal application startup does not seed content. Deployment configuration is not included.

## Code layout

```text
src/main/java/de/conduit/
  users/          accounts, roles, profiles and follows
  articles/       articles, tags, favorites and feed queries
  comments/       comments and their permissions
  images/         profile pictures and article images
  security/       password hashing, JWT and access rules
  config/         shared configuration
  demo/           opt-in demo initialization, metadata and request limits
src/main/resources/db/migration/
                  versioned SQL migrations
src/test/java/    backend tests
frontend/         Vue client
```

Controllers handle HTTP and request/response models. Services coordinate application rules and transactions. JPA repositories and query components handle persistence. The database schema is maintained through Flyway migrations.
