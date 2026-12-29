# Pulse — Full-Stack Social Media Platform (Microservices)

A full-stack social media web app built from scratch with **Java 17, Spring Boot 4.1, React, TypeScript, MySQL, RabbitMQ, Redis, Docker, and Caddy**.

It is designed around **8 independent backend microservices** plus a **Swiss/editorial React frontend**, deployed online on **Microsoft Azure**.

---

> ### ⚠️ Live Demo Status Notice
> **Live Frontend:** https://app.20-244-23-105.sslip.io  
> **Live API Gateway:** https://api.20-244-23-105.sslip.io
>
> **Important:** This project is hosted on **Microsoft Azure (for Students)**, which runs on limited free cloud credits. To keep costs low and make those credits last longer, the owner **sometimes explicitly shuts down (stops) the Azure VM** when the app is not actively being demoed.
>
> If the live link is temporarily unavailable, **it is not because of a bug or broken code** — the server has simply been paused intentionally to save credits. You can always run the entire stack locally using the steps below.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [How the Workflows Work](#how-the-workflows-work)
- [Services Breakdown](#services-breakdown)
- [Tech Stack](#tech-stack)
- [Security & Reliability Highlights](#security--reliability-highlights)
- [Journey: From Scratch to Production](#journey-from-scratch-to-production)
- [Project Structure](#project-structure)
- [API Reference](#api-reference)
- [Testing](#testing)
- [Run Locally](#run-locally)
- [Deployment on Azure (Docker Compose + Caddy)](#deployment-on-azure-docker-compose--caddy)

---

## Architecture Overview

Every box below runs as its own container inside Docker Compose. Only **Caddy** (ports `80` and `443`) is exposed to the internet — all backend services, databases, Redis, and RabbitMQ stay safely inside the private Docker network.

```mermaid
graph TB
    User["Browser / User"]
    Caddy["Caddy Reverse Proxy (:80 / :443)<br/>Automatic Free HTTPS"]

    subgraph FrontendLayer["Frontend"]
        FE["React + Vite + Tailwind<br/>Served by Nginx (:80)"]
    end

    subgraph Core["Spring Cloud Infrastructure"]
        GW["API Gateway (:8080)<br/>JWT Auth + Rate Limiting + CORS"]
        Eureka["Discovery Server (:8761)<br/>Netflix Eureka"]
    end

    subgraph Microservices["Domain Microservices"]
        Auth["Auth Service (:8081)<br/>Register / Login / JWT"]
        UserSvc["User Service (:8082)<br/>Profiles & Follows"]
        Post["Post Service (:8083)<br/>Posts CRUD & Paging"]
        Eng["Engagement Service (:8084)<br/>Likes & Comments"]
        Notif["Notification Service (:8085)<br/>Alerts & History"]
        Feed["Feed Service (:8086)<br/>Ranked Fan-out Feed"]
    end

    subgraph Data["Data & Messaging"]
        MySQL[("MySQL 8.0<br/>6 Separate Schemas")]
        MQ{{"RabbitMQ 3.13<br/>Topic Exchange: social.events"}}
        Redis[("Redis 7<br/>First-Page Feed Cache")]
    end

    User -->|HTTPS| Caddy
    Caddy -->|app domain| FE
    Caddy -->|api domain| GW

    FE -->|REST + Bearer JWT| GW
    GW --> Auth
    GW --> UserSvc
    GW --> Post
    GW --> Eng
    GW --> Notif
    GW --> Feed

    GW -.discovers.-> Eureka
    Auth -.registers.-> Eureka
    UserSvc -.registers.-> Eureka
    Post -.registers.-> Eureka
    Eng -.registers.-> Eureka
    Notif -.registers.-> Eureka
    Feed -.registers.-> Eureka

    Auth --> MySQL
    UserSvc --> MySQL
    Post --> MySQL
    Eng --> MySQL
    Notif --> MySQL
    Feed --> MySQL
    Feed --> Redis

    Eng -.sync REST: verify post.-> Post
    Feed -.sync REST: followers / posts.-> UserSvc
    Feed -.sync REST: backfill posts.-> Post

    Post -- "post.created" --> MQ
    Eng -- "post.liked / comment.added" --> MQ
    UserSvc -- "user.followed / user.unfollowed" --> MQ

    MQ -- "post.liked / comment.added / user.followed" --> Notif
    MQ -- "post.created / post.liked / comment.added<br/>user.followed / user.unfollowed" --> Feed
```

---

## How the Workflows Work

### 1. Request Entry & Security (Every API Call)
1. The browser calls the **API Gateway** with `Authorization: Bearer <token>`.
2. `JwtAuthenticationFilter` **removes any fake `X-User-Id` header** sent by the client.
3. For protected routes, it validates the JWT **once**, extracts `userId`, and attaches a trusted `X-User-Id` header.
4. `RateLimitingFilter` checks Bucket4j limits (`120 req/min` for logged-in users, `30 req/min` for anonymous IPs).
5. The Gateway routes the request to the right microservice via Eureka.

### 2. Follow Backfill & Unfollow Cleanup
When you follow someone, their recent posts immediately appear in your feed. When you unfollow, their posts are cleaned out.

```mermaid
sequenceDiagram
    participant C as React Frontend
    participant GW as API Gateway
    participant U as User Service
    participant MQ as RabbitMQ
    participant F as Feed Service
    participant P as Post Service
    participant R as Redis
    participant N as Notification Service

    C->>GW: POST /user-service/api/follows?followeeId=5
    GW->>U: Forward with trusted X-User-Id
    U->>U: Verify target exists & save follow
    U->>MQ: Publish user.followed
    MQ-->>N: Create "You have a new follower" notification
    MQ-->>F: Deliver to feed.user-followed.queue
    F->>P: GET /api/posts/by-author/5?page=0&size=20
    P-->>F: Return recent posts
    F->>F: Insert missing posts into feed_entries
    F->>R: Delete cached feed:<followerId>:first
```

### 3. Creating a Post & Fan-Out-on-Write
When someone publishes a post, it is written once to `post_service_db`, and then **fanned out asynchronously** into the feed of the **author + all their followers**.

### 4. Liking / Commenting & Feed Ranking
```mermaid
sequenceDiagram
    participant C as React Frontend
    participant E as Engagement Service
    participant P as Post Service
    participant MQ as RabbitMQ
    participant N as Notification Service
    participant F as Feed Service
    participant R as Redis

    C->>E: POST /api/likes?postId=10
    E->>P: GET /api/posts/10 (validate BEFORE saving)
    P-->>E: authorId = 5
    E->>E: Save like to MySQL
    E->>MQ: Publish post.liked
    MQ-->>N: Notify author (skips self-likes)
    MQ-->>F: Bulk bump score (+5 like / +8 comment)
    F->>R: Invalidate affected users' first-page cache
```

---

## Services Breakdown

| Service | Port | Responsibility | Database Schema |
|---|---:|---|---|
| **Discovery Server** | `8761` | Eureka service registry | — |
| **API Gateway** | `8080` | Routing, CORS, JWT check, `X-User-Id` injection, Bucket4j rate limiting | — |
| **Auth Service** | `8081` | Registration, login, BCrypt password hashing, JWT issuing | `auth_service_db` |
| **User Service** | `8082` | Profiles, follow/unfollow graph, follower lookups | `user_service_db` |
| **Post Service** | `8083` | Post creation, retrieval, paginated posts by author | `post_service_db` |
| **Engagement Service** | `8084` | Likes, unlikes, like counts, paginated comments | `engagement_service_db` |
| **Notification Service** | `8085` | Event-driven notifications (follow, like, comment) | `notification_service_db` |
| **Feed Service** | `8086` | Fan-out-on-write, follow backfill, score ranking, cursor pagination, Redis cache | `feed_service_db` + Redis |
| **Frontend** | `5173` (dev) / `80` (prod) | React 19 + TypeScript + Tailwind v4 editorial UI | — |

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 17, Spring Boot `4.1.0`, Spring Cloud `2025.1.2`, Maven |
| **Gateway & Discovery** | Spring Cloud Gateway (WebFlux `5.0.2`), Netflix Eureka, Bucket4j |
| **Security** | JJWT `0.12.5` (HMAC-SHA), Spring Security (BCrypt), `X-User-Id` ownership enforcement |
| **Data & Messaging** | MySQL 8.0 (database-per-service), Spring Data JPA/Hibernate, RabbitMQ 3.13, Redis 7 |
| **Frontend** | React 19, TypeScript, Vite 6, Tailwind CSS v4, TanStack Query, Axios, React Router |
| **Testing** | JUnit 5, Mockito, Spring Boot Test (`@SpringBootTest`), live E2E smoke tests |
| **Deployment** | Docker (multi-stage builds), Docker Compose, Nginx, Caddy 2 (auto HTTPS), Azure VM (Ubuntu 24.04) |

---

## Security & Reliability Highlights

- **No identity spoofing:** The Gateway strips any incoming `X-User-Id` header on *all* requests (including login/register and CORS preflight) and sets it only after validating the JWT signature once.
- **Ownership checks (`403 Forbidden`):** Every downstream service enforces `X-User-Id` — users cannot post, like, comment, follow, or read feeds/notifications as someone else.
- **No orphan engagement rows:** `engagement-service` calls `post-service` *before* saving a like or comment, returning `404` or `503` cleanly if the post doesn't exist or the service is unavailable.
- **Working typed Redis cache:** `feed-service` uses a typed `Jackson2JsonRedisSerializer<FeedPageResponse>` with ISO dates so cache hits deserialize reliably (no `ClassCastException` fallbacks).
- **Safe cursor pagination:** `CursorUtil` uses URL-safe Base64 without padding, keeps `Long` IDs exact, and returns `400 Bad Request` for malformed cursors.
- **Configurable rate limiting:** Defaults to `120 req/min` (authenticated) and `30 req/min` (anonymous IP), with TTL bucket eviction, `X-RateLimit-Remaining`, and `Retry-After` headers.
- **Clean env configuration:** All secrets, database credentials, CORS origins, and rate limits are configured through environment variables (see `.env.example`).

---

## Journey: From Scratch to Production

```mermaid
flowchart LR
    A["1. Core Microservices<br/>8 Spring Boot services<br/>MySQL + RabbitMQ + Redis"]
    B["2. Hardening & Bug Fixes<br/>Spring Boot 4.1 alignment<br/>X-User-Id security, CORS<br/>Redis & Cursor fixes"]
    C["3. Automated Testing<br/>77 JUnit 5 + Mockito tests<br/>8/8 SpringBootTest checks<br/>27/27 live E2E tests"]
    D["4. Frontend Build<br/>React 19 + TS + Tailwind<br/>Swiss editorial redesign"]
    E["5. Feed Sync Fixes<br/>Follow backfill, unfollow cleanup<br/>Self-posts + cache invalidation"]
    F["6. Production Deploy<br/>8 Dockerfiles + Compose<br/>Caddy auto-HTTPS on Azure VM"]

    A --> B --> C --> D --> E --> F
```

1. **Built the 8 microservices** with separate MySQL schemas, Eureka discovery, API Gateway routing, and RabbitMQ topic exchange (`social.events`).
2. **Fixed bugs & security gaps** — flattened nested `api-gateway/` and `discovery-server/` folders, aligned all services to Spring Boot `4.1.0`, added CORS, enforced `X-User-Id`, fixed `RedisConfig` typing and `CursorUtil`, fixed `engagement-service` validation order, and parameterized `.env` configs.
3. **Added unit & end-to-end tests** — wrote JUnit 5 + Mockito unit tests across all 7 app services, verified all 8 `@SpringBootTest` contexts against live Docker containers, and ran a 27-point live E2E test suite through the API Gateway.
4. **Built & redesigned the React frontend** — warm off-white Swiss/editorial design (`#F6F6F4` canvas, crisp `1px` borders, `#0F0F0F` rectangular buttons, `#B8431F` accents, slash-separated navigation, and split-screen auth page).
5. **Polished feed behavior & rate limits** — raised Gateway limits to `120/min` (auth) & `30/min` (anon), added `user.followed` post backfill, `user.unfollowed` cleanup, author self-post fan-out, and React Query cache invalidation.
6. **Containerized & deployed to Azure** — created multi-stage `Dockerfile`s for all 8 backend services + Nginx frontend, `docker-compose.prod.yml` with healthchecks, and a `Caddyfile` for free automatic HTTPS on an Ubuntu 24.04 Azure VM.

---

## Project Structure

```text
social-media-backend/
├── .env.example                 # Environment variable template
├── .dockerignore
├── Caddyfile                    # Automatic HTTPS reverse proxy rules
├── docker-compose.yml           # Local infrastructure (MySQL, RabbitMQ, Redis)
├── docker-compose.prod.yml      # Full production stack (all 13 containers)
├── mysql-init/
│   └── 01-init-databases.sql    # Creates all 6 MySQL schemas
├── discovery-server/            # Eureka registry (+ Dockerfile)
├── api-gateway/                 # Gateway, JWT filter, rate limiter, CORS (+ Dockerfile)
├── auth-service/                # Register, login, JWT issuing (+ Dockerfile)
├── user-service/                # Profiles, follows, follow/unfollow events (+ Dockerfile)
├── post-service/                # Posts CRUD & post.created events (+ Dockerfile)
├── engagement-service/          # Likes, comments, engagement events (+ Dockerfile)
├── notification-service/        # RabbitMQ consumer & notifications API (+ Dockerfile)
├── feed-service/                # Fan-out, backfill, scoring, Redis cache (+ Dockerfile)
└── frontend/                    # React 19 + TS + Tailwind v4 (+ Dockerfile, nginx.conf)
```

---

## API Reference

All requests go through the API Gateway (`http://localhost:8080` locally or `https://api.20-244-23-105.sslip.io` in production). Every route except `/auth-service/api/auth/**` requires `Authorization: Bearer <token>`.

| Service | Method | Path | Notes |
|---|---|---|---|
| **Auth** | `POST` | `/auth-service/api/auth/register` | Public — creates account, returns JWT |
| **Auth** | `POST` | `/auth-service/api/auth/login` | Public — returns JWT |
| **User** | `POST` | `/user-service/api/profiles` | Creates profile for logged-in user |
| **User** | `GET` | `/user-service/api/profiles/me` | Gets logged-in user's profile |
| **User** | `GET` | `/user-service/api/profiles/{username}` | Profile + follower/following counts |
| **User** | `GET` | `/user-service/api/profiles/by-auth-user/{authUserId}` | Profile lookup by auth ID |
| **User** | `POST` | `/user-service/api/follows?followeeId=` | Follow user (triggers backfill + notification) |
| **User** | `DELETE` | `/user-service/api/follows?followeeId=` | Unfollow user (cleans feed) |
| **User** | `GET` | `/user-service/api/follows/followers/{userId}` | List follower IDs |
| **Post** | `POST` | `/post-service/api/posts` | Create post (triggers fan-out) |
| **Post** | `GET` | `/post-service/api/posts/{id}` | Get single post |
| **Post** | `GET` | `/post-service/api/posts/by-author/{authorId}?page=&size=` | Paginated posts (`size` capped at 50) |
| **Engagement** | `POST` | `/engagement-service/api/likes?postId=` | Like post (verifies post exists first) |
| **Engagement** | `DELETE` | `/engagement-service/api/likes?postId=` | Unlike post |
| **Engagement** | `GET` | `/engagement-service/api/likes/count/{postId}` | Like count |
| **Engagement** | `POST` | `/engagement-service/api/comments` | Add comment (verifies post exists first) |
| **Engagement** | `GET` | `/engagement-service/api/comments/by-post/{postId}?page=&size=` | Paginated comments |
| **Notification** | `GET` | `/notification-service/api/notifications/{recipientId}?page=&size=` | Own notifications only (`403` otherwise) |
| **Feed** | `GET` | `/feed-service/api/feed/{userId}?cursor=` | Own feed only, cursor-paginated + cached |

---

## Testing

Each backend service includes **JUnit 5 + Mockito** unit tests (77 unit tests total) covering JWT validation, header spoofing, rate limiting, ownership `403` checks, validation-before-save ordering, cursor precision, Redis serialization round-trips, follow backfill, and unfollow cleanup.

Run unit tests inside any service:
```powershell
.\mvnw.cmd test -Dtest="!*ApplicationTests"
```

---

## Run Locally

### Prerequisites
- Java 17+
- Node.js 20+ (tested with Node 22)
- Docker Desktop

### 1. Start MySQL, RabbitMQ, and Redis
```powershell
docker compose up -d
```

### 2. Start `discovery-server` first
```powershell
cd discovery-server
.\mvnw.cmd spring-boot:run
```

### 3. Start the remaining 7 services (separate terminals)
```powershell
cd api-gateway          ; .\mvnw.cmd spring-boot:run
cd auth-service         ; .\mvnw.cmd spring-boot:run
cd user-service         ; .\mvnw.cmd spring-boot:run
cd post-service         ; .\mvnw.cmd spring-boot:run
cd engagement-service   ; .\mvnw.cmd spring-boot:run
cd notification-service ; .\mvnw.cmd spring-boot:run
cd feed-service         ; .\mvnw.cmd spring-boot:run
```
Verify all 7 services show `UP` at **http://localhost:8761**.

### 4. Start the React frontend
```powershell
cd frontend
npm install
npm run dev
```
Open **http://localhost:5173**!

---

## Deployment on Azure (Docker Compose + Caddy)

This project is deployed on an **Ubuntu 24.04 Azure VM** (using **Azure for Students** credits — no credit card required) with free automatic HTTPS via **Caddy** and **sslip.io**.

```bash
# 1. Install Docker & Compose on Ubuntu
sudo apt update && sudo apt install -y docker.io docker-compose-v2 git

# 2. Clone repo & configure environment secrets
git clone https://github.com/Akshat-1508/social-media-backend.git
cd social-media-backend
cp .env.example .env
nano .env   # Set APP_DOMAIN, API_DOMAIN, VITE_API_BASE_URL, CORS_ALLOWED_ORIGINS, JWT_SECRET, DB/MQ passwords

# 3. Build & launch all 13 containers
sudo docker compose -f docker-compose.prod.yml up -d --build

# 4. Check container health
sudo docker compose -f docker-compose.prod.yml ps
```

To update the live deployment after pushing new commits:
```bash
cd social-media-backend
git pull
sudo docker compose -f docker-compose.prod.yml up -d --build
```

> **Reminder:** Because the Azure VM consumes credits while running, the owner may occasionally stop it from the Azure Portal to save costs — so if the live URL is unreachable, that shutdown is intentional.

---

## License

Built as a full-stack distributed-systems portfolio project for learning and demonstration.
