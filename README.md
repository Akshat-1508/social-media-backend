# Social Media Backend — Microservices Architecture

A production-style social media backend built with **Java, Spring Boot,
and MySQL**, composed of 8 independently deployable microservices
communicating through synchronous REST calls and asynchronous RabbitMQ
events, with Redis caching, JWT authentication, and API Gateway rate
limiting.

This project was built to demonstrate real distributed-systems patterns —
service discovery, event-driven architecture, fan-out feed generation,
and cache invalidation — rather than a single monolithic CRUD app.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Tech Stack](#tech-stack)
- [Services](#services)
- [Event-Driven Flow](#event-driven-flow)
- [Database Design](#database-design)
- [Getting Started](#getting-started)
- [API Reference](#api-reference)
- [Project Structure](#project-structure)
- [Key Design Decisions & Trade-offs](#key-design-decisions--trade-offs)
- [Known Limitations & Future Work](#known-limitations--future-work)

---

## Architecture Overview

```mermaid
graph TB
    Client[React Frontend / Client]
    Gateway[API Gateway :8080<br/>JWT Auth + Rate Limiting]
    Discovery[Discovery Server :8761<br/>Eureka Service Registry]

    Auth[Auth Service :8081]
    User[User Service :8082]
    Post[Post Service :8083]
    Engagement[Engagement Service :8084]
    Notification[Notification Service :8085]
    Feed[Feed Service :8086]

    AuthDB[(MySQL<br/>auth_service_db)]
    UserDB[(MySQL<br/>user_service_db)]
    PostDB[(MySQL<br/>post_service_db)]
    EngDB[(MySQL<br/>engagement_service_db)]
    NotifDB[(MySQL<br/>notification_service_db)]
    FeedDB[(MySQL<br/>feed_service_db)]
    Redis[(Redis Cache)]
    RabbitMQ{{RabbitMQ<br/>social.events exchange}}

    Client --> Gateway
    Gateway --> Auth
    Gateway --> User
    Gateway --> Post
    Gateway --> Engagement
    Gateway --> Feed

    Auth -.registers.-> Discovery
    User -.registers.-> Discovery
    Post -.registers.-> Discovery
    Engagement -.registers.-> Discovery
    Notification -.registers.-> Discovery
    Feed -.registers.-> Discovery
    Gateway -.registers.-> Discovery

    Auth --> AuthDB
    User --> UserDB
    Post --> PostDB
    Engagement --> EngDB
    Notification --> NotifDB
    Feed --> FeedDB
    Feed --> Redis

    Engagement -.REST call.-> Post
    Feed -.REST call.-> User

    Post -- post.created --> RabbitMQ
    Engagement -- post.liked / comment.added --> RabbitMQ
    User -- user.followed --> RabbitMQ

    RabbitMQ -- post.liked / comment.added / user.followed --> Notification
    RabbitMQ -- post.created / post.liked / comment.added --> Feed
```

**How to read this:** every box is a separately running Spring Boot
application with its own database. Solid arrows are direct calls (REST or
DB access). Dotted arrows are service registration with Eureka. The
diamond is the RabbitMQ message broker — services publish to it without
knowing who's listening, and consumers subscribe only to the event types
they care about.

---

## Tech Stack

| Category | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2.x |
| Build tool | Maven |
| Service discovery | Spring Cloud Netflix Eureka |
| API Gateway | Spring Cloud Gateway (reactive) |
| Inter-service calls | Spring Cloud LoadBalancer (`@LoadBalanced RestTemplate`) |
| Database | MySQL 8 (one schema per service) |
| ORM | Spring Data JPA / Hibernate |
| Caching | Redis + Spring Data Redis |
| Messaging | RabbitMQ + Spring AMQP (topic exchange) |
| Authentication | JWT (JJWT library) + Spring Security (BCrypt hashing) |
| Rate limiting | Bucket4j (token bucket algorithm) |
| Validation | Jakarta Bean Validation |
| Containerization | Docker + Docker Compose |

---

## Services

| Service | Port | Responsibility | Database |
|---|---|---|---|
| Discovery Server | 8761 | Service registry (Eureka) | — |
| API Gateway | 8080 | Single entry point, JWT validation, rate limiting, routing | — |
| Auth Service | 8081 | Registration, login, JWT issuing | `auth_service_db` |
| User Service | 8082 | Profiles, follow/unfollow | `user_service_db` |
| Post Service | 8083 | Post creation and retrieval | `post_service_db` |
| Engagement Service | 8084 | Likes, comments | `engagement_service_db` |
| Notification Service | 8085 | Event-driven notifications | `notification_service_db` |
| Feed Service | 8086 | Personalized ranked feed, fan-out, caching | `feed_service_db` + Redis |

Every service registers itself with Eureka on startup and is reachable
through the API Gateway at `http://localhost:8080/<service-name>/**`.

---

## Event-Driven Flow

```mermaid
sequenceDiagram
    participant U as User (via Gateway)
    participant E as Engagement Service
    participant P as Post Service
    participant MQ as RabbitMQ
    participant N as Notification Service
    participant F as Feed Service

    U->>E: POST /api/likes?postId=1&userId=2
    E->>P: GET /api/posts/1 (who's the author?)
    P-->>E: authorId = 1
    E->>E: Save like to DB
    E->>MQ: publish PostLikedEvent (routing key: post.liked)
    MQ-->>N: deliver to notification.post-liked.queue
    N->>N: Create notification for author (userId=1)
    MQ-->>F: deliver to feed.post-liked.queue
    F->>F: Bump score for all feed_entries with this postId
```

This illustrates the two communication styles used throughout the
project: a **synchronous REST call** (Engagement → Post, because the
author id is needed immediately) and **asynchronous events** (Engagement
→ RabbitMQ → Notification + Feed, because neither needs to block the
original request).

### Full event map

| Event | Published by | Consumed by | Purpose |
|---|---|---|---|
| `PostCreatedEvent` | Post Service | Feed Service | Fan out post into followers' feeds |
| `PostLikedEvent` | Engagement Service | Notification Service, Feed Service | Notify author; bump feed score |
| `CommentAddedEvent` | Engagement Service | Notification Service, Feed Service | Notify author; bump feed score |
| `UserFollowedEvent` | User Service | Notification Service | Notify the followed user |

All events flow through one topic exchange, `social.events`. Each
consumer declares its own dedicated queue bound to only the routing keys
it cares about — producers never know who (if anyone) is listening.

---

## Database Design

Each service owns its own MySQL schema. There are **no foreign keys
across services** — cross-service references (e.g., `authorId`,
`ownerUserId`) are plain numeric ids trusted to be correct because the
originating service (usually Auth Service) issued them. Consistency
across services is maintained at the application layer via JWTs (proving
identity) and RabbitMQ events (propagating changes), not database
constraints.

```mermaid
erDiagram
    USERS_AUTH ||--o{ PROFILES : "referenced by authUserId"
    PROFILES ||--o{ FOLLOWS : "referenced by followerId/followeeId"
    USERS_AUTH ||--o{ POSTS : "referenced by authorId"
    POSTS ||--o{ LIKES : "referenced by postId"
    POSTS ||--o{ COMMENTS : "referenced by postId"
    POSTS ||--o{ FEED_ENTRIES : "referenced by postId"
    USERS_AUTH ||--o{ NOTIFICATIONS : "referenced by recipientId"

    USERS_AUTH {
        bigint id PK
        varchar email
        varchar password_hash
    }
    PROFILES {
        bigint id PK
        bigint auth_user_id "logical FK, no DB constraint"
        varchar username
        varchar bio
    }
    FOLLOWS {
        bigint follower_id PK
        bigint followee_id PK
    }
    POSTS {
        bigint id PK
        bigint author_id "logical FK, no DB constraint"
        varchar content
    }
    LIKES {
        bigint post_id PK
        bigint user_id PK
    }
    COMMENTS {
        bigint id PK
        bigint post_id "logical FK"
        bigint user_id "logical FK"
    }
    FEED_ENTRIES {
        bigint id PK
        bigint owner_user_id
        bigint post_id "logical FK"
        double score
    }
    NOTIFICATIONS {
        bigint id PK
        bigint recipient_id "logical FK"
        bigint actor_id "logical FK"
        varchar type
    }
```

Dashed relationships in the diagram above are **logical only** — every
"FK" here is a plain column, not a database-enforced foreign key, since
each entity lives in a physically separate MySQL schema.

---

## Getting Started

### Prerequisites
- Java 17 (JDK)
- Maven
- Docker Desktop

### 1. Start infrastructure
```bash
docker-compose up -d
```
This starts MySQL (with all 6 service databases pre-created), RabbitMQ,
and Redis.

### 2. Start services, in this order
Service discovery must come up first; everything else depends on it.
```bash
# Terminal 1
cd discovery-server && mvn spring-boot:run

# Terminal 2 (wait for discovery-server to fully start first)
cd api-gateway && mvn spring-boot:run

# Terminals 3-8
cd auth-service && mvn spring-boot:run
cd user-service && mvn spring-boot:run
cd post-service && mvn spring-boot:run
cd engagement-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
cd feed-service && mvn spring-boot:run
```

### 3. Verify
- Eureka dashboard: `http://localhost:8761` — all 7 application services
  should appear registered within ~30 seconds
- RabbitMQ management UI: `http://localhost:15672` (guest/guest)
- Gateway health: `http://localhost:8080/actuator/health`

### 4. Try it end-to-end
```bash
# Register
curl -X POST http://localhost:8080/auth-service/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"password123"}'

# Log in (copy the accessToken from the response)
curl -X POST http://localhost:8080/auth-service/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"demo@example.com","password":"password123"}'

# Use the token for any authenticated request
curl http://localhost:8080/user-service/api/profiles/testuser \
  -H "Authorization: Bearer <paste token here>"
```

---

## API Reference

### Auth Service (`/auth-service`)
| Method | Path | Auth required | Description |
|---|---|---|---|
| POST | `/api/auth/register` | No | Create account, returns JWT |
| POST | `/api/auth/login` | No | Returns JWT |

### User Service (`/user-service`)
| Method | Path | Description |
|---|---|---|
| POST | `/api/profiles` | Create profile |
| GET | `/api/profiles/{username}` | Get profile + follower/following counts |
| POST | `/api/follows?followerId=&followeeId=` | Follow a user |
| DELETE | `/api/follows?followerId=&followeeId=` | Unfollow |
| GET | `/api/follows/followers/{userId}` | List follower ids |

### Post Service (`/post-service`)
| Method | Path | Description |
|---|---|---|
| POST | `/api/posts` | Create a post |
| GET | `/api/posts/{id}` | Get one post |
| GET | `/api/posts/by-author/{authorId}?page=&size=` | Paginated posts by author |

### Engagement Service (`/engagement-service`)
| Method | Path | Description |
|---|---|---|
| POST | `/api/likes?postId=&userId=` | Like a post |
| DELETE | `/api/likes?postId=&userId=` | Unlike |
| GET | `/api/likes/count/{postId}` | Like count |
| POST | `/api/comments` | Add a comment |
| GET | `/api/comments/by-post/{postId}?page=&size=` | Paginated comments |

### Notification Service (`/notification-service`)
| Method | Path | Description |
|---|---|---|
| GET | `/api/notifications/{recipientId}?page=&size=` | Paginated notifications |

### Feed Service (`/feed-service`)
| Method | Path | Description |
|---|---|---|
| GET | `/api/feed/{userId}?cursor=` | Cursor-paginated personalized feed |

All endpoints except `/auth-service/api/auth/**` require an
`Authorization: Bearer <token>` header when called through the Gateway.

---

## Project Structure

```
social-media-backend/
├── docker-compose.yml
├── mysql-init/
│   └── 01-init-databases.sql
├── discovery-server/
├── api-gateway/
│   └── src/main/java/.../
│       ├── filter/
│       │   ├── JwtAuthenticationFilter.java
│       │   └── RateLimitingFilter.java
│       └── security/JwtUtil.java
├── auth-service/
│   └── src/main/java/.../
│       ├── entity/User.java
│       ├── repository/UserRepository.java
│       ├── security/JwtUtil.java
│       ├── config/SecurityConfig.java
│       ├── service/AuthService.java
│       └── controller/AuthController.java
├── user-service/
│   └── src/main/java/.../
│       ├── entity/{Profile,Follow}.java
│       ├── repository/
│       ├── service/{ProfileService,FollowService}.java
│       └── controller/{ProfileController,FollowController}.java
├── post-service/
├── engagement-service/
│   └── src/main/java/.../
│       ├── dto/PostSummary.java   # for cross-service REST calls
│       └── config/RestTemplateConfig.java
├── notification-service/
│   └── src/main/java/.../
│       ├── event/                  # local copies of event classes
│       └── listener/EventListener.java
└── feed-service/
    └── src/main/java/.../
        ├── entity/FeedEntry.java
        ├── service/{ScoringService,CursorUtil,FeedService}.java
        ├── listener/{PostCreatedListener,EngagementListener}.java
        └── config/{RabbitMQConfig,RedisConfig}.java
```

Each service follows the same internal layering: `entity` (DB tables) →
`repository` (data access) → `service` (business logic) → `controller`
(HTTP layer), with `config`, `dto`, and `event`/`listener` packages as
needed per service.

---

## Key Design Decisions & Trade-offs

- **Fan-out-on-write for feeds** — when a post is created, a row is
  inserted into every follower's personal feed table immediately, making
  feed *reads* a single fast indexed query at the cost of heavier
  *writes*. Chosen because feeds are read far more often than posts are
  created.
- **Cursor pagination over offset pagination** — the feed endpoint pages
  using an opaque `(score, id)` cursor rather than `page=N`, which stays
  fast at any depth and doesn't break when new items are inserted
  mid-scroll (unlike `OFFSET`, which gets slower and can skip/duplicate
  items as data changes).
- **Redis caches only the first feed page**, with a 2-minute TTL and
  proactive invalidation on new posts — balances freshness against read
  speed for the page requested most often (every app open).
- **Sync REST calls only when data is needed immediately** (e.g.,
  Engagement Service asking Post Service who authored a post before
  publishing an event); everything else is async via RabbitMQ, so one
  slow/down service doesn't block another's response.
- **One RabbitMQ queue per event type per consumer**, each bound to a
  typed `@RabbitListener` parameter, rather than one shared queue with a
  manual class-name mapping — avoids a real bug hit during development
  (Spring AMQP's `__TypeId__` header referencing a producer's package that
  doesn't exist on the consumer's classpath).
- **JWT validation centralized at the API Gateway**, not duplicated in
  every service — the Gateway verifies the token once and forwards a
  trusted `X-User-Id` header downstream.

---

## Known Limitations & Future Work

- Individual services don't yet enforce that requests came through the
  Gateway (i.e., they could still be called directly, bypassing JWT
  checks, if their ports are reachable) — would add network-level
  restrictions or service-to-service auth in a production deployment.
- Rate limiting state is in-memory per Gateway instance — would move to
  Redis-backed buckets to work correctly across multiple Gateway
  instances.
- No circuit breakers (e.g., Resilience4j) around synchronous
  inter-service REST calls yet — a slow/down Post Service currently
  blocks Engagement Service's like/comment endpoints.
- `ddl-auto: update` is used for schema management — a production system
  would use Flyway or Liquibase migrations instead.
- No automated tests yet.
- Frontend not yet built (planned).

---

## License

This is a personal portfolio project, built for learning and
demonstration purposes.
