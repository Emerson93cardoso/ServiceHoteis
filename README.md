# ServiceHoteis

ServiceHoteis stores hotels and addresses for [CompanyHoteis](https://github.com/Emerson93cardoso/CompanyHoteis).
It serves JSON on port 9090 using Java 21, Spring Boot 4.2.1, Spring JDBC and MySQL 8.4.

## Start all three services

The [CompanyHoteis Compose file](https://github.com/Emerson93cardoso/CompanyHoteis/blob/feature/modernize-company-hoteis/compose.yaml)
runs the web UI, this API and MySQL 8.4. Use Docker Compose v2.20 or later with
BuildKit. From the [CompanyHoteis checkout](https://github.com/Emerson93cardoso/CompanyHoteis/tree/feature/modernize-company-hoteis)
run one command. The default build fetches a pinned ServiceHoteis revision.

```sh
docker compose up --build --wait
```

Open [CompanyHoteis](http://127.0.0.1:8080/) or check [API readiness](http://127.0.0.1:9090/actuator/health/readiness).
To test **your current API checkout**, with both repositories side by side,
run this alternative from the ServiceHoteis directory.

```sh
SERVICE_HOTEIS_CONTEXT="$PWD" docker compose -f ../CompanyHoteis/compose.yaml up --build --wait
```

The unified stack uses its own MySQL data and password volumes. It generates
the application password automatically. Stop it from CompanyHoteis with
`docker compose down`. Keep both volumes together. Run the
[full HTTP and SQL check](https://github.com/Emerson93cardoso/CompanyHoteis/blob/feature/modernize-company-hoteis/scripts/e2e.py)
from CompanyHoteis with `python3 scripts/e2e.py` on a disposable stack.
It creates two hotels and edits an address. Stop any standalone API on port
9090 first or set API_PORT for the unified stack. If port 8080 is already in use,
run `APP_PORT=18080 docker compose up --build --wait` in CompanyHoteis and
open [the alternate UI port](http://127.0.0.1:18080/).

## Start the API and MySQL only

With Docker Compose installed, create a local password once in a fresh checkout.
Keep it for subsequent starts of the same volume. Compose reads the ignored .env file.

```sh
(umask 077 && test ! -e .env && printf 'DB_PASSWORD=%s\n' "$(openssl rand -hex 24)" > .env)
docker compose up --build -d
docker compose logs -f service-hoteis
```

Wait for the application to start, then press Ctrl+C to leave the logs.

```sh
curl -fsS http://127.0.0.1:9090/actuator/health/readiness
curl -i -X POST http://127.0.0.1:9090/hotel \
  -H 'Content-Type: application/json' \
  -d '{"nome":"Hotel Sol","email":"sol@example.org","telefone":"00123"}'
curl -fsS http://127.0.0.1:9090/hotel/listar
```

Run CompanyHoteis on the same host with SERVICE_HOTEIS_URL=http://localhost:9090.
Use `docker compose down` to stop the stack and keep the database volume.
MySQL runs on the private Compose network. The API binds to loopback.
Set APP_PORT to change the published port. The runtime image runs as a non-root user.

## Build and test

Use a JDK 21 and a running Docker engine. The Gradle 9.9.4 wrapper checks its
distribution checksum. Use gradlew.bat on Windows.

```sh
./gradlew clean build
./gradlew test --tests '*EnderecoServiceTest'
```

The first command runs unit tests and real HTTP tests with embedded Tomcat,
Flyway and a disposable MySQL 8.4 instance managed by Testcontainers.
The second runs just the unit tests without Docker. On Docker Desktop for Mac,
if discovery fails, set DOCKER_HOST to unix://$HOME/.docker/run/docker.sock
when that socket exists. See `build/reports/tests/test/index.html` for results.
GitHub Actions also builds and starts the Compose stack and checks readiness,
Prometheus and the hotel list on pull requests and pushes to master or main.

## External MySQL

For a standalone JVM, provision a database and a dedicated account with migration
and application privileges. Set these environment variables before running
`./gradlew bootRun` or `java -jar build/libs/service-hoteis.jar`.
The standalone JVM needs exported variables even when a Compose .env file exists.

| Variable | Default | Purpose |
| --- | --- | --- |
| DB_URL | jdbc:mysql://localhost:3306/hoteis | JDBC URL |
| DB_USER | hoteis | Application user |
| DB_PASSWORD | Required | Database password |
| SERVER_PORT | 9090 | HTTP port |

Flyway creates the tables in an empty schema. For an existing installation
such as company_hotel, set DB_URL explicitly. Back up the database and compare
a staging copy against [V1](src/main/resources/db/migration/V1__create_hotel_and_endereco.sql).
Check column lengths, nulls, auto-increment IDs and orphaned addresses before
adopting the foreign key. Reconcile any differences first. For a matching schema
without Flyway history, baseline it at version 1 with Flyway before starting
the application. Automatic baselining is disabled. Keep Connector/J's default
matched-row behavior so repeating an unchanged update still returns 201.

## HTTP contract

| Method | Path | Success |
| --- | --- | --- |
| POST | /hotel | 200, empty body |
| GET | /hotel/listar | 200, `{"hoteis":[...]}` |
| GET | /hotel/{hotelId} | 200, hotel object |
| POST | /hotel/endereco | 201, empty body |
| GET | /hotel/{hotelId}/enderecos | 200, `{"enderecos":[...]}` |
| GET | /hotel/{hotelId}/listar-enderecos | 200, bare array scoped to this hotel |
| GET | /hotel/{addressId}/get-endereco | 200, address object |
| POST | /hotel/editar-endereco | 201, empty body |

Send application/json for writes. MySQL assigns numeric IDs. Hotels have id,
nome, email and telefone. An address returned by the API looks like this.

```json
{
  "id": 1,
  "idHotel": 2,
  "logradouro": "Rua Nova",
  "numero": 12,
  "complemento": "B",
  "estado": "Bahia",
  "uf": "BA",
  "cep": "01234567"
}
```

Omit id on creation. An edit requires the address id and all address fields.
Older clients may omit idHotel when editing. If supplied, it must match the
stored owner. An edit never changes ownership. Keep telefone and cep as strings.
Malformed or invalid inputs return 400. Missing individual resources, missing
parent hotels on creation and ownership mismatches return 404. Lists can be empty.

## Architecture

```mermaid
flowchart LR
    UI[CompanyHoteis] -->|HTTP JSON| MVC[HotelController]
    MVC -->|Address writes| Service[EnderecoService]
    MVC -->|Reads and hotel creation| Repo[JDBC repositories]
    Service --> Repo
    Repo --> Client[JdbcClient]
    Client --> Pool[HikariCP]
    Pool --> DB[(MySQL 8.4)]
    Flyway -->|Versioned migrations| DB
    Monitor[Prometheus] -->|Scrape| Actuator[Actuator and Micrometer]
```

```mermaid
sequenceDiagram
    participant C as CompanyHoteis
    participant A as ServiceHoteis
    participant M as MySQL
    C->>A: POST /hotel/editar-endereco
    A->>A: Validate address and ID
    A->>M: Update by ID and optional owner in one statement
    alt Row matched
        M-->>A: 1
        A-->>C: 201 Created
    else Missing or mismatched
        M-->>A: 0
        A-->>C: 404 Not Found
    end
```

## Operations

- /actuator/health/liveness reports process health.
- /actuator/health/readiness also checks database connectivity.
- /actuator/prometheus exposes JVM, HikariCP and HTTP request metrics.

The API preserves the original unauthenticated access model. Limit access to
trusted clients and monitoring systems at the network boundary. Rotate credentials
previously committed to source control before reusing any existing environment.
