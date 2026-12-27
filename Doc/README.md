# Doc

Design documents and guides for [Expense Tracker](../README.md).

> [!IMPORTANT]
> The design documents describe the **target**: what the system should become. The service READMEs describe **what the code does today**. Where they disagree, trust the service README. The main differences are [listed below](#design-compared-with-the-current-code).

---

## Where to start

```mermaid
flowchart LR
    You(["What do you need?"]):::client

    You --> Run["Run the project"]:::run
    You --> Design["Understand the design"]:::design
    You --> Change["Update a README"]:::guide

    Run --> Root["Main README"]:::file
    Design --> PRD["PRD_AuthService"]:::file
    PRD --> Arch["Auth_Architecture"]:::file
    Arch --> LLD["JWT_Authentication_LLD"]:::file
    Design --> DB["Database_Architecture"]:::file
    Change --> Guide["README_Update_Guide"]:::file

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef run fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef design fill:#2563EB,stroke:#1E3A8A,color:#FFFFFF,stroke-width:2px
    classDef guide fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef file fill:#FEF3C7,stroke:#F59E0B,color:#78350F,stroke-width:2px
```

---

## Documents

| Document | What it covers | Original diagram or page |
| :--- | :--- | :--- |
| [Doc_Index.md](Doc_Index.md) | Overview of the design documents and platform map | |
| [PRD_AuthService.md](PRD_AuthService.md) | Requirements for sign-up, login, tokens and roles | [Notion](https://app.notion.com/p/Expense-Tracker-App-3b3f14429b7c80eeb3b4f34ee0882991?source=copy_link) |
| [Auth_Architecture.md](Auth_Architecture.md) | How authentication and authorization fit together | [Excalidraw](https://excalidraw.com/#json=Rs2pOoTxA7eUNRKviOhXH,MmcS5MI9bOGwhlONoULlgA) |
| [JWT_Authentication_LLD.md](JWT_Authentication_LLD.md) | Step-by-step login, token check and refresh flows | [Excalidraw](https://excalidraw.com/#json=jf5EorV2iGUKGhuqwND4C,UYUXW1P3Gv3OGs54gWtF8w) |
| [Database_Architecture_SQL_vs_NoSQL.md](Database_Architecture_SQL_vs_NoSQL.md) | When to use MySQL, Redis or MongoDB | [Excalidraw](https://excalidraw.com/#json=Sce7Y7J3r-nrsXQ4sn4dq,bw9J63EjGK6PT2jGwGRhFA) |

## Guides

| Guide | Use it when |
| :--- | :--- |
| [README_Update_Guide.md](README_Update_Guide.md) | You add or change something and need to update a README or diagram |

## Learning material

| PDF | Topic |
| :--- | :--- |
| [Docker Crash Course With Practical](Docker%20Crash%20Course%20With%20Practical.pdf) | Docker |
| [Messaging and Async Communication](Messaging%20and%20Async%20Communication.pdf) | Messaging between services |

---

## Design compared with the current code

| Topic | Design documents | Code today |
| :--- | :--- | :--- |
| Access token lifetime | 15 minutes | 1 minute |
| Refresh token lifetime | 7 days | 10 minutes |
| Refresh token on use | Replaced with a new one | Stays the same until the next login |
| Login field | `email` | `username` |
| Auth paths | `/api/v1/auth/login`, `/register`, `/refresh` | `/auth/v1/login`, `/signup`, `/refreshToken` |
| JWT signing key | Environment variable | Written in the source code |
| Default role | `ROLE_USER` given at sign-up | No role given |
| Logout | Endpoint with a token blacklist | Not built |
| Storage | MySQL, plus Redis and MongoDB | MySQL only |
| Templatisation service | Fills in report templates | Not built |

When the code catches up with a row, remove that row.

> [!NOTE]
> Links inside `Doc_Index.md` point to a folder on the author's computer, so they do not open on GitHub. Use the links on this page.
