# xiaoyang-framework-java

> An enterprise-level microservice scaffold built on Spring Boot 3 and Spring Cloud — out of the box, ready to build distributed applications fast.

## Project Introduction

`xiaoyang-framework-java` is an enterprise-level microservice framework built on Spring Boot 3 + Spring Cloud. The project adopts a distributed architecture, integrates the Spring Cloud Alibaba ecosystem, and provides highly encapsulated base modules for common business scenarios (file storage, user management, system configuration, dictionary management, map services, messaging, etc.).

With this framework, developers can quickly scaffold enterprise microservice applications, benefit from ready-to-use infrastructure components, reduce initial setup cost, and focus on business logic.

## Technology Stack

| Category | Technology |
|----------|-----------|
| Core Framework | Spring Boot 3.3.3, Spring Cloud 2023.0.3, Spring Cloud Alibaba 2023.0.1.2 |
| JDK | Java 17 |
| ORM Framework | MyBatis Plus 3.5.7 |
| Database | MySQL 8.0+ |
| Cache | Redis + Caffeine (two-level cache) |
| Distributed Lock | Redisson 3.29.0 |
| Message Queue | RabbitMQ |
| Registry / Config Center | Nacos 2.x |
| API Gateway | Spring Cloud Gateway |
| Service Invocation | OpenFeign |
| File Storage | Alibaba Cloud OSS (Object Storage Service) |
| Email Notification | Spring Mail (email verification code) |
| Map Service | Tencent Maps API |
| Security Authentication | JWT (JSON Web Token) |
| Utility Library | Hutool 5.8.25 |

## Module Description

### 1. xiaoyang-admin (Admin Service / B-side)

Core management service providing system base management capabilities, default port `18083`.

**Main functional modules:**

- **User Module**: `UserController`
  - Admin password login
  - User list query (paginated)
  - User create / edit
  - Get current logged-in user info

- **C-side User Module**: `AppUserController` (implements `AppUserFeignClient` for remote calls)
  - Register / query by openId or email
  - User edit, query by ID
  - Paginated user list

- **Configuration Module**: `SysArgumentController`
  - System parameter management (Key-Value style)
  - Add / edit / list parameters
  - Supports Feign remote calls to fetch configuration

- **Dictionary Module**: `SysDictionaryTypeController`
  - Dictionary type management (DictionaryType)
  - Dictionary data management (DictionaryData)
  - Supports unlimited-level data expansion

- **Map Module**: `MapController` (implements `MapFeignClient`)
  - Province / city / district region query (`SysRegion`)
  - City pinyin-initial grouped list, hot cities
  - Place search suggestions (POI Search)
  - Locate city by latitude / longitude
  - Tencent Maps API integration
  - **Redis + Caffeine two-level cache** for region data query performance

### 2. xiaoyang-portal (Portal Service / C-side)

Business service for C-side users, providing registration, login and user profile management.

**Main endpoints**: `UserController`

- WeChat register / login (`/user/login/wechat`)
- Send email verification code (`/user/send_code`)
- Email register / login (`/user/login/email`)
- Edit user profile (`/user/edit`)
- Get current logged-in user info (`/user/login_info/get`)
- Logout (`/user/logout`)

### 3. xiaoyang-file (File Service)

Focuses on file upload and storage.

- **OSS Mode**: integrates Alibaba Cloud OSS for file upload, delete, etc.
- **Pre-signed URL**: generates pre-signed URLs (`SignVO`) for direct frontend upload, reducing server pressure
- **Configuration**: `OSSProperties` supports dynamic refresh from the config center

### 4. xiaoyang-gateway (API Gateway)

Unified entry point for microservices, default port `8080`.

- **AuthFilter**: global authentication filter, intercepts requests and verifies JWT tokens
- **Routing Forwarding**: routes requests to corresponding microservices
- **Whitelist Mechanism**: configure URL paths that skip authentication via `security.ignore.whites`
- **Exception Handling**: `GatewayExceptionHandler` handles gateway-level exceptions uniformly

### 5. xiaoyang-common (Common Components)

Encapsulates base capabilities and utility classes shared by all services.

| Submodule | Description |
|-----------|-------------|
| xiaoyang-common-core | Core toolkit: JSON conversion, thread pool config, AES encryption, pagination tools, etc. |
| xiaoyang-common-domain | Common domain objects: unified response `R<T>`, pagination objects, Token VO, response code enum, etc. |
| xiaoyang-common-security | Security module: JWT token generation / parsing / verification, global exception handling |
| xiaoyang-common-redis | Redis operation encapsulation: rich data structures and distributed lock (`RedissonLockService`) |
| xiaoyang-common-cache | Two-level cache config: combined usage of Caffeine and Redis |
| xiaoyang-common-mybatisplus | MyBatis Plus common configuration |
| xiaoyang-common-rabbitmq | RabbitMQ message queue common configuration |
| xiaoyang-common-email | Email sending based on Spring Mail (verification codes, etc.) |

**Core utility classes:**

- `JsonUtil`: object ↔ JSON string conversion
- `PageUtil`: pagination calculation
- `BeanCopyUtil`: object property copy
- `AESUtil`: AES encryption / decryption
- `TimestampUtil`: timestamp utilities
- `RedisService`: Redis template service

### 6. xiaoyang-mstemplate (Microservice Template)

Standard microservice development template with best-practice examples.

- Controller layer parameter validation
- Global exception handling
- Unified response format `R<T>`
- Demonstrations of cache, Redis, Redisson, RabbitMQ, thread pool and token capabilities

## Quick Start

### Environment Requirements

- JDK 17+
- Maven 3.6+
- Docker & Docker Compose (to launch middleware, optional)

> Middleware (MySQL / Nacos / Redis / RabbitMQ) is recommended to be launched via the Docker Compose file below.

### 1. Start Middleware

```bash
# One-click launch: MySQL 8.4 + Nacos 2.2 + Redis 7.0 + RabbitMQ 3.12
docker compose -p flashcode -f deploy/dev/app/docker-compose-mid.yml up -d
```

This orchestration auto-completes initialization:

- Creates the `flashcode_nacos_dev` (Nacos external DB) and `flashcode_dev` (business DB) databases
- Creates the business user `yskdev` / `ysk@123`
- Imports the Nacos config table schema (`deploy/dev/app/mysql/sql/nacos.sql`)

### 2. Nacos Configuration

Each service loads shared configs via the Nacos config center. In the Nacos console (default `http://localhost:8848/nacos`, account `nacos` / `bite@123`), create the following `data-id` configs under namespace `flashcode-dev`:

| data-id | Description |
|---------|-------------|
| share-common-dev.yaml | Common configuration |
| share-redis-dev.yaml | Redis connection |
| share-caffeine-dev.yaml | Caffeine cache |
| share-mysql-dev.yaml | Database connection |
| share-rabbitmq-dev.yaml | RabbitMQ connection |
| share-map-dev.yaml | Tencent Maps key |
| share-email-dev.yaml | Mail server configuration |

> You may also modify the Nacos address, namespace and shared configs in each service's `bootstrap.yml`.

### 3. Start Services

Start the following services in order:

```bash
# 1. Start gateway (default 8080)
mvn -pl xiaoyang-gateway spring-boot:run

# 2. Start admin service (default 18083)
mvn -pl xiaoyang-admin/xiaoyang-admin-service spring-boot:run

# 3. Start portal service
mvn -pl xiaoyang-portal/xiaoyang-portal-service spring-boot:run

# 4. Start file service (optional)
mvn -pl xiaoyang-file/xiaoyang-file-service spring-boot:run
```

### 4. Verify Deployment

After the services are up, verify via the gateway:

```bash
# Admin password login
curl -X POST http://localhost:8080/user/login \
  -H "Content-Type: application/json" \
  -d '{"userName": "admin", "password": "your_password"}'
```

## Project Structure

```
xiaoyang-framework-java/
├── xiaoyang-admin/                 # Admin service (B-side)
│   ├── xiaoyang-admin-api/         # API module (DTO/VO/Feign interfaces)
│   └── xiaoyang-admin-service/     # Service implementation
├── xiaoyang-portal/                # Portal service (C-side)
│   ├── xiaoyang-portal-api/        # API module
│   └── xiaoyang-portal-service/    # Service implementation
├── xiaoyang-common/                # Common components
│   ├── xiaoyang-common-core/       # Core utilities
│   ├── xiaoyang-common-domain/     # Common domain objects
│   ├── xiaoyang-common-security/   # Security module
│   ├── xiaoyang-common-redis/      # Redis operations
│   ├── xiaoyang-common-cache/      # Cache module
│   ├── xiaoyang-common-mybatisplus/# MyBatis Plus config
│   ├── xiaoyang-common-rabbitmq/   # RabbitMQ config
│   └── xiaoyang-common-email/      # Email sending
├── xiaoyang-file/                  # File service
│   ├── xiaoyang-file-api/          # API module
│   └── xiaoyang-file-service/      # Service implementation
├── xiaoyang-gateway/               # API gateway
├── xiaoyang-mstemplate/            # Microservice template
└── deploy/                         # Deployment configs (Docker Compose / SQL / Nacos)
```

## API Documentation

### Unified Response Format `R<T>`

| Field | Type | Description |
|-------|------|-------------|
| code | int | Response code (`200000` = success, `4xxxxx` = business error) |
| msg | String | Response message |
| data | T | Response data |

### Common Endpoints

**Admin Service (xiaoyang-admin)**

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/user/login` | POST | Admin password login |
| `/user/add_enit` | POST | Create / edit user |
| `/user/list` | POST | User list query |
| `/user/login_info/get` | GET | Get current logged-in user info |
| `/app_user/list/search` | GET | Paginated C-side user list |
| `/argument/add` | POST | Add system parameter |
| `/argument/list` | GET | Get parameter list |
| `/argument/edit` | PUT | Edit system parameter |
| `/dictionary_type/list` | GET | Get dictionary type list |
| `/dictionary_data/list` | GET | Get dictionary data list |
| `/map/city_list` | GET | Get region list |
| `/map/city_pinyin_list` | GET | Cities grouped by pinyin initial |
| `/map/city_hot_list` | GET | Get hot cities |
| `/map/region_children_list` | GET | Query child regions |
| `/map/search` | POST | Place search suggestions |
| `/map/locate_city_by_location` | POST | Locate city by latitude / longitude |

**Portal Service (xiaoyang-portal)**

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/user/login/wechat` | POST | WeChat register / login |
| `/user/send_code` | GET | Send email verification code |
| `/user/login/email` | POST | Email register / login |
| `/user/edit` | PUT | Edit user profile |
| `/user/login_info/get` | GET | Get current logged-in user info |
| `/user/logout` | DELETE | Logout |

**File Service (xiaoyang-file)**

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/upload` | POST | File upload |
| `/sign` | GET | Get OSS pre-signed info |

## License

This project follows an open source license; for specific information, please check the LICENSE file in the project root directory.

## Contributing

Issues and Pull Requests are welcome to improve this framework together.
