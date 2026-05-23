# h-oj Online Judge Platform for Fall Recruitment

## Project Overview

h-oj is an Online Judge (OJ) platform specifically designed for preparation for Fall Recruitment, providing comprehensive programming problem practice, judging, and contest ranking functions. The platform adopts a separation of front-end and back-end architecture, supports multi-language code judging, and features complete problem management, user systems, and leaderboard functionalities.

## Tech Stack

### Backend Technologies
- **Core Framework**: Spring Boot 3.x
- **Microservice Gateway**: Spring Cloud Gateway
- **Inter-service Communication**: OpenFeign
- **Database**: MySQL 8.0 + MyBatis-Plus
- **Cache**: Redis (Session Management, Leaderboard Cache, Hot Data)
- **Search Engine**: Elasticsearch 8.x (Full-text Search for Problems)
- **Message Queue**: RabbitMQ (Async Judging, ES Sync)
- **Scheduled Tasks**: XXL-JOB (Leaderboard Archiving, Data Sync)
- **Object Storage**: Aliyun OSS (User Avatars and Files)
- **Docker**: Judge Sandbox Runtime

### Frontend Technologies
- **Framework**: Vue 3 + TypeScript
- **UI Component Library**: Naive UI
- **Code Editor**: Monaco Editor
- **Build Tool**: Vite
- **State Management**: Pinia
- **Routing**: Vue Router
- **HTTP Client**: Axios
- **WebSocket**: Supports Real-time Judging Result Push

## Module Architecture

```
h-oj/
├── oj-common/              # Common Base Modules
│   ├── oj-common-core/     # Core Utilities, Constants, Exception Handling
│   ├── oj-common-security/ # JWT Authentication, Role Permissions
│   ├── oj-common-mybatis/  # MyBatis-Plus Configuration
│   ├── oj-common-redis/    # Redis Configuration & Serialization
│   ├── oj-common-rabbitmq/ # RabbitMQ Configuration & Message Processing
│   ├── oj-common-elasticsearch/ # ES Client Configuration
│   ├── oj-common-file/     # OSS File Operation Encapsulation
│   └── oj-common-swagger/  # Swagger/OpenAPI Configuration
│
├── oj-api/                 # Feign Interface Definition Module
│   └── dto/                # Cross-service Data Transfer Objects
│
├── oj-gateway/             # API Gateway Service
│   └── filter/             # Global Authentication Filter
│
├── oj-modules/             # Business Function Modules
│   ├── oj-system/          # User System, Problem Management, Problem List System
│   ├── oj-judge/           # Judge Service, Code Execution Sandbox
│   ├── oj-job/             # Scheduled Task Service
│   └── oj-friend/          # Social Function Module (Skeleton Preserved)
│
├── oj-frontend/            # Vue3 Frontend Application
│   ├── src/
│   │   ├── api/            # API Interface Definitions
│   │   ├── components/     # Common Components
│   │   ├── views/          # Page Views
│   │   ├── store/          # Pinia State Management
│   │   └── utils/          # Utility Functions
│   └── ...
│
├── docker/                 # Docker Image Build
│   ├── judge-cpp/          # C++ Judge Environment
│   ├── judge-java/         # Java Judge Environment
│   └── judge-python/       # Python Judge Environment
│
└── docs/                   # Project Documentation
    ├── prd/                # Product Requirement Documents
    ├── reviews/            # Code Review Reports
    └── deploy/             # Deployment Documentation
```

## Core Features

### 1. User System
- **Registration & Login**: Supports Username/Password registration, JWT Token authentication
- **Profile Management**: View/Edit personal information, supports avatar upload
- **Submission History**: View historical submission records, supports status filtering
- **Practice Statistics**: Statistics on Accepted count, Submitted count, Pass Rate, Difficulty distribution
- **Admin Functions**: User list query, Disable/Enable users

### 2. Problem Management
- **Problem CRUD**: Create, Edit, Delete problems (Soft Delete)
- **Difficulty Levels**: Easy, Medium, Hard
- **Tag System**: Supports multi-dimensional algorithm tags
- **Test Case Management**: Single add, Batch upload test cases
- **Multi-dimensional Filtering**: Filter by Title, Difficulty, Tags, supports sorting
- **ES Index Sync**: Automatic synchronization of problem changes to Elasticsearch

### 3. Judge Service
- **Multi-language Support**: C++, Java, Python
- **Code Submission**: Frequency limiting, Empty code validation, Concurrency control
- **Docker Sandbox**: Secure isolated execution, Timeout/Memory limit
- **Async Judging**: RabbitMQ message queue decoupling
- **Real-time Push**: WebSocket push of judging progress and results
- **Judging Results**: AC (Accepted), WA (Wrong Answer), RE (Runtime Error), TLE (Time Limit Exceeded), MLE (Memory Limit Exceeded)

### 4. Problem List System
- **Problem List CRUD**: Create, Edit, Delete problem lists
- **List Types**: Topics, Interview, Contest, Daily Problem
- **Progress Tracking**: Record user completion progress
- **Favorites**: Favorite/Unfavorite problem lists
- **Hot Cache**: Redis cache for hot problem list data

### 5. Search Function
- **Full-text Search**: Problem title, Description search
- **Advanced Filtering**: Difficulty, Tags, Pass rate range filtering
- **Search Suggestions**: Input completion prompts
- **List Search**: Search problem list names
- **Heat Sorting**: Sort results by search popularity

### 6. Leaderboard
- **Global Leaderboard**: Sorted by number of accepted problems
- **Periodic Leaderboard**: Weekly (Archived on Sunday), Monthly
- **Problem List Leaderboard**: Sorted by problem list completion progress
- **Personal Rank**: Query current rank and percentile beaten
- **Data Persistence**: Timed persistence to MySQL, restore on restart

## Deployment Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        User Access                           │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Nginx / Static Resources                  │
│                    (oj-frontend)                             │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                oj-gateway (Spring Cloud Gateway)             │
│           JWT Auth, Routing, CORS Handling                   │
└─────────────────────────────────────────────────────────────┘
                    │            │            │
                    ▼            ▼            ▼
        ┌──────────────────┐  ┌───────────┐  ┌───────────┐
        │  oj-system       │  │ oj-judge  │  │ oj-job    │
        │  (Problems/Users/Search)│  │  (Judging)   │  │ (Tasks) │
        └──────────────────┘  └───────────┘  └───────────┘
              │     │     │           │
              ▼     ▼     ▼           ▼
        ┌──────────────────────────────────────────────────┐
        │           MySQL (Primary DB)                     │
        └──────────────────────────────────────────────────┘
              │     │     │
              ▼     ▼     ▼
        ┌──────────┬──────┴──────┬──────────┐
        │  Redis   │ Elasticsearch│ RabbitMQ │
        │ (Cache/Session)│  (Search Index) │ (Message Queue) │
        └──────────┴─────────────┴──────────┘
                           │
                           ▼
                ┌─────────────────────┐
                │  Docker Judge Sandbox│
                │  (Independent VM Deployment)      │
                └─────────────────────┘
```

## Quick Start

### Environment Requirements

- JDK 17+
- Node.js 18+
- Docker & Docker Compose
- MySQL 8.0
- Redis 6+
- Elasticsearch 8.x
- RabbitMQ 3.x

### Backend Start

```bash
# 1. Create Database
mysql -u root -p < docs/test-data.sql

# 2. Configure Environment Variables
cp .env.example .env
# Edit .env file, configure database, Redis, ES connection info

# 3. Maven Build
./mvnw clean package -DskipTests

# 4. Start Services (in dependency order)
java -jar oj-gateway/target/oj-gateway.jar
java -jar oj-modules/oj-system/target/oj-system.jar
java -jar oj-modules/oj-judge/target/oj-judge.jar
java -jar oj-modules/oj-job/target/oj-job.jar
```

### Frontend Start

```bash
cd oj-frontend

# Install dependencies
npm install

# Start dev server
npm run dev
```

### Docker Deploy Judge Sandbox

```bash
# Build judge images
cd docker/judge-cpp && docker build -t oj-judge-cpp .
cd ../judge-java && docker build -t oj-judge-java .
cd ../judge-python && docker build -t oj-judge-python .

# Or use one-click script
bash scripts/setup-judge-docker.sh
```

## API Documentation

After starting the services, visit the following addresses to view Swagger API documentation:

- **System Service**: http://localhost:8081/swagger-ui.html
- **Judge Service**: http://localhost:8082/swagger-ui.html

## Project Features

1. **Microservice Architecture**: Clear module division, easy to extend and maintain
2. **Security Design**: JWT authentication, Role-based access control, Internal service authentication
3. **High Performance**: Redis cache, ES full-text search, Async judging
4. **High Availability**: Docker sandbox isolation, Message queue decoupling, Dead letter queue handling
5. **Code Quality**: Complete unit test coverage, Code review process
6. **Observability**: Prometheus metrics instrumentation, Health check endpoints

## Development Standards

- **Coding Standards**: Follow Alibaba Java Coding Guidelines
- **Commit Standards**: Use semantic commit messages (feat/fix/docs/refactor/etc.)
- **Branch Strategy**: Git Flow workflow
- **Code Review**: All code must pass review before merging
- **Testing Requirements**: Core business logic must have unit test coverage

## License

This project is for learning and research purposes only.

## Contributors

Thanks to all developers who have contributed to the project!