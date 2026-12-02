# Project Green – Backend

**Location-based land information platform for Karnataka.**
Connects geotagged land photographs → GPS coordinates → GIS parcel identification → government land records (Bhoomi, Mojini, e-Khata).

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.5 |
| Database | PostgreSQL 16 |
| ORM | Spring Data JPA / Hibernate |
| Migrations | Flyway |
| Auth | Spring Security + JWT (jjwt 0.12.6) |
| API Docs | Springdoc OpenAPI / Swagger UI |
| Validation | Jakarta Bean Validation |
| Build | Maven |
| Container | Docker & Docker Compose |
| Testing | JUnit 5, Mockito, MockMvc, H2 |

---

## Quick Start

### Prerequisites

- Java 21+
- Maven 3.9+
- Docker & Docker Compose (for PostgreSQL)

### 1. Start PostgreSQL

```bash
docker-compose up -d postgres
```

This creates a `projectgreen` database on port `5432`.

### 2. Run the Application

```bash
mvn clean install
mvn spring-boot:run
```

Flyway will automatically create all tables on first run.

### 3. Access Swagger UI

Open: **http://localhost:8080/swagger-ui.html**

### 4. Health Check

```
GET http://localhost:8080/health
```

---

## Project Structure

```
src/main/java/com/projectgreen/
├── ProjectGreenApplication.java          # Entry point
├── config/
│   ├── SecurityConfig.java               # Spring Security + JWT + CORS
│   └── OpenApiConfig.java                # Swagger/OpenAPI configuration
├── controller/
│   ├── AuthController.java               # POST /api/v1/auth/*
│   ├── LandController.java               # POST /api/v1/land/*
│   ├── LocationController.java           # POST /api/v1/location/validate
│   ├── GisController.java                # POST /api/v1/gis/identify
│   ├── RecordsController.java            # GET  /api/v1/records/{id}
│   └── SystemController.java             # GET  /health, /api/v1/system/status
├── service/
│   ├── AuthService.java                  # Registration, login, JWT
│   ├── PhotoUploadService.java           # File validation, storage, metadata
│   ├── LocationService.java              # GPS coordinate validation
│   ├── LandProcessingService.java        # Central orchestrator
│   ├── FileStorageService.java           # Disk file storage + SHA-256
│   └── ProcessingLogService.java         # Audit logging per request
├── integration/
│   ├── gis/
│   │   ├── GisIntegrationService.java    # Interface for GIS module
│   │   └── MockGisIntegrationService.java
│   ├── bhoomi/
│   │   ├── BhoomiIntegrationService.java # Interface for Bhoomi RTC
│   │   └── MockBhoomiIntegrationService.java
│   ├── mojini/
│   │   ├── MojiniIntegrationService.java # Interface for Mojini survey
│   │   └── MockMojiniIntegrationService.java
│   └── ekhata/
│       ├── EKhataIntegrationService.java # Interface for e-Khata
│       └── MockEKhataIntegrationService.java
├── entity/                               # JPA entities
├── dto/request/                          # Validated request DTOs
├── dto/response/                         # Response DTOs
├── repository/                           # Spring Data JPA repositories
├── security/                             # JWT filter, token provider
├── exception/                            # Global error handling
└── util/                                 # Coordinate & file validators
```

---

## API Endpoints

### Authentication (public)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/auth/register` | Register a new user |
| POST | `/api/v1/auth/login` | Login and get JWT token |
| GET  | `/api/v1/auth/me` | Get current user profile (requires JWT) |

### Land Operations (requires JWT)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/land/upload` | Upload geotagged photo (multipart) |
| POST | `/api/v1/land/process/{requestId}` | Trigger full processing |
| GET  | `/api/v1/land/status/{requestId}` | Check processing status |
| GET  | `/api/v1/land/result/{requestId}` | Get full results |
| GET  | `/api/v1/land/history` | Get all requests for user |

### Location (requires JWT)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/location/validate` | Validate GPS coordinates |

### GIS (requires JWT)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/gis/identify` | Identify parcel at coordinates |

### Records (requires JWT)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/v1/records/{requestId}` | Get land records for a request |

### System (public)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/health` | Health check |
| GET | `/api/v1/system/status` | Detailed module status |

---

## Example Workflow

```bash
# 1. Register
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password123","fullName":"Test User"}'

# 2. Login (copy the token from the response)
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password123"}'

# 3. Upload a photo (replace TOKEN with your JWT)
curl -X POST http://localhost:8080/api/v1/land/upload \
  -H "Authorization: Bearer TOKEN" \
  -F "photo=@land.jpg" \
  -F "latitude=12.2958" \
  -F "longitude=76.6394"

# 4. Process the request (replace REQUEST_ID)
curl -X POST http://localhost:8080/api/v1/land/process/REQUEST_ID \
  -H "Authorization: Bearer TOKEN"

# 5. Get the result
curl http://localhost:8080/api/v1/land/result/REQUEST_ID \
  -H "Authorization: Bearer TOKEN"
```

---

## Team Integration Guide

### For the Frontend Developer

- All APIs use JSON.
- Authenticate with `Authorization: Bearer <token>` header.
- Photo upload uses `multipart/form-data`.
- All responses follow the standard `ApiResponse<T>` format:
  ```json
  {
    "success": true,
    "message": "...",
    "data": { ... },
    "errors": null,
    "requestId": "uuid",
    "timestamp": "2026-..."
  }
  ```
- Swagger UI is available at `/swagger-ui.html`.

### For the GIS Developer

- Implement `GisIntegrationService` interface.
- Replace `MockGisIntegrationService` with your real implementation.
- Your service receives `(latitude, longitude)` and returns `GisIdentifyResponse`.
- Register your bean with `@Service` and Spring will auto-wire it.
- Or: deploy as a separate microservice and configure `GIS_MODE=REMOTE`.

### For the Land-Data Integration Developer

- Implement `BhoomiIntegrationService`, `MojiniIntegrationService`, and/or `EKhataIntegrationService`.
- Each receives survey details and returns a `LandRecordResponse`.
- Configure external URLs via environment variables.
- Replace mock services by registering your implementations as Spring beans.

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | localhost | PostgreSQL host |
| `DB_PORT` | 5432 | PostgreSQL port |
| `DB_NAME` | projectgreen | Database name |
| `DB_USERNAME` | projectgreen | Database user |
| `DB_PASSWORD` | projectgreen | Database password |
| `JWT_SECRET` | (dev default) | JWT signing secret (min 256 bits) |
| `JWT_EXPIRATION` | 86400000 | Token expiry in ms (24h) |
| `UPLOAD_DIR` | ./data/uploads | Photo storage directory |
| `GIS_MODE` | LOCAL | LOCAL (mock) or REMOTE |
| `GIS_BASE_URL` | http://localhost:8081 | External GIS service URL |
| `CORS_ORIGINS` | http://localhost:3000,... | Allowed frontend origins |
| `SERVER_PORT` | 8080 | Backend server port |

---

## Running with Docker Compose

```bash
# Build the JAR first
mvn clean package -DskipTests

# Start everything
docker-compose up --build
```

---

## Running Tests

```bash
mvn test
```

Tests use an in-memory H2 database with Flyway disabled, so no PostgreSQL is needed.
