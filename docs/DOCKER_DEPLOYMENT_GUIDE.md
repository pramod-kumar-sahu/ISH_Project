# ISH Enterprise Platform — Docker Deployment Guide

**Last Updated:** 2026-12-06  
**Compose Topology:** 12 Containers (`mysql`, `redis`, `kafka`, 9 Spring Boot Services, Nginx Angular SPA)

---

## 1. Container Architecture Overview

The [`docker/docker-compose.yml`](file:///C:/ISH%20PROJECT/docker/docker-compose.yml) definition orchestrates the full ISH mesh over a private bridge network:

| Service Name | Image / Build | Internal / Host Port | Notes & Healthcheck |
| :--- | :--- | :--- | :--- |
| `mysql` | `mysql:8.0.36` | `3306:3306` | Runs `01-init-databases.sql` and `02-grant-service-user.sh`; `mysqladmin ping` healthcheck |
| `redis` | `redis:7.2-alpine` | `6379:6379` | `--requirepass` auth + `redis-cli ping` healthcheck |
| `kafka` | `confluentinc/cp-kafka:7.6.0` | `9092:9092` | Single-node KRaft (`PROCESS_ROLES: broker,controller`, no ZooKeeper); `kafka-topics --list` check |
| `auth-user-service` | [`Dockerfile.backend`](file:///C:/ISH%20PROJECT/docker/Dockerfile.backend) | `8081:8081` | `BUILD_ARG SERVICE_NAME=auth-user-service`; `SERVER_PORT=8081` |
| `application-intake-service` | `Dockerfile.backend` | `8082:8082` | `SERVICE_NAME=application-intake-service` |
| `verification-integration-service` | `Dockerfile.backend` | `8083:8083` | `SERVICE_NAME=verification-integration-service` |
| `eligibility-rules-service` | `Dockerfile.backend` | `8084:8084` | `SERVICE_NAME=eligibility-rules-service` |
| `case-management-service` | `Dockerfile.backend` | `8085:8085` | `SERVICE_NAME=case-management-service` |
| `benefit-payment-service` | `Dockerfile.backend` | `8086:8086` | `SERVICE_NAME=benefit-payment-service` |
| `document-correspondence-service` | `Dockerfile.backend` | `8087:8087` | `SERVICE_NAME=document-correspondence-service` + `doc_vault_data` volume |
| `reporting-analytics-service` | `Dockerfile.backend` | `8088:8088` | `SERVICE_NAME=reporting-analytics-service` |
| `api-gateway` | `Dockerfile.backend` | `8080:8080` | Depends on Redis + downstream services; routes `/api/v1/**` |
| `ish-frontend` | [`Dockerfile.frontend`](file:///C:/ISH%20PROJECT/docker/Dockerfile.frontend) | `4200:80` | Node 22 build + Nginx 1.27 SPA/API proxy ([`default.conf`](file:///C:/ISH%20PROJECT/docker/nginx/default.conf)) |

---

## 2. Dockerfile Hardening Details

- **Backend Multi-Module Build (`docker/Dockerfile.backend`):** Copies `mvnw`, `mvnw.cmd`, `.mvn/`, parent `pom.xml`, and all module sources so `./mvnw package -pl "$SERVICE_DIR" -am -DskipTests` resolves `ish-common-dto`, `ish-common-security`, and `ish-common-events` deterministically. Runs cleanly as non-root `ishuser:ishgroup` (`UID/GID 1001`) with `-Djava.security.egd=file:/dev/./urandom`.
- **Frontend Production Build (`docker/Dockerfile.frontend` & `docker/nginx/default.conf`):** Builds `dist/ish-frontend/browser` under `node:22-alpine` and serves static assets via `nginx:1.27-alpine` with SPA fallback (`try_files $uri $uri/ /index.html`) and reverse proxy `/api/` -> `http://api-gateway:8080/api/`.
- **Graceful Shutdown & Persistence:** All application containers specify `stop_grace_period: 30s`; persistent data uses named volumes (`mysql_data`, `redis_data`, `kafka_data`, `doc_vault_data`).

---

## 3. Startup, Inspection & Teardown Commands

> [!WARNING]
> On the current Windows validation workstation, **Docker Desktop & WSL2 are not installed**, so container image builds and `docker compose up` runtime checks have **not** been executed yet. Follow [`INFRASTRUCTURE_SETUP.md`](file:///C:/ISH%20PROJECT/docs/INFRASTRUCTURE_SETUP.md) first before running the commands below.

```bash
# 1. Validate compose interpolation with your .env file
docker compose -f docker/docker-compose.yml --env-file .env config

# 2. Build and start infrastructure + all 9 microservices + Angular frontend
docker compose -f docker/docker-compose.yml --env-file .env up -d --build

# 3. Monitor service healthchecks
docker compose -f docker/docker-compose.yml ps

# 4. Tail logs for a specific service
docker compose -f docker/docker-compose.yml logs -f api-gateway auth-user-service

# 5. Stop stack (preserving DB volumes)
docker compose -f docker/docker-compose.yml down
```

---

## 4. Troubleshooting Notes

1. **Docker Build Failures on Maven Dependencies:** Run from repository root (`C:\ISH PROJECT`) because Compose sets `context: ..` relative to `docker/` so `ish-backend/` and `ish-frontend/` are inside the build context.
2. **MySQL Initialization Re-runs:** Init scripts (`01-init-databases.sql`, `02-grant-service-user.sh`) only execute when the `mysql_data` volume is freshly initialized. To re-run from scratch in a non-production dev environment, use `docker compose down -v`.
3. **Inter-Service Network Errors:** Inside Docker (`spring.profiles.active=docker`), Gateway routes resolve container hostnames (`auth-user-service`, `redis`, `kafka`, `mysql`), configured in `docker-compose.yml` environment variables.
