# PennyPilot Database Design

## Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : owns
    USERS ||--o{ INCOMES : records
    USERS ||--o{ EXPENSES : records
    CATEGORIES ||--o{ INCOMES : classifies
    CATEGORIES ||--o{ EXPENSES : classifies

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varbinary profile_image
        varchar profile_image_content_type
        boolean email_verified
        varchar verification_token
        timestamp verification_token_expires_at
        timestamp created_at
        timestamp updated_at
    }

    CATEGORIES {
        bigint id PK
        bigint user_id FK
        varchar name
        varchar type
        varchar icon
        timestamp created_at
        timestamp updated_at
    }

    INCOMES {
        bigint id PK
        bigint user_id FK
        bigint category_id FK
        varchar name
        decimal amount
        date date
        varchar description
        timestamp created_at
        timestamp updated_at
    }

    EXPENSES {
        bigint id PK
        bigint user_id FK
        bigint category_id FK
        varchar name
        decimal amount
        date date
        varchar description
        timestamp created_at
        timestamp updated_at
    }
```

## Constraints & Indexes

- `users.email`: Unique (`uk_users_email`), lowercase-normalized before persistence.
- `categories`: Composite unique constraint `uk_categories_user_name_type(user_id, name, type)` prevents duplicate category names within the same type per user, plus index `idx_categories_user_type(user_id, type)`.
- `incomes` & `expenses`:
  - `DECIMAL(15, 2)` / `NUMERIC(15, 2)` with `CHECK (amount > 0)`.
  - Indexes on `(user_id, date)` and `(category_id)` for fast dashboard aggregations and filtered queries.
  - Foreign key to `users(id)` with `ON DELETE CASCADE` and to `categories(id)` preventing orphaned transactions.

## Flyway Migration Paths

- **Local MySQL 8 (`local` profile):** `backend/src/main/resources/db/migration/mysql/V1__init_schema.sql`
- **Production PostgreSQL (`prod` profile):** `backend/src/main/resources/db/migration/postgresql/V1__init_schema.sql`

Both profiles configure `spring.jpa.hibernate.ddl-auto=validate` so Flyway owns all DDL changes and production data is never dropped on redeploy.
