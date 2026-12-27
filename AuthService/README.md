# AuthService

![Java](https://img.shields.io/badge/Java-21-E76F00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4.3-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-JWT-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-authservice-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Port](https://img.shields.io/badge/port-9898-6366F1?style=flat-square)

Handles sign-up and login for [Expense Tracker](../README.md). It stores login details, issues tokens, and tells the other services about new users through Kafka.

- **Sign-up** hashes the password with BCrypt and publishes a `user_service` event.
- **Login** checks the password and returns two tokens.
- **Refresh** gives a new access token without logging in again.

---

## How it works

```mermaid
flowchart LR
    Client(["Client"]):::client

    subgraph AuthService
        direction LR
        Filter{{"JWTAuthFilter"}}:::gateway
        AuthC["AuthController<br/>signup"]:::java
        TokenC["TokenController<br/>login, refreshToken"]:::java
        UserS["UserDetailsServiceImpl"]:::service
        JwtS["JWTService"]:::service
        RefreshS["RefreshTokenService"]:::service
        Producer["UserInfoProducer"]:::service
    end

    DB[("MySQL<br/>authservice")]:::database
    Kafka[["Kafka<br/>user_service"]]:::kafka

    Client --> Filter
    Filter --> AuthC & TokenC
    AuthC --> UserS & JwtS & RefreshS
    TokenC --> JwtS & RefreshS
    UserS --> DB
    RefreshS --> DB
    UserS --> Producer ==> Kafka

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef gateway fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef service fill:#A7F3D0,stroke:#059669,color:#064E3B,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
```

### Token flow

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant T as TokenController
    participant R as RefreshTokenService
    participant J as JWTService
    participant DB as MySQL

    rect rgba(16, 185, 129, 0.18)
        note over C,DB: Login
        C->>T: POST /auth/v1/login
        T->>DB: Check username and password
        T->>R: Create a new refresh token
        R->>DB: Save it, replacing the old one
        T->>J: Create access token
        T-->>C: accessToken + token
    end
    rect rgba(245, 158, 11, 0.18)
        note over C,DB: Access token expired
        C->>T: POST /auth/v1/refreshToken
        T->>R: Find token, check expiry
        R->>DB: Look up token
        T->>J: Create access token
        T-->>C: New accessToken + same token
    end
```

| Token | Lifetime | Stored in | Notes |
| :--- | :--- | :--- | :--- |
| Access token (JWT) | 1 minute | Nowhere, it is stateless | Signed with HMAC. The `sub` claim is the username |
| Refresh token (UUID) | 10 minutes | `tokens` table | One per user. Replaced at each login, but not on refresh |

---

## API

Base URL: `http://localhost:9898`

| Method | Path | Token needed | What it does |
| :---: | :--- | :---: | :--- |
| `POST` | `/auth/v1/signup` | No | Create a user and return tokens |
| `POST` | `/auth/v1/login` | No | Log in and return tokens |
| `POST` | `/auth/v1/refreshToken` | No | Return a new access token |

Any other path needs the header `Authorization: Bearer <accessToken>`.

### Sign up

```json
{
  "username": "john_doe",
  "password": "Password123!",
  "first_name": "John",
  "last_name": "Doe",
  "email": "john@example.com",
  "phone_number": 9876543210
}
```

> [!IMPORTANT]
> Send every field, in `snake_case`. AuthService accepts a request with only a username and password, but UserService cannot read the event that results from it.

### Log in

```json
{
  "username": "john_doe",
  "password": "Password123!"
}
```

### Refresh

```json
{
  "token": "d7b93a0a-7b3e-4b6e-9821-3a218f2191a2"
}
```

### Response

All three return `200 OK` with the same shape:

```json
{
  "accessToken": "eyJhbGciOiJIUzM4NCJ9...",
  "token": "d7b93a0a-7b3e-4b6e-9821-3a218f2191a2"
}
```

| Status | When |
| :---: | :--- |
| `400` | The username already exists, or login is missing a username or password |
| `401` | Login details are wrong |

---

## Event published

Sent to the Kafka topic `user_service` after each sign-up, with the `user_id` as the message key:

```json
{
  "user_id": "b1ff204a-9c44-475b-9bf4-8b378f6b6110",
  "first_name": "John",
  "last_name": "Doe",
  "email": "john@example.com",
  "phone_number": 9876543210
}
```

---

## Database

Hibernate creates these tables in `authservice` on startup.

```mermaid
erDiagram
    users ||--o| tokens : has
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : "given to"

    users {
        string user_id PK
        string user_name
        string password "BCrypt hash"
    }
    tokens {
        int id PK
        string token
        datetime expiry_date
        string user_id FK
    }
    roles {
        long role_id PK
        string role_name
    }
    user_roles {
        string user_id FK
        long role_id FK
    }
```

---

## Run it

You need JDK 21, plus MySQL and Kafka. The quickest way to get both is the [Docker setup](../Jars/README.md#first-time-setup), which also creates the `authservice` database.

From this folder, in PowerShell:

```powershell
$env:MYSQL_HOST = "localhost"
$env:SPRING_DATASOURCE_PASSWORD = "<your MySQL root password>"
$env:SPRING_KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
```

```powershell
.\gradlew.bat :app:bootRun
```

Run the tests:

```powershell
.\gradlew.bat test
```

Build the jar at `app/build/libs/app.jar`:

```powershell
.\gradlew.bat :app:bootJar
```

### Settings

Set these as environment variables, so you never need to put a password in `application.properties`.

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `MYSQL_HOST` | `mysql` | Database host |
| `MYSQL_PORT` | `3306` | Database port |
| `MYSQL_DB` | `authservice` | Database name |
| `SPRING_DATASOURCE_PASSWORD` | Placeholder | Password for the MySQL `root` user |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `kafka:9092` | Kafka address |
| `KAFKA_TOPIC_NAME` | `user_service` | Topic for new users |

---

## Folder structure

```text
AuthService/
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/java/org/example/
│       │   ├── App.java          Starts the application
│       │   ├── auth/             Security rules, JWT filter, password encoder
│       │   ├── controllers/      Sign-up, login and refresh endpoints
│       │   ├── entities/         Database tables
│       │   ├── models/           Sign-up request body
│       │   ├── producer/         Kafka config, event and publisher
│       │   ├── repositories/     Database access
│       │   ├── requests/         Login and refresh request bodies
│       │   ├── responses/        Token response body
│       │   ├── serializer/       Turns the event into JSON
│       │   └── services/         Users, JWT and refresh token logic
│       ├── main/resources/       application.properties
│       └── test/                 Unit tests
├── gradle/                       Gradle wrapper and library versions
└── output/                       Screenshots
```

---

## Screenshots

**Sign-up**

![Sign-up request and response in Postman](output/login_response.png)

**Login**

![Login request and response in Postman](output/signup_response.png)

> The two file names are swapped in `output/`: `login_response.png` shows sign-up and `signup_response.png` shows login.

More: [refresh request](output/refreshtoken_response.png) · [database tables](output/database_output.png)

---

## Known limitations

- The JWT signing key is written in `JWTService.java`. Move it to an environment variable and replace it before any real use.
- Refreshing returns the same refresh token instead of a new one.
- New users are created without a role, so role-based access is not in use yet.
- There is no logout endpoint.
