# UserService

![Java](https://img.shields.io/badge/Java-21-E76F00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Kafka](https://img.shields.io/badge/Kafka-consumer-231F20?style=flat-square&logo=apachekafka&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-userservice-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Port](https://img.shields.io/badge/port-9810-6366F1?style=flat-square)

Stores user profiles for [Expense Tracker](../README.md): name, email, phone number and profile picture. It never sees passwords; those stay in [AuthService](../AuthService/README.md).

Profiles arrive in two ways:

- **From Kafka**, when someone signs up in AuthService.
- **Over HTTP**, when a client creates or updates a profile directly.

---

## How it works

```mermaid
flowchart LR
    Auth["AuthService"]:::java
    Kafka[["Kafka<br/>user_service"]]:::kafka
    Client(["Client"]):::client

    subgraph UserService
        direction LR
        Consumer["AuthServiceConsumer"]:::entry
        Controller["UserController"]:::entry
        Service["UserService<br/>create, update, find"]:::java
        Repo["UserRepository"]:::service
    end

    DB[("MySQL<br/>userservice")]:::database

    Auth ==> Kafka ==> Consumer --> Service
    Client -->|"HTTP"| Controller --> Service
    Service --> Repo --> DB

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef entry fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef service fill:#A7F3D0,stroke:#059669,color:#064E3B,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
```

Both paths use the same rule:

```mermaid
flowchart LR
    In(["Profile received"]):::client --> Q{"Is this user_id<br/>already saved?"}:::decision
    Q -->|"Yes"| Update["Update the profile"]:::update
    Q -->|"No"| Create["Create the profile"]:::create

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef decision fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef update fill:#2563EB,stroke:#1E3A8A,color:#FFFFFF,stroke-width:2px
    classDef create fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
```

---

## API

Base URL: `http://localhost:9810`

| Method | Path | What it does |
| :---: | :--- | :--- |
| `POST` | `/user/v1/createUpdate` | Create a profile, or update it if the `user_id` exists |
| `GET` | `/user/v1/getUser?userId=<id>` | Get one profile |

Both return `200 OK` with the profile, or `404 Not Found` if anything goes wrong.

### Create or update

```json
{
  "user_id": "b1ff204a-9c44-475b-9bf4-8b378f6b6110",
  "first_name": "John",
  "last_name": "Doe",
  "email": "john@example.com",
  "phone_number": 9876543210,
  "profile_picture": "https://example.com/john.png"
}
```

Every field is required except `profile_picture`.

> [!TIP]
> The JSON body uses `user_id`, but the `getUser` query parameter is `userId`.

---

## Event consumed

| Setting | Value |
| :--- | :--- |
| Topic | `user_service` |
| Consumer group | `userinfo-consumer-group` |
| Published by | [AuthService](../AuthService/README.md#event-published) |
| Format | JSON with the same fields as above, without `profile_picture` |

---

## Database

Hibernate creates one table, `users`, in the `userservice` database.

| Column | Type | Notes |
| :--- | :--- | :--- |
| `user_id` | String | Primary key, the same ID AuthService created |
| `first_name` | String | |
| `last_name` | String | |
| `email` | String | |
| `phone_number` | Number | |
| `profile_picture` | String | Optional |

---

## Run it

You need JDK 21, plus MySQL and Kafka. The quickest way to get both is the [Docker setup](../Jars/README.md#first-time-setup), which also creates the `userservice` database.

From this folder, in PowerShell:

```powershell
$env:MYSQL_HOST = "localhost"
$env:SPRING_DATASOURCE_PASSWORD = "<your MySQL root password>"
$env:SPRING_KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
```

```powershell
.\gradlew.bat bootRun
```

Run the tests. They start the whole application, so MySQL must be running:

```powershell
.\gradlew.bat test
```

Build the jar at `build/libs/UserService-0.0.1-SNAPSHOT.jar`:

```powershell
.\gradlew.bat bootJar
```

### Settings

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `MYSQL_HOST` | `mysql` | Database host |
| `MYSQL_PORT` | `3306` | Database port |
| `MYSQL_DB` | `userservice` | Database name |
| `SPRING_DATASOURCE_PASSWORD` | Placeholder | Password for the MySQL `root` user |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `kafka:9092` | Kafka address |

---

## Folder structure

```text
UserService/
├── build.gradle
├── gradle/                         Gradle wrapper
└── src/
    ├── main/java/com/example/UserService/
    │   ├── UserServiceApplication.java   Starts the application
    │   ├── config/                       Kafka consumer, security, JSON mapper
    │   ├── consumer/                     Listens to the user_service topic
    │   ├── controllers/                  HTTP endpoints
    │   ├── deserializer/                 Turns event JSON into an object
    │   ├── entities/                     Database table
    │   ├── models/                       Request, response and event shape
    │   ├── repositories/                 Database access
    │   └── services/                     Create, update and find logic
    ├── main/resources/                   application.properties
    └── test/                             Startup test
```

---

## Known limitations

- The `/user/v1/` endpoints do not check a token, so anyone who can reach the port can read or change a profile.
- An event with a missing required field cannot be read, and the consumer can get stuck retrying it. Always send the full sign-up body.
- Every error is returned as `404`, even when the real cause is something else.
