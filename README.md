# ReconcileIQ

**Intelligent Payment Reconciliation & Revenue Recovery Platform**

ReconcileIQ is a fintech backend project designed to simplify payment reconciliation, maintain accurate financial records, and improve revenue visibility for businesses.

The platform is being developed around payment ingestion, webhook processing, double-entry accounting, and automated reconciliation, with Razorpay as the initial payment gateway integration.

> **Project status:** Active development — backend-first implementation.

---

## Overview

Payment systems generate transactions across gateways, customer orders, and internal financial records. Keeping these records consistent can be difficult, especially when payments are delayed, duplicated, or fail to match an order.

ReconcileIQ aims to address this problem through a centralized reconciliation and ledger system.

### Core objectives

- Capture and persist payment gateway events.
- Verify Razorpay webhook signatures.
- Maintain financial records using double-entry accounting.
- Associate payments with customer orders.
- Identify unmatched or inconsistent transactions.
- Provide a foundation for revenue recovery workflows.

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java, Spring Boot |
| Database | PostgreSQL |
| ORM | Spring Data JPA, Hibernate |
| Database migrations | Liquibase |
| Payment gateway | Razorpay |
| Build tool | Maven |
| Containerization | Docker |
| API testing | Postman |
| Version control | Git, GitHub |

## Architecture

The intended high-level architecture:

```text
              Payment Gateway
                   |
                Razorpay
                   |
             Webhook Endpoint
                   |
          Signature Verification
                   |
            Event Persistence
                   |
             Payment Processing
                   |
          Reconciliation Engine
                   |
          +--------+--------+
          |                 |
      Order Matching    Exception Handling
          |                 |
          +--------+--------+
                   |
             Ledger Engine
                   |
           Double-Entry Ledger
                   |
               PostgreSQL
```

## Implemented Features

### 1. Database and persistence

- PostgreSQL database integration.
- Liquibase-based schema migrations.
- Business account and customer data models.
- Payment and order persistence models.
- Reconciliation-related database entities.

### 2. Double-entry ledger

- Ledger account management.
- Standard account initialization.
- Journal entry creation.
- Debit and credit journal lines.
- Journal posting with balanced-entry validation.
- Journal statuses: `DRAFT`, `POSTED`, and `REVERSED`.

### 3. Razorpay webhook integration

- Webhook endpoint for incoming Razorpay events.
- HMAC-SHA256 signature verification.
- Event ID and event type extraction.
- Webhook event persistence.
- Initial duplicate-event detection.
- Processing status tracking.

### 4. Application health endpoint

```http
GET /api/v1/status
```

Returns application status and version information.

## API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/status` | Application health |
| POST | `/api/v1/ledger/accounts/{businessAccountId}/initialize` | Initialize ledger accounts |
| GET | `/api/v1/ledger/accounts/{businessAccountId}` | Retrieve ledger accounts |
| POST | `/api/v1/ledger/journals` | Create and post a journal |
| GET | `/api/v1/ledger/journals/{id}` | Retrieve a journal |
| GET | `/api/v1/ledger/journals/{id}/lines` | Retrieve journal lines |
| POST | `/api/v1/webhooks/razorpay/{businessAccountId}` | Receive Razorpay webhook events |

## Database Design

The database currently includes tables for:

- Business accounts
- Customers
- Orders
- Payments
- Payment allocations
- Ledger accounts
- Journal entries
- Journal lines
- Razorpay webhook events
- Reconciliation runs
- Reconciliation exceptions
- Audit logs

Database schema changes are managed through Liquibase migrations.

## Getting Started

### Prerequisites

Install the following:

- Java JDK
- Docker Desktop
- Git
- Maven (optional, Maven Wrapper is included)

### 1. Clone the repository

```bash
git clone https://github.com/yadu999/ReconcileIQ.git
cd ReconcileIQ
```

### 2. Configure environment variables

Create a `.env` file in the project root:

```env
POSTGRES_DB=reconcileiq
POSTGRES_USER=reconcileiq
POSTGRES_PASSWORD=replace_with_a_secure_local_password
```

Do not commit `.env` or publish database credentials.

### 3. Start PostgreSQL

```powershell
docker compose up -d
```

### 4. Configure the Spring Boot environment

In PowerShell, load the database password:

```powershell
$line = Get-Content .env | Where-Object {
    $_ -match '^POSTGRES_PASSWORD='
}

$env:DB_PASSWORD = $line -replace '^POSTGRES_PASSWORD=', ''
```

For Razorpay webhook testing, configure the webhook secret separately:

```powershell
$env:RAZORPAY_WEBHOOK_SECRET = "your_local_webhook_secret"
```

Use the same secret configured in your Razorpay webhook settings. Never commit it.

### 5. Run the application

```powershell
.\mvnw.cmd spring-boot:run
```

The API runs locally on:

```text
http://localhost:8081
```

### 6. Check application status

```powershell
Invoke-RestMethod http://localhost:8081/api/v1/status
```

## Database Migrations

Liquibase manages database schema changes.

Migration files are located at:

```text
src/main/resources/db/changelog/
├── db.changelog-master.yaml
└── changes/
    ├── 001-initial-schema.sql
    ├── 002-core-financial-schema.sql
    ├── 003-ledger-schema.sql
    └── 004-normalize-currency-columns.sql
```

Migrations are applied automatically during application startup.

## Roadmap

- [x] Spring Boot backend foundation
- [x] PostgreSQL integration
- [x] Liquibase database migrations
- [x] Ledger account initialization
- [x] Double-entry journal posting
- [x] Razorpay webhook signature verification
- [x] Webhook event persistence
- [ ] Robust idempotent webhook processing
- [ ] Payment-to-order matching engine
- [ ] Automated reconciliation workflows
- [ ] Reconciliation exception management
- [ ] Revenue recovery automation
- [ ] Multi-tenant webhook secret management
- [ ] Automated unit and integration testing
- [ ] Monitoring dashboard and analytics

## Security

- Database credentials are supplied through environment variables.
- Local `.env` files are excluded from version control.
- Razorpay webhook signatures are verified using HMAC-SHA256.
- Business account data is modeled separately to support future multi-tenant functionality.

**Note:** Production deployment will require additional authentication, authorization, tenant isolation, secret management, and operational safeguards.

## Repository

GitHub: https://github.com/yadu999/ReconcileIQ

---

**ReconcileIQ — Building reliable financial infrastructure through intelligent reconciliation.**