# SlotSync — REST API Reference

Base URL: `http://localhost:8080`

## Authentication

Protected endpoints require the header:

```http
Authorization: Bearer <accessToken>
```

Newly registered users receive the USER role.

## API Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/welcome` | Public | Welcome message |
| GET | `/actuator/health` | Public | Application health |
| POST | `/api/auth/register` | Public | Register user |
| POST | `/api/auth/login` | Public | Obtain JWT |
| GET | `/api/auth/me` | Authenticated | Current user identity |
| GET | `/api/admin/dashboard` | ADMIN | Admin access verification |
| POST | `/api/admin/resources` | ADMIN | Create resource |
| GET | `/api/admin/resources` | ADMIN | List all resources |
| PATCH | `/api/admin/resources/{id}/active?active=true` | ADMIN | Change resource status |
| GET | `/api/resources` | Authenticated | List active resources |
| POST | `/api/admin/slots` | ADMIN | Create slot |
| GET | `/api/resources/{resourceId}/slots` | Authenticated | List future slots |
| GET | `/api/resources/{resourceId}/slots/available` | Authenticated | List available slots |
| POST | `/api/reservations` | Authenticated | Create reservation |
| GET | `/api/reservations/me` | Authenticated | View own reservations |
| PATCH | `/api/reservations/{id}/cancel` | Authenticated | Cancel own reservation |

## Register User

`POST /api/auth/register`

```json
{
  "name": "Example Student",
  "email": "student@example.com",
  "password": "ExamplePassword123!"
}
```

Returns HTTP 201. Duplicate email addresses return HTTP 409.

Passwords must contain 12–72 characters and must not exceed 72 UTF-8 bytes.

## Login

`POST /api/auth/login`

```json
{
  "email": "student@example.com",
  "password": "ExamplePassword123!"
}
```

Example response:

```json
{
  "accessToken": "<JWT>",
  "tokenType": "Bearer",
  "expiresIn": 3600
}
```

## Create Resource

`POST /api/admin/resources`

```json
{
  "name": "Computer Lab",
  "description": "University laboratory"
}
```

Returns HTTP 201. Resource names must be unique.

## Create Slot

`POST /api/admin/slots`

```json
{
  "resourceId": 1,
  "startTime": "2030-01-01T09:00:00Z",
  "endTime": "2030-01-01T10:00:00Z"
}
```

Use future timestamps. The end time must follow the start time. Overlapping slots for the same resource are rejected.

## Create Reservation

`POST /api/reservations`

Optional header:

```http
Idempotency-Key: booking-example-001
```

Request body:

```json
{
  "slotId": 1
}
```

A new reservation returns HTTP 201. A repeated successful request with the same user, key and slot returns HTTP 200 with the existing reservation. Reusing the key for a different slot returns HTTP 409.

## Cancel Reservation

`PATCH /api/reservations/{id}/cancel`

No request body is required. Only the reservation owner can cancel a confirmed reservation before the slot begins.

## HTTP Status Codes

| Code | Meaning |
|---|---|
| 200 | Successful request or idempotent replay |
| 201 | Record created |
| 400 | Invalid input |
| 401 | Missing or invalid authentication |
| 403 | Insufficient privileges |
| 404 | Resource or accessible reservation not found |
| 409 | Booking conflict, duplicate record or invalid state transition |

## Reservation Statuses

- CONFIRMED: Active reservation.
- CANCELLED: Cancelled by its owner.
- EXPIRED: Slot has ended and the expiration scheduler has processed it.
