# ISH Enterprise Platform — Infrastructure Setup Guide

**Last Updated:** 2026-12-06  
**Target Environments:** Native Workstation (Windows/Linux/macOS) and Full Containerized Docker Stack

---

## 1. Prerequisites & Verified Workstation Tooling

| Dependency | Minimum Version | Purpose |
| :--- | :--- | :--- |
| **Java JDK** | `17 LTS` | Compile and run all 13 Maven backend modules |
| **Apache Maven** | `3.9+` *(or bundled `mvnw` / `mvnw.cmd`)* | Multi-module build, Surefire/Failsafe, Spring Boot repackage |
| **Node.js & npm** | `Node 20+` / `npm 10+` | Angular 17.3+ CLI build and Karma/Jasmine tests |
| **MySQL Server** | `8.0.x` | Persistent storage for all 8 isolated `ish_*_db` schemas |
| **Redis** | `7.2+` | Token revocation blacklist (`api-gateway`, `auth-user-service`) and rules cache (`eligibility-rules-service`) |
| **Apache Kafka** | `3.7+ (KRaft)` | Event streaming across the 6 ISH domain topics |
| **Docker Desktop + WSL2** | `Engine 24+ / Compose v2+` | Full 12-container orchestration and `@Testcontainers` integration suites |

> [!NOTE]
> On the current validation workstation (`Windows 11 Home Single Language 10.0.26300`), `Java 17.0.12`, `Apache Maven 3.9.16`, `Node v26.14.0`, `npm 11.21.3`, and `MySQL 8.0.46` (`MySQL80` running on `127.0.0.1:3306`) are verified. **WSL2** and **Docker Desktop** are not installed, **Intel VT-x** (`VirtualizationFirmwareEnabled`) is currently `False` in BIOS/UEFI, local session privileges are non-admin (`IsAdmin: False`), and `.env` / MySQL root credentials are not yet provided. The official `Docker Desktop 4.101.0` installer has been pre-downloaded and SHA-256 verified at `C:\Users\Alok Roul\Downloads\Docker Desktop_4.101.0_Machine_X64_exe_en-US.exe`.

---

## 2. Environment Configuration (`.env`)

1. Copy the repository template to a git-ignored `.env` file at the repository root:
   ```bash
   cp .env.example .env
   ```
2. Verify `.gitignore` contains `.env` and `.env.local` (never commit `.env` or secret material).
3. Populate every variable documented in [`.env.example`](file:///C:/ISH%20PROJECT/.env.example):

| Variable | Description / Format |
| :--- | :--- |
| `ISH_DB_HOST`, `ISH_DB_PORT` | MySQL host (`localhost` for local mode, `mysql` inside Compose) and port (`3306`) |
| `ISH_DB_USER`, `ISH_DB_USERNAME`, `ISH_DB_PASSWORD` | Application runtime MySQL credentials (`ish_user` in Compose or least-privilege `ish_app` locally) |
| `ISH_FLYWAY_USER`, `ISH_FLYWAY_PASSWORD` | Schema migration MySQL credentials (`ish_migrator`) |
| `ISH_DB_ROOT_PASSWORD` | Containerized MySQL root password for initial `docker-compose` bootstrap only |
| `ISH_JWT_SECRET` | HS512 signing secret (**minimum 64 bytes / 512 bits**) shared across Gateway & services |
| `ISH_ENCRYPTION_SECRET` | AES-256-GCM symmetric key (**32 UTF-8 chars or 256-bit Base64**) for `AesGcmAttributeConverter` (SSN / bank PII) |
| `ISH_SSN_HASH_SALT` | Cryptographic salt for HMAC/SHA-256 deterministic SSN duplicate indexing (`intake_applications.ssn_hash`) |
| `ISH_REDIS_ENABLED`, `ISH_REDIS_HOST`, `ISH_REDIS_PORT`, `ISH_REDIS_PASSWORD` | Set `ISH_REDIS_ENABLED=true` when Redis 7.2 is running |
| `ISH_KAFKA_ENABLED`, `ISH_KAFKA_BOOTSTRAP_SERVERS` | Set `ISH_KAFKA_ENABLED=true` and `localhost:9092` (or `kafka:9092` in Docker) |
| `ISH_BOOTSTRAP_ADMIN_USERNAME`, `ISH_BOOTSTRAP_ADMIN_EMAIL`, `ISH_BOOTSTRAP_ADMIN_PASSWORD` | Optional one-time bootstrap administrator for initial `auth-user-service` setup |

---

## 3. Native Local Infrastructure Setup (Without Docker)

### 3.1 MySQL 8.0 Provisioning
Connect cleanly using an interactive password prompt (avoid passing credentials on the command line):
```powershell
mysql -u root -p
```
Run [`docker/mysql/init/01-init-databases.sql`](file:///C:/ISH%20PROJECT/docker/mysql/init/01-init-databases.sql) to create all 8 schemas, then provision the separated Flyway migration account (`ish_migrator`) and runtime least-privilege application account (`ish_app`) modeled in [`02-grant-service-user.sh`](file:///C:/ISH%20PROJECT/docker/mysql/init/02-grant-service-user.sh):
```sql
CREATE USER IF NOT EXISTS 'ish_migrator'@'localhost' IDENTIFIED BY '<STRONG_MIGRATOR_PASSWORD>';
CREATE USER IF NOT EXISTS 'ish_app'@'localhost' IDENTIFIED BY '<STRONG_APP_PASSWORD>';

-- Repeat DDL/DML grants per schema (ish_auth_db .. ish_analytics_db):
GRANT ALL PRIVILEGES ON ish_auth_db.* TO 'ish_migrator'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON ish_auth_db.* TO 'ish_app'@'localhost';
-- (Repeat for ish_application_db, ish_verification_db, ish_eligibility_db, ish_case_db, ish_payment_db, ish_document_db, ish_analytics_db)
FLUSH PRIVILEGES;
```

### 3.2 Feature Flags When Running Partial Local Stacks
- Spring profile `local` defaults `ISH_REDIS_ENABLED=false` and `ISH_KAFKA_ENABLED=false` so developers can run microservices cleanly against standalone MySQL 8.0 without local Redis or Kafka.
- Spring profile `test` configures in-memory H2 with `MODE=MYSQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE` for hermetic unit/integration tests and `@EmbeddedKafka` tests.

---

## 4. Docker Desktop & WSL2 Enablement (Windows 10/11)

To unlock the full 12-container Compose stack and the `@Testcontainers` integration tests:
1. Run in an elevated PowerShell prompt:
   ```powershell
   wsl --install
   ```
2. Reboot Windows if prompted so WSL2 kernel components activate.
3. Install **Docker Desktop for Windows** with the **WSL 2 backend** enabled.
4. Confirm from PowerShell:
   ```powershell
   docker --version
   docker compose version
   docker info
   ```
5. Proceed to [`DOCKER_DEPLOYMENT_GUIDE.md`](file:///C:/ISH%20PROJECT/docs/DOCKER_DEPLOYMENT_GUIDE.md).
