# Jars

![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white)
![Kafka](https://img.shields.io/badge/Kafka-Confluent_7.4.4-231F20?style=flat-square&logo=apachekafka&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.3.0-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Kong](https://img.shields.io/badge/Kong-Gateway-003459?style=flat-square&logo=kong&logoColor=white)

Everything needed to run [Expense Tracker](../README.md) with Docker: Kafka, MySQL, the Kong gateway, and ready-built jars for two services.

---

## What is inside

| File | Purpose |
| :--- | :--- |
| `docker-compose.yaml` | Zookeeper, Kafka, MySQL, AuthService and UserService |
| `kong-compose.yaml` | Kong API gateway |
| `config/kong-config.yaml` | Kong routes |
| `Dockerfile` | Builds an image from `app.jar` |
| `app.jar` | Built [AuthService](../AuthService/README.md) |
| `UserService-0.0.1-SNAPSHOT.jar` | Built [UserService](../UserService/README.md) |

```mermaid
flowchart TB
    Host(["Your machine"]):::client

    subgraph kongfile ["kong-compose.yaml"]
        Kong{{"kong<br/>:8005 proxy, :7990 admin"}}:::gateway
    end

    subgraph mainfile ["docker-compose.yaml"]
        direction LR
        Auth["auth-service<br/>:9898"]:::java
        User["user-service<br/>:9810"]:::java
        Kafka[["kafka<br/>:9092"]]:::kafka
        ZK["zookeeper<br/>:2181"]:::support
        MySQL[("mysql<br/>:3306")]:::database
    end

    Volume[("mysql-db volume")]:::support

    Host --> Kong
    Kong -->|"/auth/v1/signup"| Auth
    Kong -->|"/user/v1/getUser"| User
    Auth ==> Kafka ==> User
    Auth --> MySQL
    User --> MySQL
    Kafka --- ZK
    MySQL --- Volume

    classDef client fill:#6366F1,stroke:#4338CA,color:#FFFFFF,stroke-width:2px
    classDef gateway fill:#F59E0B,stroke:#B45309,color:#1F2937,stroke-width:2px
    classDef java fill:#059669,stroke:#065F46,color:#FFFFFF,stroke-width:2px
    classDef kafka fill:#DB2777,stroke:#831843,color:#FFFFFF,stroke-width:2px
    classDef database fill:#0E7490,stroke:#164E63,color:#FFFFFF,stroke-width:2px
    classDef support fill:#CFFAFE,stroke:#0E7490,color:#164E63,stroke-width:2px
```

LedgerService and DsService are not in Docker yet. Run them [directly on your machine](../README.md#4-start-the-services).

---

## First-time setup

Create these three files in the `Jars` folder. They are for your machine only, so do not commit them.

**1. `.env`** holds the MySQL passwords. Compose will not start without both.

```properties
MYSQL_ROOT_PASSWORD=choose-a-password
MYSQL_PASSWORD=choose-a-password
```

**2. `init.sql`** creates one database per service.

```sql
CREATE DATABASE IF NOT EXISTS authservice;
CREATE DATABASE IF NOT EXISTS userservice;
CREATE DATABASE IF NOT EXISTS expenseservice;
```

**3. `docker-compose.override.yaml`** adapts the setup to your machine. Compose reads it automatically.

```yaml
services:
  kafka:
    environment:
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
  mysql:
    environment:
      MYSQL_USER: !reset null
      MYSQL_PASSWORD: !reset null
```

<details>
<summary><b>Why is the override needed?</b></summary>

<br/>

- `docker-compose.yaml` tells Kafka clients to connect to `192.168.56.102`, the address of a virtual machine. On any other computer they cannot connect.
- It also sets `MYSQL_USER` to `root`. The MySQL image refuses to start a new database that way, because `root` always exists.

`!reset` needs Docker Compose 2.24 or newer.

</details>

---

## Start Kafka and MySQL only

Best for development, with the services running on your machine:

```powershell
docker compose up -d zookeeper kafka mysql
```

Check that all three are running:

```powershell
docker compose ps
```

---

## Run AuthService and UserService in Docker too

**1. Change the Kafka address.** Containers reach Kafka by its name, so use this line in your override file:

```yaml
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:9092
```

Services running directly on your machine cannot use Kafka in this mode.

**2. Pass the database password** by adding this under `services:` in the same file:

```yaml
  auth-service:
    environment:
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD}
  user-service:
    environment:
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD}
```

**3. Build the AuthService image**

```powershell
docker build -t auth-service .
```

**4. Build the UserService image.** The `Dockerfile` always looks for `app.jar`, so give it a folder where the UserService jar has that name:

```powershell
New-Item -ItemType Directory -Force build-user
```

```powershell
Copy-Item UserService-0.0.1-SNAPSHOT.jar build-user\app.jar
```

```powershell
docker build -t user-service -f Dockerfile build-user
```

You can delete `build-user` afterwards.

**5. Start everything**

```powershell
docker compose up -d
```

---

## Ports

| Port | Service |
| :---: | :--- |
| `9898` | AuthService |
| `9810` | UserService |
| `9092` | Kafka |
| `2181` | Zookeeper |
| `3306` | MySQL |
| `8005` | Kong, for client requests |
| `8443` | Kong, for client requests over HTTPS |
| `7990` | Kong admin, on `192.168.56.102` only |
| `8444` | Kong admin over HTTPS, on `192.168.56.102` only |

---

## Update a jar

After changing a service, build it again and replace the file here.

| Service | Build, from the service folder | Copy to `Jars/` |
| :--- | :--- | :--- |
| AuthService | `.\gradlew.bat :app:bootJar` | `app/build/libs/app.jar` |
| UserService | `.\gradlew.bat bootJar` | `build/libs/UserService-0.0.1-SNAPSHOT.jar` |

Then rebuild the image and run `docker compose up -d` again.

---

## Useful commands

| Goal | Command |
| :--- | :--- |
| Follow the logs of one service | `docker compose logs -f kafka` |
| List Kafka topics | `docker exec kafka kafka-topics --bootstrap-server localhost:9092 --list` |
| Open MySQL | `docker exec -it mysql mysql -uroot -p` |
| Stop everything, keep the data | `docker compose down` |
| Stop everything and **delete all data** | `docker compose down -v` |

`init.sql` only runs when the database volume is new. If you added it later, create the databases by hand or start again with `docker compose down -v`.

---

## Known limitations

**Kong does not work as committed.** Four things need fixing first:

1. `kong-compose.yaml` looks for `kong-config.yml`, but the file is named `kong-config.yaml`.
2. The routes need `strip_path: false`. Without it, Kong removes `/auth/v1/signup` from the address before passing the request on.
3. The routes point to fixed container addresses (`172.20.0.5` and `172.20.0.6`), which change between machines. Use `http://auth-service:9898` and `http://user-service:9810`.
4. The admin ports are tied to `192.168.56.102`, so Kong only starts on a machine with that address.

Once those are fixed, start it on the same network as the services. Naming the files turns off the automatic override, so list all three:

```powershell
docker compose -f docker-compose.yaml -f docker-compose.override.yaml -f kong-compose.yaml up -d
```

**Large files.** The two jars are 83 MB and 94 MB, close to GitHub's 100 MB limit for a single file. [GitHub Releases](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases) is a better home for them.
