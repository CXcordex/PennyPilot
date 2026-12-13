# PennyPilot REST API Specification

Base prefix: `/api/v1` (except `/actuator/health` and OpenAPI docs `/swagger-ui.html`, `/v3/api-docs`).

All protected endpoints require header:
`Authorization: Bearer <jwt_token>`

## Standard Error Format

```json
{
  "timestamp": "2026-12-13T18:30:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Human-readable error summary",
  "path": "/api/v1/income",
  "validationErrors": {
    "amount": "Amount must be greater than zero"
  }
}
```

Status codes used: `200 OK`, `201 Created`, `204 No Content`, `400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `409 Conflict`, `429 Too Many Requests`, `500 Internal Server Error`, `502 Bad Gateway` (email provider failure).

---

## 1. Authentication (`/api/v1/auth`)

| Method | Path | Auth | Request Body | Responses |
|---|---|---|---|---|
| `POST` | `/api/v1/auth/signup` | Public | `{ fullName, email, password }` | `201` `AuthResponse`, `400`, `409`, `429` |
| `POST` | `/api/v1/auth/login` | Public | `{ email, password }` | `200` `AuthResponse`, `400`, `401`, `429` |
| `POST` | `/api/v1/auth/verify-email` | Public | `{ token }` | `200` `ApiMessageResponse`, `400` |
| `POST` | `/api/v1/auth/resend-verification` | Public | `{ email }` | `200` `ApiMessageResponse`, `429` |

## 2. Dashboard (`/api/v1/dashboard`)

- `GET /api/v1/dashboard` (`200`): Returns `{ user, totalBalance, totalIncome, totalExpense, recentTransactions, recentIncomes, recentExpenses, incomeTrend, expenseTrend, monthlyOverview, expenseByCategory, incomeByCategory }`.

## 3. Income (`/api/v1/income`)

| Method | Path | Query / Body | Responses |
|---|---|---|---|
| `GET` | `/api/v1/income` | Optional `keyword`, `categoryId`, `startDate`, `endDate`, `sortBy` (`date`/`amount`/`name`), `sortDir` (`asc`/`desc`) | `200` `TransactionResponse[]` |
| `GET` | `/api/v1/income/{id}` | Path `id` | `200` `TransactionResponse`, `404` |
| `POST` | `/api/v1/income` | `{ name, categoryId, amount, date, description? }` | `201` `TransactionResponse`, `400` |
| `PUT` | `/api/v1/income/{id}` | `{ name, categoryId, amount, date, description? }` | `200` `TransactionResponse`, `400`, `404` |
| `DELETE` | `/api/v1/income/{id}` | Path `id` | `204`, `404` |

## 4. Expense (`/api/v1/expense`)

| Method | Path | Query / Body | Responses |
|---|---|---|---|
| `GET` | `/api/v1/expense` | Optional `keyword`, `categoryId`, `startDate`, `endDate`, `sortBy`, `sortDir` | `200` `TransactionResponse[]` |
| `GET` | `/api/v1/expense/{id}` | Path `id` | `200` `TransactionResponse`, `404` |
| `POST` | `/api/v1/expense` | `{ name, categoryId, amount, date, description? }` | `201` `TransactionResponse`, `400` |
| `PUT` | `/api/v1/expense/{id}` | `{ name, categoryId, amount, date, description? }` | `200` `TransactionResponse`, `400`, `404` |
| `DELETE` | `/api/v1/expense/{id}` | Path `id` | `204`, `404` |

## 5. Categories (`/api/v1/categories`)

| Method | Path | Query / Body | Responses |
|---|---|---|---|
| `GET` | `/api/v1/categories` | Optional `type` (`INCOME` \| `EXPENSE`) | `200` `CategoryResponse[]` |
| `GET` | `/api/v1/categories/{id}` | Path `id` | `200` `CategoryResponse`, `404` |
| `POST` | `/api/v1/categories` | `{ name, type, icon }` | `201` `CategoryResponse`, `400`, `409` |
| `PUT` | `/api/v1/categories/{id}` | `{ name, type, icon }` | `200` `CategoryResponse`, `400`, `404`, `409` |
| `DELETE` | `/api/v1/categories/{id}` | Optional query `reassignToCategoryId` | `204`, `400`, `404` |

## 6. Transactions (`/api/v1/transactions`)

- `GET /api/v1/transactions`: Unified filter & pagination.
  - Query params: `type` (`ALL` \| `INCOME` \| `EXPENSE`), `startDate`, `endDate`, `categoryId`, `keyword`, `minAmount`, `maxAmount`, `sortBy` (`date` \| `amount` \| `name`), `sortDir` (`asc` \| `desc`), `page` (default `0`), `size` (default `10`).
  - Returns `200` `PagedTransactionResponse` (`items`, `page`, `size`, `totalElements`, `totalPages`, `totalIncome`, `totalExpense`, `netTotal`).

## 7. Reports (`/api/v1/reports`)

| Method | Path | Query Params | Responses |
|---|---|---|---|
| `GET` | `/api/v1/reports/income/download` | Optional `startDate`, `endDate`, `categoryId`, `keyword` | `200` XLSX binary |
| `GET` | `/api/v1/reports/expense/download` | Optional `startDate`, `endDate`, `categoryId`, `keyword` | `200` XLSX binary |
| `GET` | `/api/v1/reports/combined/download` | Optional `startDate`, `endDate`, `categoryId`, `keyword` | `200` XLSX binary |
| `POST` | `/api/v1/reports/income/email` | Optional `startDate`, `endDate`, `categoryId`, `keyword` | `200` `ApiMessageResponse`, `403`, `429`, `502` |
| `POST` | `/api/v1/reports/expense/email` | Optional `startDate`, `endDate`, `categoryId`, `keyword` | `200` `ApiMessageResponse`, `403`, `429`, `502` |
| `POST` | `/api/v1/reports/combined/email` | Optional `startDate`, `endDate`, `categoryId`, `keyword` | `200` `ApiMessageResponse`, `403`, `429`, `502` |

## 8. Profile (`/api/v1/profile`)

| Method | Path | Payload | Responses |
|---|---|---|---|
| `GET` | `/api/v1/profile` | — | `200` `UserProfileResponse` |
| `PUT` | `/api/v1/profile` | `{ fullName }` | `200` `UserProfileResponse` |
| `POST` | `/api/v1/profile/photo` | `multipart/form-data` (`file`) | `200` `UserProfileResponse`, `400` |
| `GET` | `/api/v1/profile/photo` | — | `200` `image/jpeg`, `404` |
| `DELETE` | `/api/v1/profile/photo` | — | `200` `UserProfileResponse` |
| `PUT` | `/api/v1/profile/password` | `{ currentPassword, newPassword }` | `200` `ApiMessageResponse`, `400` |

## 9. Health

- `GET /actuator/health` -> `200` `{"status":"UP"}`
