# LedgerService

![Java](https://img.shields.io/badge/Java-21-E76F00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Kafka](https://img.shields.io/badge/Kafka-consumer-231F20?style=flat-square&logo=apachekafka&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-expenseservice-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Port](https://img.shields.io/badge/port-9820-6366F1?style=flat-square)
![Status](https://img.shields.io/badge/status-in_progress-F59E0B?style=flat-square)

The expense book of [Expense Tracker](../README.md). It is designed to take the expenses that [DsService](../DsService/README.md) extracts, save them in MySQL, and list them for each user.

> [!CAUTION]
> **Restarting this service deletes all saved expenses.** `spring.jpa.hibernate.ddl-auto` is set to `create`, which drops and rebuilds the table on every start.

> [!WARNING]
> This service is still in progress. It does not receive Kafka events yet. See [Known limitations](#known-limitations).

---

## How it works

This is the intended flow. The dashed arrow is the part that is not active yet.

```mermaid
flowchart LR
    Ds["DsService"]:::python
    Kafka[["Kafka<br/>expense_service"]]:::kafka
    Client(["Client"]):::client

    subgraph LedgerService
        direction LR
        Consumer["ExpenseConsumer"]:::entry
        Controller["ExpenseController"]:::entry
        Service["ExpenseService<br/>create, update, list"]:::java
        Repo["ExpenseRepository"]:::service
    end

    DB[("MySQL<br/>expenseservice")]:::database

    Ds ==> Kafka -.->|"not active yet"| Consumer --> Service
    Client -->|"HTTP"| Controller --> Service
    Service --> Repo --> DB

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef entry fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef service fill:#A7F3D0,stroke:#059669,color:#064E3B,stroke-width:2px
    classDef python fill:#2563EB,stroke:#1E3A8A,color:#FFFFFF,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
```

When an expense is saved:

- `currency` becomes `INR` if it is missing.
- `external_id` is filled with a new UUID if it is missing.

---

## API

Base URL: `http://localhost:9820`

| Method | Path | What it does |
| :---: | :--- | :--- |
| `GET` | `/expense/v1/?userId=<id>` | List the expenses of one user |

Keep the slash before the `?`. The parameter is `userId`, not `user_id`.

Response shape:

```json
[
  {
    "external_id": "5f0c2f5e-0a53-4f0e-9d7e-3f3f5a2f8a11",
    "amount": "500",
    "user_id": "b1ff204a-9c44-475b-9bf4-8b378f6b6110",
    "merchant": "Amazon",
    "currency": "INR",
    "created_at": "2026-01-15T10:30:00.000Z"
  }
]
```

---

## Event consumed

| Setting | Value |
| :--- | :--- |
| Topic | `expense_service` |
| Consumer group | `expense-info-consumer-group` |
| Published by | [DsService](../DsService/README.md#event-published) |

---

## Database

One table, `expense`, in the `expenseservice` database.

| Column | Type | Notes |
| :--- | :--- | :--- |
| `id` | Number | Primary key, generated |
| `external_id` | String | UUID that is safe to share outside the service |
| `user_id` | String | Owner of the expense |
| `amount` | String | |
| `merchant` | String | |
| `currency` | String | Defaults to `INR` |
| `created_at` | Timestamp | |

---

## Run it

You need JDK 21 and MySQL. The quickest way to get MySQL is the [Docker setup](../Jars/README.md#first-time-setup), which also creates the `expenseservice` database.

From this folder, in PowerShell:

```powershell
$env:MYSQL_HOST = "localhost"
$env:SPRING_DATASOURCE_PASSWORD = "<your MySQL root password>"
$env:SPRING_KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
```

To keep saved expenses between restarts, also set this:

```powershell
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "update"
```

```powershell
.\gradlew.bat bootRun
```

Run the tests. They start the whole application, so MySQL must be running. They also rebuild the table unless you set the variable above:

```powershell
.\gradlew.bat test
```

Build the jar at `build/libs/LedgerService-0.0.1-SNAPSHOT.jar`:

```powershell
.\gradlew.bat bootJar
```

### Settings

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `MYSQL_HOST` | `mysql` | Database host |
| `MYSQL_PORT` | `3306` | Database port |
| `MYSQL_DB` | `expenseservice` | Database name |
| `SPRING_DATASOURCE_PASSWORD` | Placeholder | Password for the MySQL `root` user |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | `create` | Use `update` to keep your data |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `kafka:9092` | Kafka address |
| `KAFKA_TOPIC_NAME` | `expense_service` | Topic to read |

---

## Folder structure

```text
LedgerService/
├── build.gradle
├── gradle/                         Gradle wrapper
└── src/
    ├── main/java/com/LedgerService/LedgerService/
    │   ├── LedgerServiceApplication.java   Starts the application
    │   ├── consumer/                       Listens to the expense_service topic
    │   ├── controller/                     HTTP endpoint
    │   ├── deserializer/                   Turns event JSON into an object
    │   ├── entities/                       Database table
    │   ├── models/                         Event and response shape
    │   ├── repository/                     Database access
    │   └── services/                       Create, update and list logic
    ├── main/resources/                     application.properties
    └── test/                               Startup test
```

---

## Known limitations

**Kafka events are not received**

- Spring Boot 4 moved its Kafka auto-configuration out of `spring-boot-autoconfigure`. This project only has `spring-kafka`, and has neither `@EnableKafka` nor its own consumer configuration, so the listener does not start. Adding `spring-boot-starter-kafka` is the usual fix.
- In `application.properties`, the keys `key.deserializer` and `value.deserializer` should be `key-deserializer` and `value-deserializer`. The key one also points to a *serializer* class.

**The user of an expense is lost**

- `ExpenseDTO` uses `user_id` and `created_at`, while the `Expense` entity uses `userId` and `createdAt`. The conversion between them skips fields whose names differ, so both are saved empty and listing by user finds nothing.
- The event from DsService does not include a `user_id` yet either.

**Other**

- The endpoint does not check a token.
- `updateExpense` exists in the code but has no endpoint.
