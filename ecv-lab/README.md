# ECV Lab: microservices app

A small social network ("ECV Social") built as microservices, for learning.
This folder holds only the **application** (source code + one Dockerfile per
service). Building the images and writing the deployment (docker compose,
Kubernetes manifests, Harness pipeline) is the exercise.

```
                    Frontend (React + nginx)          :80
                            │  /api, /auth
                            ▼
   gateway-db ◄──── API Gateway (auth, routing,      :8080
                    aggregation)
               ┌────────────┼──────────────┐
               ▼            ▼              ▼
          User service  Post service  Message service   :8081 :8082 :8083
               │            │              │
            user-db      post-db       message-db       (one MySQL each)

   All Java services register in Eureka (:8761) and find each other by name.
```

## The services

| Folder | Port | What it does |
|---|---|---|
| `services/frontend` | 80 | React UI served by nginx. nginx forwards `/api/*` and `/auth/*` to `http://api-gateway:8080` |
| `services/api-gateway` | 8080 | Register/login (tokens stored in its own DB), checks the token on every `/api/**` call, routes to the services through Eureka, aggregates `/api/profile/{id}` |
| `services/user-service` | 8081 | User profiles |
| `services/post-service` | 8082 | Posts and likes |
| `services/message-service` | 8083 | Direct messages |
| `services/eureka-server` | 8761 | Service registry (dashboard on `/`) |

Tech: Java 21, Spring Boot 3.3, Spring Cloud 2023.0 · React 18 (Vite) · MySQL 8.

## What you need to know to deploy it

**Build an image:** `docker build -t <name>:<tag> services/<folder>`.
The Java Dockerfiles compile with Maven inside Docker, so you don't need Java installed.

**Environment variables of the Java services** (defaults in brackets):

| Variable | Used by | Meaning |
|---|---|---|
| `EUREKA_URL` [`http://localhost:8761/eureka`] | gateway, user, post, message | Where Eureka is |
| `DB_HOST` [`localhost`] | gateway, user, post, message | MySQL host name |
| `DB_NAME` [`gatewaydb` / `userdb` / `postdb` / `messagedb`] | same | Database name |
| `DB_USER` [`app`], `DB_PASSWORD` [`app`] | same | MySQL credentials |
| `PORT` | same | Override the HTTP port |

**Databases:** 4 separate MySQL instances (one per service). With the official
`mysql` image, set `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` and
`MYSQL_ROOT_PASSWORD`. The services create their tables automatically on startup,
and wait up to 2 minutes for MySQL to be reachable.

**Names matter:** the frontend's nginx expects the gateway at the host name
**`api-gateway`**. The services find each other through Eureka using their
application names (`user-service`, `post-service`, `message-service`).

**Health checks:** every Java service exposes
`/actuator/health/liveness`, `/actuator/health/readiness` and `/actuator/prometheus`.
The frontend answers `/healthz`.

**Measured resources:** each Java service uses about 300–500 MB of memory and
needs about 30–60 s to start. Each MySQL instance uses about 190 MB.

## Using the API (through the gateway)

```bash
TOKEN=$(curl -s <gateway>/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"secret123","displayName":"Alice"}' | jq -r .token)
curl -s <gateway>/api/posts -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"content":"Hello"}'
curl -s <gateway>/api/profile/1 -H "Authorization: Bearer $TOKEN"     # aggregation
```

| Method | Path | Handled by |
|---|---|---|
| POST | `/auth/register`, `/auth/login`, `/auth/logout` · GET `/auth/me` | gateway |
| GET | `/api/profile/{userId}` (user + their posts) | gateway (aggregation) |
| GET / POST | `/api/users`, GET `/api/users/{id}`, PUT `/api/users/me` | user-service |
| GET / POST | `/api/posts`, GET/PUT/DELETE `/api/posts/{id}`, POST `/api/posts/{id}/like` | post-service |
| POST | `/api/messages`, GET `/api/messages/conversations/{userId}`, GET `/api/messages/inbox` | message-service |

The gateway passes the logged-in user to the services as `X-User-Id` and
`X-Username` headers, and overwrites any such headers sent by a client.

## Open discussion (from the lab)

- In a real production system, how would we decide when to use microservices instead of a monolith?
- What happens if the Eureka server itself fails? How do we make it highly available?
- Could we use different database types for different services (for example MongoDB for messages, MySQL for users)?
- Why do we isolate the databases instead of sharing one big schema?
- If we wanted to add a notification feature, where would it fit in the diagram?

## Kept simple on purpose

- Login tokens are random strings stored in the gateway database (no JWT, no refresh).
- No tests yet.
