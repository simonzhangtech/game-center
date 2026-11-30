# Game Center

A Java 21 and Spring Boot 4.2.0 application built as a single Maven module. It uses DDD layers and integrates MySQL, Spring Data JPA, Redis/Lettuce, Caffeine, Spring Cache, Flyway, and Actuator.

## Project structure

```text
game-center
├── pom.xml                              Single Maven module and executable JAR
└── src/
    ├── main/
    │   ├── java/com/gamecenter/
    │   │   ├── GameCenterApplication.java Application entry point
    │   │   ├── common/
    │   │   │   ├── config/caffeine/      Shared Caffeine configuration
    │   │   │   ├── exception/            Global exception handling and shared exception support
    │   │   │   └── util/                 Reusable utility functions
    │   │   ├── domain/
    │   │   │   └── game/
    │   │   │       ├── model/            Game aggregates and business rules
    │   │   │       ├── repository/       Game repository contracts
    │   │   │       ├── service/          Game domain services
    │   │   │       └── exception/        Game domain exceptions
    │   │   ├── application/
    │   │   │   ├── manager/              Business orchestration and transactions
    │   │   │   └── game/dto/             Game application results
    │   │   ├── infrastructure/           JPA repositories and component configuration
    │   │   └── interfaces/
    │   │       ├── request/              HTTP request bodies
    │   │       ├── response/             HTTP response bodies
    │   │       └── rest/                 Controllers and request validation
    │   └── resources/                    Environment configuration and database migrations
    └── test/                             Automated tests and test configuration
```

DDD layers are organized as Java packages. Domain logic belongs in `domain`, use case orchestration and transaction boundaries in `application.manager`, database and middleware adapters in `infrastructure`, and HTTP adapters in `interfaces`. Domain services live under their respective business domains, such as `domain.game.service.GameService`. The `GameManager` coordinates game use cases, transactions, and application DTO mapping. Caching annotations belong on repository implementation methods. Domain services operate on aggregates and repository contracts. JPA entities are separate from domain models, and domain code has no Spring, JPA, or Redis dependencies. `DomainServiceConfiguration` registers domain services as Spring beans.

The dependency conventions are `interfaces → application.manager → domain.<business>.service` and `infrastructure → domain`, with the application entry point assembling the components. These boundaries are maintained by code conventions within the single module. Request bodies belong in `interfaces.request`, and response bodies belong in `interfaces.response`. Controllers call managers and map application results such as `GameResult` to HTTP responses such as `GameResponse`.

The `common` package groups application-wide support. Caffeine configuration lives in `common.config.caffeine.CaffeineConfiguration`. Global HTTP exception handling lives in `common.exception`, while reusable, stateless utilities belong in `common.util`. Add utility implementations when needed. Business-specific exceptions such as `GameNotFoundException` stay with their business domains, and business rules stay in the domain layer. Project documentation, comments, validation messages, exception messages, and test fixtures use English.

## Local startup

Install JDK 21 or later and Docker Compose. The project includes Maven Wrapper, so no separate Maven installation is required. The first build needs network access to download dependencies.

```bash
# Start MySQL 8.4 and Redis 7.4 for local development.
docker compose up -d --wait

# Build the application and run automated tests.
./mvnw clean verify

# Start with the default dev configuration.
java -jar target/game-center-0.0.1-SNAPSHOT.jar
```

On Windows, use `mvnw.cmd`. You can also import the root `pom.xml` into an IDE and run `GameCenterApplication`.

Development defaults match `compose.yml`: MySQL at `localhost:3306/game_center`, username `game_center`, password `game_center_dev`, and Redis at `localhost:6379` without a password. Override these values through environment variables when using existing services. A Compose `.env` file configures containers only; export the corresponding variables before starting the Java process as well.

If the default ports are occupied, start the services with `MYSQL_PORT=13306 REDIS_PORT=16379 docker compose up -d --wait`. Start the application with `MYSQL_URL='jdbc:mysql://localhost:13306/game_center?serverTimezone=UTC&sslMode=DISABLED&allowPublicKeyRetrieval=true'` and `REDIS_PORT=16379`. `MYSQL_PORT` controls the Compose port mapping only; the application reads its database port from `MYSQL_URL`.

Flyway creates the `games` table on first startup, and JPA validates the schema with `ddl-auto=validate`. Business table primary keys use Java `Long` and MySQL `BIGINT` with database identity generation (`AUTO_INCREMENT`). New aggregates have a null ID until persisted, and API responses expose numeric IDs. Every business table must include a `created_at TIMESTAMP(6) NOT NULL` creation timestamp. The domain model supplies this value, and timestamps are stored in UTC. Include the same field in future table creation scripts. Add schema changes as new migrations such as `V2__*.sql`; keep applied migrations immutable and use migrations for schema changes.

## Environment configuration

Runtime configuration lives in `src/main/resources/`:

```text
application.yml                  Default environment and shared application/component settings
application-dev.yml              Development connection imports and logging overrides
application-test.yml             Test deployment connection imports and logging overrides
application-prod.yml             Production connection imports and logging overrides
config/
├── dev/{mysql,redis}.yml         Development connections
├── test/{mysql,redis}.yml        Test deployment connections
└── prod/{mysql,redis}.yml        Production connections
```

`application.yml` uses `spring.profiles.active: ${APP_ENV:dev}` to select `application-dev.yml`, `application-test.yml`, or `application-prod.yml`. The default is `dev`. Each environment file imports its own `config/<environment>/mysql.yml` and `config/<environment>/redis.yml` files and supplies logging overrides.

Shared settings for the application name, HTTP server, graceful shutdown, MySQL driver and connection pool, Redis client and connection pool, JPA, caching, Flyway, JSON, logging, and health checks are grouped in `application.yml`. Properties with the same prefix share one configuration block. The `config/` directory contains only environment directories with MySQL and Redis connection overrides.

The standard Spring environment variable `SPRING_PROFILES_ACTIVE` takes precedence over `APP_ENV`. The command-line option `--spring.profiles.active` can override both. No environment selection variable is needed for the default development setup.

To select production explicitly:

```bash
export APP_ENV=prod
export MYSQL_URL='jdbc:mysql://mysql.example:3306/game_center?serverTimezone=UTC&sslMode=VERIFY_IDENTITY'
export MYSQL_USERNAME='game_center'
export MYSQL_PASSWORD='replace-with-secret'
export REDIS_HOST='redis.example'
export REDIS_PASSWORD='replace-with-secret'
java -jar target/game-center-0.0.1-SNAPSHOT.jar
```

For a test deployment, use `APP_ENV=test java -jar target/game-center-0.0.1-SNAPSHOT.jar` or set `SPRING_PROFILES_ACTIVE=test`. Select one deployment environment at a time. Both `test` and `prod` require a database URL, database username and password, Redis host, and Redis password; they have no default credentials.

| Environment variable | Purpose | Default |
| --- | --- | --- |
| `APP_ENV` | Select `dev`, `test`, or `prod` | `dev` |
| `SPRING_PROFILES_ACTIVE` | Standard Spring profile selection; overrides `APP_ENV` | Unset |
| `SERVER_PORT` | HTTP port | `8080` |
| `MYSQL_URL` / `MYSQL_USERNAME` / `MYSQL_PASSWORD` | Database connection | Local defaults in dev only |
| `MYSQL_POOL_MIN_IDLE` / `MYSQL_POOL_MAX_SIZE` | Database connection pool | `2` / `10` |
| `REDIS_HOST` / `REDIS_PORT` | Redis address | Host `localhost` in dev; port `6379` |
| `REDIS_USERNAME` / `REDIS_PASSWORD` | Redis ACL credentials | Optional username; empty default password in dev only |
| `REDIS_DATABASE` | Redis database index | `0` in dev/prod; `1` in test |
| `REDIS_SSL_ENABLED` | Redis TLS | `true` in prod; `false` in dev/test |
| `LOCAL_CACHE_TTL` | Lifetime of all Caffeine local cache entries | `10h` |
| `LOG_FILE` | Production log file | `logs/game-center.log` |

### Local caching

All local caches use the transaction-aware Caffeine manager defined in `common.config.caffeine.CaffeineConfiguration`. Shared settings remain in `application.yml`:

```yaml
spring:
  cache:
    type: caffeine
    cache-names: games,gameLists
    caffeine:
      spec: "maximumSize=1000,expireAfterWrite=${LOCAL_CACHE_TTL:10h}"
```

Caching annotations are placed on `JpaGameRepository`: `getById` uses `@Cacheable` with the `games` region, `getList` uses `@Cacheable` with the `gameLists` region, and `save` uses `@Caching` with `@CacheEvict` to evict the saved game and all list entries. Managers and domain services contain business logic only. Each region is bounded to 1000 entries. List names are normalized to domain enum keys before repository access, so equivalent names share an entry. New caches should use repository annotations and register their cache names in the shared configuration.

Entries expire 10 hours after being loaded; reads do not extend their lifetime. Each application instance owns its local cache, which is empty after a restart. Empty lists are cached, while missing games and query failures are not cached. Failed queries propagate the original exception and can be retried. Cache writes and evictions are deferred until transaction commit by `TransactionAwareCacheManagerProxy`; failed writes and rollbacks preserve existing entries and discard uncommitted cache writes. Cached domain results are immutable snapshots.

Redis remains available as a separate data-access component. Configure production MySQL TLS through `MYSQL_URL`; the example assumes the JVM trusts the server certificate.

## Example API

```bash
curl -i -X POST http://localhost:8080/api/games \
  -H 'Content-Type: application/json' \
  -d '{"name":"Example game"}'

# Replace <id> with the numeric ID returned by the create request.
curl http://localhost:8080/api/games/getById/<id>
curl http://localhost:8080/actuator/health
```

Creation returns `201` and a `Location` header pointing to `/api/games/getById/<id>`. Query method names and routes use the `get` prefix. A successful lookup returns `200`; missing games return `404`; invalid requests return `400`. Errors use Spring `ProblemDetail`. Actuator exposes only `health` and `info`, and configuration values are kept private.

The creation request accepts optional `image` (an image URL or path, up to 2048 characters), `description` (up to 2000 characters), `status`, `publishedAt`, and `releaseAt`. Timestamps use ISO 8601. New games default to `DRAFT`, with no publication or release timestamp, and are hidden from public lists. Image and description default to empty strings. `UPCOMING` and `RELEASED` games require a release timestamp. Set `publishedAt` to record its platform publication time; list membership is controlled by status. Popularity starts at zero and can be maintained by catalog imports or ranking jobs.

### Game lifecycle fields

| Database field | Purpose | Behavior |
| --- | --- | --- |
| `status` | Editorial lifecycle state | `DRAFT`, `UPCOMING`, `RELEASED`, or `ARCHIVED`; default `DRAFT` |
| `published_at` | Time the game becomes visible on the platform | Nullable publication metadata; does not filter or order the lists |
| `release_at` | Actual or planned release time | Independent of platform publication; required for `UPCOMING` and `RELEASED` |
| `created_at` | Database record creation time | Set when the record is created; preserved by migrations |

`DRAFT` and `ARCHIVED` games are excluded from every public list regardless of their timestamps. These fields are managed independently: creating a record does not publish or release a game.

### Game lists

Use one endpoint with the required `name` query parameter:

```bash
curl 'http://localhost:8080/api/games/getList?name=popular'
curl 'http://localhost:8080/api/games/getList?name=recently'
curl 'http://localhost:8080/api/games/getList?name=upcoming'
curl 'http://localhost:8080/api/games/getList?name=most-anticipated'
```

The endpoint has no request body. List names are case insensitive and trimmed. Missing, blank, or unsupported names return `400`. Successful requests return JSON arrays with at most 10 items; no matching games returns `[]`. Each native SQL query contains a fixed `LIMIT 10` after its `ORDER BY` clause; no pagination or offset parameters are used.

| List name | Selection and ordering |
| --- | --- |
| `popular` | `RELEASED` games; popularity descending, release time descending, then ID ascending; at most 10 items |
| `recently` | `UPCOMING` and `RELEASED` games; release time descending, then ID ascending; at most 10 items |
| `upcoming` | `UPCOMING` games; release time descending, then ID ascending; at most 10 items |
| `most-anticipated` | `UPCOMING` games; popularity descending, release time descending, then ID ascending; at most 10 items |

List selection uses status only. Release timestamps are used for ordering, with no comparisons against the current time. Future or null publication timestamps do not exclude eligible statuses. `DRAFT` and `ARCHIVED` games remain excluded. Both recently and upcoming lists are ordered by `release_at DESC, id ASC`, independently of platform publication and record creation times. On a local cache miss, the database selects the first 10 sorted results. Cache hits return the stored list without querying the database.

Each list item contains exactly these four fields:

```json
[
  {
    "id": 1,
    "name": "Example game",
    "image": "https://example.com/game.png",
    "description": "A short introduction to the game."
  }
]
```

Migration `V2__add_game_catalog_fields.sql` adds catalog metadata and indexes. Existing games retain their creation timestamps and use them as release times, with empty image/description values and zero popularity. Catalog content is stored in MySQL; the unified list endpoint returns an empty array until matching games are available.

Migration `V3__use_bigint_game_ids` is a Java Flyway migration that converts existing string game keys to generated `BIGINT` primary keys without deleting game content. Existing games receive new numeric IDs; use the new IDs in lookup requests. Applied migrations remain immutable. The migration supports MySQL and the H2 test database and rebuilds catalog indexes.

Migration `V4__add_game_publication_lifecycle` adds `status` and `published_at`, makes release time nullable for drafts, and rebuilds lifecycle query indexes. Existing games retain their numeric IDs and creation/release timestamps. To preserve existing visibility, their publication time is initialized from `created_at`, and status is backfilled as `UPCOMING` or `RELEASED` according to release time. Newly created records use draft defaults.

## Automated tests

The JUnit tests focus on domain rules, core caching behavior, and expected failure outcomes. They do not start Spring, connect to MySQL or Redis, or wait for real time to pass.

```bash
# Run the focused cache tests.
./mvnw -Dtest=JpaGameRepositoryCacheTest test

# Run all core tests and build the executable JAR.
./mvnw clean verify
```

`GameTest` covers domain validation, lifecycle defaults, and independent creation/publication/release timestamps. `JpaGameRepositoryCacheTest` applies the actual repository cache annotations using a lightweight AOP proxy, the shared Caffeine configuration, a repository stub, and a controllable ticker. It checks cache hits, category isolation, exact 10-hour expiry, empty lists, missing games, query failures and recovery, invalid names, saved-detail eviction, commit versus rollback, and exclusion of uncommitted cache writes. No application context or external service is started.

References: [Spring Boot external configuration](https://docs.spring.io/spring-boot/reference/features/external-config.html), [Spring Cache configuration](https://docs.spring.io/spring-boot/reference/io/caching.html), [Caffeine expiration](https://github.com/ben-manes/caffeine/wiki/Eviction).
