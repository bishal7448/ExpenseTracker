# README update guide

How to keep the READMEs correct when you add something to [Expense Tracker](../README.md). Find your change in step 1, copy the matching template, then run the checklist at the end.

**Contents**

1. [Find what to update](#1-find-what-to-update)
2. [Add a new service](#2-add-a-new-service)
3. [Add an endpoint, topic, setting or table](#3-add-an-endpoint-topic-setting-or-table)
4. [Update a diagram](#4-update-a-diagram)
5. [Naming rules](#5-naming-rules)
6. [Checklist before you commit](#6-checklist-before-you-commit)

---

## 1. Find what to update

```mermaid
flowchart TD
    Start(["I changed something"]):::client --> Q1{"Is it a new<br/>service or folder?"}:::decision
    Q1 -->|"Yes"| New["Write a README in that folder<br/>AND update the main README"]:::both
    Q1 -->|"No"| Q2{"Does another service<br/>or the setup notice it?"}:::decision
    Q2 -->|"Yes"| Both["Update the service README<br/>AND the main README"]:::both
    Q2 -->|"No"| One["Update only the<br/>service README"]:::one

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef decision fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef both fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef one fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
```

| What you changed | Service README | [Main README](../README.md) | Other |
| :--- | :--- | :--- | :--- |
| New service | Create it | Diagram, Services, Repository structure, Quick start, Project status | [Jars](../Jars/README.md) if it runs in Docker |
| New endpoint | API | Only if it is part of **Try it** | |
| New or changed Kafka topic | Event section | Diagram, Kafka topics | README of the service on the other side |
| New field in an event | Event section | Kafka topics | README of the service on the other side |
| New table or column | Database | | |
| New environment variable | Settings | Quick start, if everyone must set it | |
| Changed port | Badge, API, Run it | Diagram, Services, Try it | Diagram and Ports in [Jars](../Jars/README.md) |
| Upgraded Java, Spring Boot or Python | Badge | Badges, Services | |
| Fixed a known limitation | Remove it from the list | Project status, if listed there | |
| Finished a planned feature | Describe it | Change 📋 to ✅ in Project status, and fix its diagram colour | Remove the row in [Doc](README.md#design-compared-with-the-current-code) |
| New design document | | | Add a row in [Doc](README.md#documents) |
| New Docker container | | Diagram, if it is important | [Jars](../Jars/README.md) |

---

## 2. Add a new service

### Step 1: create its README

Create `YourService/README.md` and paste this in. Replace everything in `CAPITALS` and delete sections you do not need.

````markdown
# SERVICENAME

![Java](https://img.shields.io/badge/Java-21-E76F00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-VERSION-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Port](https://img.shields.io/badge/port-PORT-6366F1?style=flat-square)

ONE OR TWO SENTENCES: what this service does for [Expense Tracker](../README.md).

---

## How it works

```mermaid
flowchart LR
    Client(["Client"]):::client --> Service["SERVICENAME"]:::java --> DB[("MySQL<br/>DATABASE")]:::database

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
```

---

## API

Base URL: `http://localhost:PORT`

| Method | Path | What it does |
| :---: | :--- | :--- |
| `GET` | `/PATH` | DESCRIPTION |

---

## Event consumed

| Setting | Value |
| :--- | :--- |
| Topic | `TOPIC` |
| Consumer group | `GROUP` |
| Published by | [OTHERSERVICE](../OTHERSERVICE/README.md) |

---

## Database

| Column | Type | Notes |
| :--- | :--- | :--- |
| `COLUMN` | String | Primary key |

---

## Run it

```powershell
.\gradlew.bat bootRun
```

### Settings

| Variable | Default | Purpose |
| :--- | :--- | :--- |
| `VARIABLE` | `DEFAULT` | PURPOSE |

---

## Folder structure

```text
SERVICENAME/
└── src/
```

---

## Known limitations

- WHAT DOES NOT WORK YET
````

### Step 2: add it to the main README

**Services table:**

```markdown
| [**SERVICENAME**](SERVICENAME/README.md) | WHAT IT DOES | Java 21, Spring Boot VERSION | `PORT` | `DATABASE` |
```

**Repository structure:**

```text
├── SERVICENAME/      WHAT IT DOES
```

**Start the services table:**

```markdown
| SERVICENAME | `cd SERVICENAME; .\gradlew.bat bootRun` |
```

**Project status:**

```markdown
| FEATURE | ✅ Built | [SERVICENAME](SERVICENAME/README.md) |
```

### Step 3: add it to the main diagram

Follow the example in [section 4](#example-the-templatisation-service-is-now-built).

### Step 4: add its database

If it uses MySQL, add a `CREATE DATABASE` line to the `init.sql` example in [Jars](../Jars/README.md#first-time-setup).

---

## 3. Add an endpoint, topic, setting or table

Paste one new row into the matching table.

**Endpoint**, in the service README under **API**:

```markdown
| `POST` | `/your/v1/path` | What it does |
```

AuthService has one more column, **Token needed**:

```markdown
| `POST` | `/auth/v1/path` | No | What it does |
```

Then show an example request below the table:

````markdown
### Name of the action

```json
{
  "field": "value"
}
```
````

**Kafka topic**, in the main README under **Kafka topics**:

```markdown
| `topic_name` | PublisherService | ReaderService | `field_one`, `field_two` |
```

**Setting**, in the service README under **Settings**:

```markdown
| `VARIABLE_NAME` | `default value` | What it controls |
```

**Table column**, in the service README under **Database**:

```markdown
| `column_name` | String | What it holds |
```

---

## 4. Update a diagram

The diagrams are written in [Mermaid](https://mermaid.js.org/intro/), a text format that GitHub draws for you. There are no image files to export.

### Colours

Use the same colour for the same kind of thing in every README.

| Use for | Class name | Fill |
| :--- | :--- | :--- |
| Client or user | `client` | ![#6366F1](https://img.shields.io/badge/-6366F1-6366F1?style=flat-square) |
| Gateway, entry point or decision | `gateway`, `entry`, `decision` | ![#F59E0B](https://img.shields.io/badge/-F59E0B-F59E0B?style=flat-square) |
| Java service | `java` | ![#059669](https://img.shields.io/badge/-059669-059669?style=flat-square) |
| Part inside a Java service | `service` | ![#A7F3D0](https://img.shields.io/badge/-A7F3D0-A7F3D0?style=flat-square) |
| Python service | `python` | ![#2563EB](https://img.shields.io/badge/-2563EB-2563EB?style=flat-square) |
| Kafka | `kafka` | ![#DB2777](https://img.shields.io/badge/-DB2777-DB2777?style=flat-square) |
| Database | `database` | ![#0E7490](https://img.shields.io/badge/-0E7490-0E7490?style=flat-square) |
| Outside service, such as an AI API | `external` | ![#7C3AED](https://img.shields.io/badge/-7C3AED-7C3AED?style=flat-square) |
| Planned, not built | `planned` | ![#E5E7EB](https://img.shields.io/badge/-E5E7EB-E5E7EB?style=flat-square) |

Copy the lines you need to the end of your flowchart:

```text
    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef gateway fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef entry fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef decision fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef service fill:#A7F3D0,stroke:#059669,color:#064E3B,stroke-width:2px
    classDef python fill:#2563EB,stroke:#1E3A8A,color:#FFFFFF,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
    classDef external fill:#7C3AED,stroke:#4C1D95,color:#FFFFFF,stroke-width:2px
    classDef planned fill:#E5E7EB,stroke:#6B7280,color:#374151,stroke-width:2px,stroke-dasharray:5 5
```

### Shapes and arrows

| You want | Write |
| :--- | :--- |
| Service (box) | `Name["Text"]:::java` |
| Client (rounded) | `Name(["Text"]):::client` |
| Database (cylinder) | `Name[("Text")]:::database` |
| Kafka (double-sided box) | `Name[["Text"]]:::kafka` |
| Gateway (hexagon) | `Name{{"Text"}}:::gateway` |
| Decision (diamond) | `Name{"Text"}:::decision` |
| New line inside a box | `<br/>` |
| HTTP call | `A -->\|"label"\| B` |
| Kafka event | `A ==>\|"topic_name"\| B` |
| Planned or not active | `A -.-> B` |
| Service to its own database | `A --- B` |

### Colour bands in a sequence diagram

Sequence diagrams do not use `classDef`. Wrap the steps in a `rect` instead. Keep the last number low so the text is readable in both light and dark mode.

```text
    rect rgba(16, 185, 129, 0.18)
        note over A,B: Name of this part
        A->>B: What happens
    end
```

### Example: the templatisation service is now built

Three edits in the main README diagram:

**1.** Replace the grey box:

```text
    Template["Templatisation service"]:::planned
```

with a green one in the same place, inside `subgraph Readers`:

```text
        Template["TemplatisationService<br/>Spring Boot :PORT"]:::java
```

**2.** Replace the dashed arrow:

```text
    Kafka -.-> Template
```

with a thick one that names the topic:

```text
    Kafka ==>|"expense_service"| Template
```

**3.** If it has a database, add these two lines:

```text
    TemplateDB[("templateservice")]:::database
    Template --- TemplateDB
```

### Check it

Paste the diagram into [mermaid.live](https://mermaid.live), or open the README preview in an editor that supports Mermaid. If GitHub shows *Unable to render rich display*, look for:

- Text with brackets, slashes or colons that is not inside `"double quotes"`.
- A box called `end`. Mermaid reserves that word.
- A class used with `:::` that has no `classDef` line. The box loses its colour.

---

## 5. Naming rules

| Item | Rule | Example |
| :--- | :--- | :--- |
| Top-level folder | PascalCase | `LedgerService`, `Doc`, `Jars` |
| Service folder | Ends in `Service` | `UserService` |
| README | Exactly `README.md`, so GitHub shows it | `UserService/README.md` |
| Kafka topic | snake_case | `expense_service` |
| JSON field in an event | snake_case | `user_id` |
| Link | Relative path, never `file:///` | `../UserService/README.md` |

Links are case-sensitive on GitHub even though Windows ignores case. `doc/README.md` works on your computer and fails on GitHub.

To change only the letter case of a folder on Windows, rename it in two steps:

```powershell
git mv myfolder temp_name
```

```powershell
git mv temp_name MyFolder
```

---

## 6. Checklist before you commit

- [ ] The ports, paths and field names match the code.
- [ ] I ran every command I added.
- [ ] Every link opens, and none starts with `file:///`.
- [ ] Every diagram renders and uses the shared colours.
- [ ] Planned features are marked 📋 and are grey in the diagram.
- [ ] Known limitations that I fixed are removed.
- [ ] There are no passwords, tokens or API keys in the text or screenshots.

Then commit the README together with the code it describes:

```powershell
git add README.md YourService/
```

```powershell
git commit -m "docs: describe YourService"
```
