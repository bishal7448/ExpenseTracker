# Expense Tracker App - Global Microservices Platform

Welcome to the **Expense Tracker App** root repository. This project is a enterprise-grade, distributed microservices platform designed for high-scalability expense management, financial ledger tracking, role-based authorization, and dynamic templatized analytics reporting.

---

## 1. Global Repository Structure

```
ExpenseTracker/
├── Doc/                                    # Global Platform Documentation & Architecture Diagrams
│   ├── Doc_Index.md                        # Master Documentation Index & Developer Mapping Guide
│   ├── PRD_AuthService.md                  # Product Requirements Document for AuthService
│   ├── Auth_Architecture.md                # Authentication & Authorization Architectural Blueprint
│   ├── JWT_Authentication_LLD.md           # Low-Level Design, Sequence Diagrams & Filter Flows
│   └── Database_Architecture_SQL_vs_NoSQL.md # Polyglot Persistence Strategy (SQL vs NoSQL)
├── AuthService/                            # Microservice: Centralized Auth, JWT & User Management
│   ├── README.md                           # AuthService local build & configuration guide
│   └── ...                                 # AuthService codebase & local specs
└── README.md                               # Global Platform Overview (This File)
```

> [!NOTE]
> **Documentation Scope**: The `Doc/` folder in the root directory contains **global platform documentation**, system-wide architecture blueprints, database strategies, and cross-service sequence flows. Each microservice (such as [`AuthService`](file:///g:/My%20Drive/Projects/ExpenseTracker/AuthService/README.md)) contains its own service-specific `README.md` and configuration files.

---

## 2. High-Level Design (HLD) — How Everything Connects

The Expense Tracker platform is split into small, focused **microservices** that talk to each other in two ways:
- **Direct (Synchronous) via HTTP**: Used when an immediate answer is needed (like checking if a user is logged in).
- **Event-Based (Asynchronous) via Apache Kafka**: Used to broadcast updates so services stay decoupled and don't have to wait on each other.

```mermaid
flowchart LR
    Client([Client App<br/>Web / Mobile]) <-->|1. HTTP Request & Response| Gateway[API Gateway<br/>Single Entry Door]

    Gateway -->|2a. Ask: Is this user allowed?| Auth[Auth Service<br/>Java / Spring Boot]
    Auth -->|2b. Reply: Yes + userId| Gateway
    Auth <-->|Read & Write<br/>users, roles, tokens, users_roles| AuthDB[(authService DB<br/>MySQL)]

    Gateway -->|3. Forward request + userId| DS[dsService<br/>Python / AI / LangChain]

    Auth -->|4a. Publish 'userDetails' event| Kafka((Apache Kafka<br/>Event Message Bus))
    DS -->|4b. Publish processed expense event| Kafka

    Kafka -->|5a. Deliver 'userDetails'| UserSvc[User Service<br/>Java]
    UserSvc -->|Save user profile| UserDB[(userService DB<br/>MySQL)]

    Kafka -->|5b. Deliver event| TemplateSvc[templatisationService<br/>Template Engine]
    Kafka -->|5c. Deliver event| LedgerSvc[ledgerService<br/>Financial Ledger]
    LedgerSvc -->|Save expense records| ExpenseDB[(expenseService DB)]
```

---

### 2.1 Beginner's Guide: Who Does What?

Think of the system like a restaurant:
- **Client App**: The customer placing an order (sending an HTTP request).
- **API Gateway**: The front desk / receptionist. Every request enters here first—clients never talk directly to internal services.
- **Auth Service (Java)**: The security guard. Checks who you are, verifies if you have permission, and attaches your `userId` badge so other services know who you are.
  - **`authService DB` (MySQL)**: Stores login credentials and permissions (`users`, `roles`, `tokens`, `users_roles`).
- **`dsService` (Python / AI / LangChain)**: The smart data processor. Takes the request (with your `userId`), uses Python/AI to extract or analyze expense data, and drops the result onto Kafka.
- **Apache Kafka (Message Broker)**: The central conveyor belt / post office. Instead of services calling each other directly and getting stuck waiting, producers drop messages ("events") onto Kafka, and interested services pick them up automatically.
- **User Service (Java)**: Listens to Kafka for new/updated `userDetails` from `Auth Service` and stores user profile info in **`userService DB` (MySQL)**.
- **`templatisationService`**: Listens to Kafka events to format and apply dynamic templates/rules.
- **`ledgerService`**: Listens to Kafka for processed expense events and saves the final financial transactions into **`expenseService DB`**.

> [!TIP]
> **Why does each service have its own database?**
> In microservices, each service owns its own data (`authService DB`, `userService DB`, `expenseService DB`). Services never reach into another service's database directly—they share updates through **API calls** or **Kafka events**.

---

### 2.2 Step-by-Step: How Data Flows Through the System

#### Flow A: When a User Makes a Request (e.g., Adding/Analyzing an Expense)
1. **Client → API Gateway**: The user's app sends a request to the **API Gateway**.
2. **API Gateway → Auth Service**: The Gateway asks **Auth Service**: *"Is this user authenticated and allowed to make this request?"*
3. **Auth Service → API Gateway**: **Auth Service** checks `authService DB`, confirms the user is valid, and sends back the result along with the user's **`userId`**.
4. **API Gateway → `dsService`**: Now that the request is verified, the Gateway embeds the **`userId`** and forwards the request to **`dsService`**.
5. **`dsService` → Kafka**: **`dsService`** processes the data (using Python / AI / LangChain) and publishes the result as an event to **Kafka**.
6. **Kafka → `ledgerService` & `templatisationService`**: **Kafka** delivers the event to **`ledgerService`** (which saves the expense in `expenseService DB`) and **`templatisationService`**.

#### Flow B: When a New User Registers (Syncing User Data)
1. **Auth Service → `authService DB`**: **Auth Service** saves the new user's login info in `authService DB`.
2. **Auth Service → Kafka**: **Auth Service** publishes a `userDetails` event to **Kafka**.
3. **Kafka → User Service**: **User Service** consumes that `userDetails` event from **Kafka** and stores the user's profile in **`userService DB`**.

---

### 2.3 All Service Connections at a Glance

| From | To | How They Connect | What Passes Through | Why This Connection Exists |
| :--- | :--- | :--- | :--- | :--- |
| **Client App** | **API Gateway** | HTTP / HTTPS | User requests & responses | Keeps internal services hidden behind one safe entry point. |
| **API Gateway** | **Auth Service** | HTTP (Sync) | Incoming request / token | Verifies identity and checks permissions before allowing access. |
| **Auth Service** | **API Gateway** | HTTP Response | Auth result + `userId` | Tells the Gateway who the user is so it can pass `userId` forward. |
| **Auth Service** | **`authService DB`** | SQL (MySQL) | `users`, `roles`, `tokens`, `users_roles` | Stores and reads login credentials, roles, and active tokens. |
| **API Gateway** | **`dsService`** | HTTP (Sync) | Request + embedded `userId` | Sends verified user requests to the AI/Python service for processing. |
| **Auth Service** | **Apache Kafka** | Event (Async) | `userDetails` event | Notifies other services whenever a user is created or updated. |
| **`dsService`** | **Apache Kafka** | Event (Async) | Processed expense event | Broadcasts AI-processed data without waiting for consumers to finish. |
| **Apache Kafka** | **User Service** | Event (Async) | `userDetails` event | Delivers user details so User Service can stay in sync. |
| **User Service** | **`userService DB`** | SQL (MySQL) | User profile records | Persists user profile data separately from auth credentials. |
| **Apache Kafka** | **`templatisationService`** | Event (Async) | Expense / user events | Triggers template rendering and rule evaluation. |
| **Apache Kafka** | **`ledgerService`** | Event (Async) | Processed expense events | Delivers expense data to be recorded in the financial ledger. |
| **`ledgerService`** | **`expenseService DB`** | Database Query | Financial ledger records | Permanently stores user expenses and transaction history. |

---

## 3. Global Developer Documentation & Requirements Mapping

All core technical specifications, low-level design sequence diagrams, and requirements are organized into the root [`Doc/`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/Doc_Index.md) directory:

| Architecture Area | File Link | Summary & Developer Mapping | Source / External Reference |
| :--- | :--- | :--- | :--- |
| **Master Index** | [`Doc/Doc_Index.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/Doc_Index.md) | Centralized developer guide mapping all architecture specs, diagrams, and domain models. | Root Documentation Map |
| **AuthService PRD** | [`Doc/PRD_AuthService.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/PRD_AuthService.md) | Comprehensive functional/non-functional requirements, user registration, JWT generation, and token lifecycle. | [Notion AuthService PRD](https://app.notion.com/p/Expense-Tracker-App-3b3f14429b7c80eeb3b4f34ee0882991?source=copy_link) |
| **Auth & Security Architecture** | [`Doc/Auth_Architecture.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/Auth_Architecture.md) | Spring Security filters (`JWTAuthFilter`), `SecurityConfig`, `JWTService`, `UserDetailsServiceImpl`, `AuthenticationManager`. | [Excalidraw Auth Diagram](https://excalidraw.com/#json=Rs2pOoTxA7eUNRKviOhXH,MmcS5MI9bOGwhlONoULlgA) |
| **JWT LLD & Sequence Diagram** | [`Doc/JWT_Authentication_LLD.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/JWT_Authentication_LLD.md) | Step-by-step sequence diagrams for login, request interception, token refresh rotation, and Templatization integration ($p_1$ placeholders). | [Excalidraw JWT LLD Diagram](https://excalidraw.com/#json=jf5EorV2iGUKGhuqwND4C,UYUXW1P3Gv3OGs54gWtF8w) |
| **Database Architecture** | [`Doc/Database_Architecture_SQL_vs_NoSQL.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/Database_Architecture_SQL_vs_NoSQL.md) | Polyglot persistence selection rules comparing SQL (Auth & Ledger transactions) vs NoSQL (Redis token cache & MongoDB templates). | [Excalidraw SQL vs NoSQL Diagram](https://excalidraw.com/#json=Sce7Y7J3r-nrsXQ4sn4dq,bw9J63EjGK6PT2jGwGRhFA) |

---

## 4. Key Security & Microservice Concepts

1. **Stateless JWT Authentication**:
   - Access tokens are signed, short-lived (15 minutes), and verified statelessly by downstream microservices using public key / shared secret verification.
   - Intercepted by `JWTAuthFilter` before requests hit controllers.
2. **Refresh Token Rotation**:
   - Persistent long-lived refresh tokens stored securely in SQL database / Redis cache.
   - Rotated upon usage to mitigate replay attacks.
3. **Templatization & Dynamic Placeholder Binding**:
   - Downstream services evaluate spending categories dynamically:
     - `p1 -> Risk`: High budget variance.
     - `p1 -> Stable`: Within budget thresholds.
     - `p1 -> Not at all`: No financial activity detected.
4. **Database Selection Strategy**:
   - **SQL (PostgreSQL/MySQL)**: Used for `AuthService` user accounts/roles and financial ledgers where ACID compliance is mandatory.
   - **NoSQL (Redis/MongoDB)**: Used for session/token blacklists (Redis) and schemaless document templates (MongoDB).

---

## 5. Developer Onboarding & Quickstart

To work on microservices within this platform:
1. Review the master documentation index in [`Doc/Doc_Index.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/Doc_Index.md).
2. For service-specific setup, navigate into the respective service directory:
   - [`AuthService`](file:///g:/My%20Drive/Projects/ExpenseTracker/AuthService/README.md) - Follow local instructions in `AuthService/README.md`.
3. Ensure local environment variables (database URIs, JWT secret keys, Redis hosts) are configured prior to starting services.

---

## 6. Guidelines for Contributing Documentation
- **Global / Cross-Cutting Changes**: Create or update documents inside `Doc/` and update [`README.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/README.md) and [`Doc/Doc_Index.md`](file:///g:/My%20Drive/Projects/ExpenseTracker/Doc/Doc_Index.md).
- **Service-Specific Changes**: Keep modifications within the microservice's directory (e.g. `AuthService/`). Do not clutter global docs with service internal implementation logs.
