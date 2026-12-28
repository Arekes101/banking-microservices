# Banking Microservices

[![CI](https://github.com/Arekes101/banking-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/Arekes101/banking-microservices/actions/workflows/ci.yml)

A banking back end split into six Spring Boot services. Customers, accounts and transactions each have their own service and PostgreSQL database. An API gateway checks JWTs, and completed transactions are published to Kafka.

```mermaid
flowchart LR
    Client --> GW[api-gateway :8080]
    GW --> Auth[auth-service :8085]
    GW --> Cust[customer-service :8081]
    GW --> Acc[account-service :8082]
    GW --> Tx[transaction-service :8083]
    Acc -- checks customer --> Cust
    Tx -- moves money --> Acc
    Tx -- transaction-events --> K[(Kafka)]
    K --> N[notification-service :8084]
```

| Service | Port | Database | Role |
| --- | --- | --- | --- |
| `api-gateway` | 8080 | none | Routes requests, checks the JWT and admin rights |
| `customer-service` | 8081 | `customer_db` | Customer records |
| `account-service` | 8082 | `account_db` | Accounts and balances |
| `transaction-service` | 8083 | `transaction_db` | Deposits, withdrawals and transfers |
| `notification-service` | 8084 | none | Logs a notification for each finished transaction |
| `auth-service` | 8085 | `auth_service` | Registration and login |

## How a transfer stays correct

1. `transaction-service` saves the transaction as `PENDING` with a unique reference.
2. It asks `account-service` to move the money. Both balances change in **one database transaction**, with both rows locked, so either both change or neither does.
3. The outcome is saved as `SUCCESS` or `FAILED`, then published to Kafka.

If the answer in step 2 is lost, the transaction stays `PENDING` and is sent again every 30 seconds. `account-service` remembers each reference, so the money still moves only once.

Clients get the same protection by sending an `Idempotency-Key` header: repeating a request with the same key returns the first result instead of paying again.

## Run it

You need Docker with Compose.

```bash
cp .env.example .env      # then set DB_PASSWORD and JWT_SECRET
docker compose up --build
```

The gateway is at `http://localhost:8080`. Set `ADMIN_PASSWORD` in `.env` to create an admin user called `admin`.

To run one service from source instead, start `docker compose up postgres kafka`, set the same variables in your terminal and run, with JDK 21 or later:

```bash
./mvnw -pl customer-service spring-boot:run      # mvnw.cmd on Windows
```

## API

All routes except `/api/v1/auth` need an `Authorization: Bearer <token>` header.

| Method | Path | Action |
| --- | --- | --- |
| POST | `/api/v1/auth/register` | Register a user |
| POST | `/api/v1/auth/login` | Log in and get a token |
| POST | `/api/v1/customers` | Create a customer |
| GET, PUT | `/api/v1/customers/{id}` | Read or update a customer |
| POST | `/api/v1/accounts` | Open an account |
| GET | `/api/v1/accounts/{id}` | Read an account |
| GET | `/api/v1/accounts/customer/{customerId}` | A customer's accounts |
| POST | `/api/v1/transactions` | Deposit, withdraw or transfer |
| GET | `/api/v1/transactions/{id}` | Read a transaction |
| GET | `/api/v1/transactions/account/{accountId}` | An account's transactions |
| GET | `/api/v1/customers`, `/accounts`, `/transactions` | List everything (admin only) |
| DELETE | `/api/v1/customers/{id}` | Delete a customer (admin only) |
| DELETE | `/api/v1/accounts/{id}` | Close an empty account (admin only) |

Example transfer:

```json
{ "fromAccountId": 1, "toAccountId": 2, "amount": 40.00, "transactionType": "TRANSFER" }
```

A deposit takes only `toAccountId`, and a withdrawal only `fromAccountId`.

## Test

```bash
./mvnw verify
```

The tests use in-memory databases, so nothing else needs to be running. They include parallel withdrawals, opposite transfers at the same time and repeated requests. On GitHub, a second job starts everything in Docker and sends a real transfer through the gateway with `scripts/smoke-test.sh`.

## Known limitations

This is a learning project, not production banking software.

- Users are not linked to customers, so any signed-in user can read and use any account whose ID they know.
- If Kafka is down when a transaction finishes, its notification is lost. The money is not affected.
- Tables are created by Hibernate rather than by versioned migrations.

## License

[MIT](LICENSE)
