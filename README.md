<div align="center">

# Expense Tracker

**Turn a bank SMS into a saved expense, using small services that talk through Apache Kafka.**

![Java](https://img.shields.io/badge/Java-21-E76F00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4_%7C_4.x-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Python](https://img.shields.io/badge/Python-3.11-3776AB?style=for-the-badge&logo=python&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache_Kafka-events-231F20?style=for-the-badge&logo=apachekafka&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.3-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Kong](https://img.shields.io/badge/Kong-Gateway-003459?style=for-the-badge&logo=kong&logoColor=white)

[Website](https://bishal7448.github.io/ExpenseTracker/) · [Architecture](#architecture) · [Services](#services) · [Quick start](#quick-start) · [Try it](#try-it) · [Project status](#project-status) · [Docs](#documentation)

</div>

---

## What it does

Banks send an SMS every time you spend money. Expense Tracker reads that message, uses an AI model to pull out the **amount**, **merchant** and **currency**, and passes the result on to be stored as an expense.

The work is split into four backend services. Each one has a single job and its own database, and they share updates by publishing events to Kafka instead of calling each other directly.

---

## Architecture

```mermaid
flowchart LR
    Client(["Client<br/>Postman, web or mobile"]):::client
    Kong{{"Kong API Gateway<br/>:8005"}}:::gateway

    subgraph Publishers["Publish events"]
        Auth["AuthService<br/>Spring Boot :9898"]:::java
        Ds["DsService<br/>Flask + LangChain :8080"]:::python
    end

    Kafka[["Apache Kafka<br/>:9092"]]:::kafka

    subgraph Readers["Read events"]
        User["UserService<br/>Spring Boot :9810"]:::java
        Ledger["LedgerService<br/>Spring Boot :9820"]:::java
        Template["Templatisation service"]:::planned
    end

    AuthDB[("authservice")]:::database
    Gemini(["Google Gemini"]):::external
    UserDB[("userservice")]:::database
    LedgerDB[("expenseservice")]:::database

    Client --> Kong
    Kong -->|"getUser"| User
    Kong -->|"signup"| Auth
    Client -->|"bank SMS"| Ds

    Auth --- AuthDB
    Auth ==>|"user_service"| Kafka
    Ds ==>|"expense_service"| Kafka
    Ds <-->|"extract fields"| Gemini

    Kafka ==>|"user_service"| User
    Kafka ==>|"expense_service"| Ledger
    Kafka -.-> Template

    User --- UserDB
    Ledger --- LedgerDB

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef gateway fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef python fill:#2563EB,stroke:#1E3A8A,color:#FFFFFF,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
    classDef external fill:#7C3AED,stroke:#4C1D95,color:#FFFFFF,stroke-width:2px
    classDef planned fill:#E5E7EB,stroke:#6B7280,color:#374151,stroke-width:2px,stroke-dasharray:5 5
```

**How to read it**

| Colour | Meaning | Colour | Meaning |
| :--- | :--- | :--- | :--- |
| 🟣 Indigo | Client | 🌸 Pink | Kafka |
| 🟠 Amber | API gateway | 🌊 Teal | MySQL database |
| 🟢 Green | Java service | 🔮 Violet | External AI service |
| 🔵 Blue | Python service | ⬜ Grey, dashed | Planned, not built yet |

Thin arrows are HTTP calls. **Thick arrows are Kafka events**, labelled with the topic name.

### A new user signs up

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant A as AuthService
    participant K as Kafka
    participant U as UserService

    rect rgba(16, 185, 129, 0.18)
        note over C,A: Synchronous (HTTP)
        C->>A: POST /auth/v1/signup
        A->>A: Hash password, save login
        A->>K: Publish to user_service
        A-->>C: Access token + refresh token
    end
    rect rgba(219, 39, 119, 0.18)
        note over K,U: Asynchronous (event)
        K->>U: Deliver user details
        U->>U: Create or update profile
    end
```

### A bank SMS becomes an expense

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant D as DsService
    participant G as Gemini
    participant K as Kafka
    participant L as LedgerService

    rect rgba(37, 99, 235, 0.18)
        note over C,G: Read the message
        C->>D: POST /v1/ds/message/
        D->>D: Does it look like a bank SMS?
        D->>G: Extract amount, merchant, currency
        G-->>D: Structured result
    end
    rect rgba(219, 39, 119, 0.18)
        note over D,L: Share the result
        D->>K: Publish to expense_service
        D-->>C: Extracted expense (JSON)
        K->>L: Deliver expense
        L->>L: Save to expenseservice
    end
```

> [!NOTE]
> The last two steps are the intended design. LedgerService does not receive events yet; see [Project status](#project-status).

---

## Services

| Service | Job | Tech | Port | Database |
| :--- | :--- | :--- | :---: | :--- |
| [**AuthService**](AuthService/README.md) | Sign-up, login, JWT access tokens and refresh tokens | Java 21, Spring Boot 3.4.3 | `9898` | `authservice` |
| [**UserService**](UserService/README.md) | Stores user profiles, kept in sync from Kafka | Java 21, Spring Boot 4.1.1 | `9810` | `userservice` |
| [**DsService**](DsService/README.md) | Extracts expense details from bank SMS text with AI | Python 3.11, Flask, LangChain, Gemini | `8080` | None |
| [**LedgerService**](LedgerService/README.md) | Stores expenses and lists them per user | Java 21, Spring Boot 4.2.0 | `9820` | `expenseservice` |

### Kafka topics

| Topic | Published by | Read by | Carries |
| :--- | :--- | :--- | :--- |
| `user_service` | AuthService | UserService | `user_id`, `first_name`, `last_name`, `email`, `phone_number` |
| `expense_service` | DsService | LedgerService | `amount`, `merchant`, `currency` |

---

## Repository structure

```text
ExpenseTracker/
├── AuthService/      Login, sign-up and tokens (Java)
├── UserService/      User profiles (Java)
├── LedgerService/    Expense storage (Java)
├── DsService/        AI message reader (Python)
├── Jars/             Docker, Kafka, MySQL and Kong setup, plus built jars
├── Doc/              Design documents, PRD and the README update guide
└── README.md         You are here
```

Every folder has its own README with setup steps and details.

---

## Quick start

This runs Kafka and MySQL in Docker, and the services directly on your machine. The commands are for PowerShell.

### 1. Install the tools

- JDK 21
- Python 3.11
- Docker Desktop with Compose 2.24 or newer
- A [Gemini API key](https://aistudio.google.com/apikey), only needed for DsService

### 2. Clone the project

```powershell
git clone https://github.com/bishal7448/ExpenseTracker.git
```

```powershell
cd ExpenseTracker
```

### 3. Start Kafka and MySQL

The Compose file needs three small local files first: `.env`, `init.sql` and `docker-compose.override.yaml`. Copy them from [Jars: first-time setup](Jars/README.md#first-time-setup), then run:

```powershell
cd Jars; docker compose up -d zookeeper kafka mysql; cd ..
```

### 4. Start the services

Open a **new terminal in the project root for each service**. In every Java terminal, set these first, using the MySQL root password you put in `.env`:

```powershell
$env:MYSQL_HOST = "localhost"
$env:SPRING_DATASOURCE_PASSWORD = "<your MySQL root password>"
$env:SPRING_KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
```

Then start one service per terminal:

| Service | Command |
| :--- | :--- |
| AuthService | `cd AuthService; .\gradlew.bat :app:bootRun` |
| UserService | `cd UserService; .\gradlew.bat bootRun` |
| LedgerService | `cd LedgerService; .\gradlew.bat bootRun` |
| DsService | Follow the [DsService setup](DsService/README.md#setup), then `python __init__.py` from `DsService/src/app` |

<details>
<summary><b>Using macOS or Linux?</b></summary>

<br/>

Use `export NAME=value` in place of `$env:NAME = "value"`, and `./gradlew` in place of `.\gradlew.bat`:

```bash
export MYSQL_HOST=localhost
export SPRING_DATASOURCE_PASSWORD='<your MySQL root password>'
export SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9092
cd AuthService && ./gradlew :app:bootRun
```

</details>

---

## Try it

Send these from Postman or any HTTP client.

**1. Create a user** with `POST http://localhost:9898/auth/v1/signup`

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

You get back an `accessToken` and a refresh `token`. UserService then saves the profile from the Kafka event.

**2. Send a bank SMS** with `POST http://localhost:8080/v1/ds/message/`

```json
{
  "message": "Your card was debited INR 500 at Amazon"
}
```

You get back the extracted expense, for example:

```json
{
  "amount": "500",
  "currency": "INR",
  "merchant": "Amazon"
}
```

---

## Project status

| Part | Status | Notes |
| :--- | :---: | :--- |
| Sign-up, login, refresh token | ✅ Built | [AuthService](AuthService/README.md) |
| Profile sync over Kafka | ✅ Built | [UserService](UserService/README.md) |
| AI extraction from bank SMS | ✅ Built | [DsService](DsService/README.md) |
| Saving expenses from Kafka | 🚧 In progress | The listener is written but not active yet. See [LedgerService](LedgerService/README.md#known-limitations) |
| Kong API gateway | 🚧 In progress | Only two routes, and the config needs fixes. See [Jars](Jars/README.md#known-limitations) |
| Token check at the gateway | 📋 Planned | UserService, LedgerService and DsService currently accept requests without a token |
| Linking an expense to a user | 📋 Planned | The expense event does not carry a `user_id` yet |
| Templatisation service | 📋 Planned | Described in the [design docs](Doc/README.md) |
| Client app | 📋 Planned | Use Postman for now |

> [!WARNING]
> This is a learning project and is not ready for production. For example, the JWT signing key is stored in the source code. Each service README lists its own known limitations.

---

## Documentation

| Read this | When you want to |
| :--- | :--- |
| [Doc/README.md](Doc/README.md) | Find the design documents and see how they differ from the current code |
| [Doc/README_Update_Guide.md](Doc/README_Update_Guide.md) | Update these READMEs after adding a service, endpoint, topic or diagram |
| [Jars/README.md](Jars/README.md) | Run things with Docker, or set up Kong |

---

## Contributing

1. Create a branch from `main`, for example `git checkout -b ledger-fix`.
2. Make your change.
3. Update the matching README. The [update guide](Doc/README_Update_Guide.md) shows which one.
4. Open a pull request into `main`.

---

<div align="center">

Made by [bishal7448](https://github.com/bishal7448)

</div>
