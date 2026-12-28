# Banking Microservices

A banking back end split into six Spring Boot services. Customers, accounts and transactions each have their own service and PostgreSQL database. An API gateway checks JWTs, and completed transactions are published to Kafka.

```mermaid
flowchart LR
    Client --> GW[api-gateway :8080]
    GW --> Auth[auth-service :8085]
    GW --> Cust[customer-service :8081]
    GW --> Acc[account-service :8082]
    GW --> Tx[transaction-service :8083]
    Acc -- checks customer --> Cust
    Tx -- reads and updates balance --> Acc
    Tx -- transaction-events --> K[(Kafka)]
    K --> N[notification-service :8084]
```

| Service | Port | Database | Role |
| --- | --- | --- | --- |
| `api-gateway` | 8080 | none | Routes requests and checks the JWT |
| `customer-service` | 8081 | `customer_db` | Customer records |
| `account-service` | 8082 | `account_db` | Accounts and balances |
| `transaction-service` | 8083 | `transaction_db` | Deposits, withdrawals and transfers |
| `notification-service` | 8084 | none | Prints each transaction event to the console |
| `auth-service` | 8085 | `auth_service` | Registration and login |

## Run it

You need JDK 26, PostgreSQL on port 5432 and Docker.

1. Create the databases `auth_service`, `customer_db`, `account_db` and `transaction_db`. The services connect as the `postgres` user.
2. Set the database password in each terminal you use: `$env:DB_PASSWORD = "..."` in PowerShell, or `export DB_PASSWORD=...` in bash.
3. Start Kafka from the repository root:

   ```bash
   docker compose up -d
   ```

4. Start each service in its own terminal, for example:

   ```bash
   cd customer-service
   ./mvnw spring-boot:run      # mvnw.cmd on Windows
   ```

## API

Call everything through the gateway at `http://localhost:8080`. All routes except `/api/v1/auth` need an `Authorization: Bearer <token>` header.

| Method | Path | Action |
| --- | --- | --- |
| POST | `/api/v1/auth/register` | Register a user |
| POST | `/api/v1/auth/login` | Log in and get a token |
| GET, POST | `/api/v1/customers` | List or create customers |
| GET, PUT, DELETE | `/api/v1/customers/{id}` | Read, update or delete a customer |
| GET, POST | `/api/v1/accounts` | List or create accounts |
| GET, DELETE | `/api/v1/accounts/{id}` | Read or delete an account |
| GET | `/api/v1/accounts/customer/{customerId}` | A customer's accounts |
| PUT | `/api/v1/accounts/{id}/balance` | Set a balance (used by `transaction-service`) |
| GET, POST | `/api/v1/transactions` | List or create transactions |
| GET | `/api/v1/transactions/{id}` | Read a transaction |
| GET | `/api/v1/transactions/account/{accountId}` | An account's transactions |

## Known limitations

This is a learning project, not production banking software.

- `auth-service` does not compile as committed: Lombok needs to be set as an annotation processor in its `pom.xml`. Its `password` setting in `application.yaml` also belongs under `datasource`.
- A transfer updates two balances in separate calls. If the second fails, the first is not rolled back.
- The JWT signing key is in the source code.
- The only tests are the generated context-load tests.
