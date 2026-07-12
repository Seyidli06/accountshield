# AccountShield - Secure User Account Management API

AccountShield is a secure user account management backend API built with Java Spring Boot.

The project solves the problem of managing user accounts securely by providing registration, email verification simulation, JWT-based authentication, refresh token rotation, profile management, admin user management, password hashing, validation, and centralized error handling.

This project was developed as a backend-focused security practice project using Spring Boot, Spring Security, PostgreSQL, JWT, BCrypt, MapStruct, and Swagger/OpenAPI.

---

## Description

AccountShield allows users to register, verify their email, log in, manage their own profile, change their password, and use JWT-based authentication.

Admins can manage users by listing all users, changing user statuses, and assigning roles.

The system also includes additional security features such as account lockout after repeated failed login attempts, refresh token rotation, BCrypt password hashing, email verification simulation, and consistent JSON error responses.

---

## Features

### Must-Have Features

- User registration with name, email, and password
- Unique email validation
- User login with JWT access token
- Authenticated profile view
- Authenticated profile update
- Admin user management
  - List users
  - Change user status
  - Assign roles
- BCrypt password hashing before storage
- Request validation
- Centralized error handling

### Bonus Features

- Refresh token support with token rotation
- Account lockout after repeated failed login attempts
- Email verification simulation using verification token

### Additional Features

- Change password endpoint
- Default admin seeder
- Swagger/OpenAPI documentation
- Custom security error responses
- Environment-variable based configuration
- MapStruct-based DTO mapping

---

## Tech Stack

- Java 21
- Spring Boot
- Spring Security
- Spring Data JPA
- PostgreSQL
- JWT
- BCrypt
- MapStruct
- Swagger/OpenAPI
- Maven
- Hibernate
- Lombok

---

## Project Structure

```text
accountshield
├── src
│   └── main
│       ├── java
│       │   └── com.adil.accountshield
│       │       ├── admin
│       │       ├── auth
│       │       ├── config
│       │       ├── docs
│       │       ├── exception
│       │       ├── profile
│       │       ├── security
│       │       ├── token
│       │       └── user
│       └── resources
│           └── application.yaml
├── .env.example
├── pom.xml
└── README.md
```

---

## Environment Variables

The application supports environment variables with fallback default values.

Create a `.env.example` file in the project root with the following content:

```env
DB_URL=jdbc:postgresql://localhost:5432/accountshield_db
DB_USERNAME=postgres
DB_PASSWORD=12345

JWT_SECRET=accountshield-super-secret-key-for-jwt-signing-minimum-32-bytes
JWT_EXPIRATION_MS=86400000
JWT_REFRESH_EXPIRATION_DAYS=7

DEFAULT_ADMIN_NAME=Admin
DEFAULT_ADMIN_EMAIL=admin@example.com
DEFAULT_ADMIN_PASSWORD=admin12345
```

The application uses these values in `application.yaml` like this:

```yaml
server:
  port: 8080

spring:
  application:
    name: accountshield

  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/accountshield_db}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:12345}

  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        format_sql: true

jwt:
  secret: ${JWT_SECRET:accountshield-super-secret-key-for-jwt-signing-minimum-32-bytes}
  expiration-ms: ${JWT_EXPIRATION_MS:86400000}
  refresh-expiration-days: ${JWT_REFRESH_EXPIRATION_DAYS:7}

app:
  admin:
    name: ${DEFAULT_ADMIN_NAME:Admin}
    email: ${DEFAULT_ADMIN_EMAIL:admin@example.com}
    password: ${DEFAULT_ADMIN_PASSWORD:admin12345}
```

---

## Setup Instructions

### 1. Clone the project

```bash
git clone <repository-url>
cd accountshield
```

### 2. Create PostgreSQL database

Make sure PostgreSQL is installed and running.

Then create the database:

```sql
CREATE DATABASE accountshield_db;
```

### 3. Configure database credentials

By default, the application uses:

```text
Database URL: jdbc:postgresql://localhost:5432/accountshield_db
Username: postgres
Password: 12345
```

These values can be changed through environment variables.

### 4. Compile the project

```bash
mvn clean compile
```

### 5. Run the application

```bash
mvn spring-boot:run
```

The application will start on:

```text
http://localhost:8080
```

---

## Default Admin User

When the application starts, it creates a default admin user if it does not already exist.

Default admin credentials:

```json
{
  "email": "admin@example.com",
  "password": "admin12345"
}
```

The default admin can be used to access admin-only endpoints.

---

## Swagger UI

Swagger UI is available after starting the application.

Open:

```text
http://localhost:8080/swagger-ui.html
```

or:

```text
http://localhost:8080/swagger-ui/index.html
```

OpenAPI JSON:

```text
http://localhost:8080/v3/api-docs
```

Swagger UI can be used to view and test all API endpoints directly from the browser.

---

## Authentication Flow

### Login

```http
POST /api/auth/login
```

Request body:

```json
{
  "email": "admin@example.com",
  "password": "admin12345"
}
```

Successful response:

```json
{
  "accessToken": "jwt-access-token-here",
  "refreshToken": "refresh-token-here",
  "tokenType": "Bearer"
}
```

Use the access token in protected endpoints:

```text
Authorization: Bearer jwt-access-token-here
```

---

## Email Verification Flow

When a new user registers, the account is created with:

```text
emailVerified = false
```

The API returns a verification token and verification URL in the register response.

In a real production system, this token would be sent to the user's email address. In this project, email verification is simulated by returning the token in the API response.

### Register new user

```http
POST /api/auth/register
```

Request body:

```json
{
  "name": "Verify Test",
  "email": "verifytest@example.com",
  "password": "password123"
}
```

Example response:

```json
{
  "user": {
    "id": 5,
    "name": "Verify Test",
    "email": "verifytest@example.com",
    "role": "USER",
    "status": "ACTIVE",
    "emailVerified": false
  },
  "verificationToken": "verification-token-here",
  "verificationUrl": "/api/auth/verify-email?token=verification-token-here"
}
```

Before verification, login will fail:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 403,
  "error": "Forbidden",
  "message": "Email address is not verified",
  "path": "/api/auth/login",
  "validationErrors": null
}
```

### Verify email

```http
GET /api/auth/verify-email?token=verification-token-here
```

Successful response:

```json
{
  "message": "Email verified successfully"
}
```

After successful verification, the user can log in normally.

Verification tokens are one-time-use. After successful verification, the token is removed from the database.

---

## Refresh Token Rotation

The login endpoint returns both an access token and a refresh token.

Access tokens are used to access protected endpoints.

Refresh tokens are used to get a new access token without logging in again.

### Refresh token request

```http
POST /api/auth/refresh
```

Request body:

```json
{
  "refreshToken": "refresh-token-here"
}
```

Successful response:

```json
{
  "accessToken": "new-access-token",
  "refreshToken": "new-refresh-token",
  "tokenType": "Bearer"
}
```

The old refresh token is revoked after use.

This means the same refresh token cannot be used twice.

If an old refresh token is reused, the API returns:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 400,
  "error": "Bad Request",
  "message": "Refresh token has been revoked",
  "path": "/api/auth/refresh",
  "validationErrors": null
}
```

---

## Account Lockout

If a user enters the wrong password repeatedly, the account is temporarily locked.

Current behavior:

```text
Maximum failed login attempts: 5
Lock duration: 15 minutes
```

After too many failed login attempts, the API returns:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 403,
  "error": "Forbidden",
  "message": "Too many failed login attempts. Account is locked for 15 minutes",
  "path": "/api/auth/login",
  "validationErrors": null
}
```

Admins can unlock the user by changing the user status back to `ACTIVE`.

---

## API Endpoints

### Auth Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register a new user |
| POST | `/api/auth/login` | Public | Login and receive tokens |
| POST | `/api/auth/refresh` | Public | Generate new access and refresh token |
| GET | `/api/auth/verify-email?token=...` | Public | Verify user email |

### Profile Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/profile/me` | Authenticated | Get current user profile |
| PUT | `/api/profile/me` | Authenticated | Update current user profile |
| PATCH | `/api/profile/me/password` | Authenticated | Change current user password |

### Admin Endpoints

| Method | Endpoint | Access | Description |
|---|---|---|---|
| GET | `/api/admin/users` | ADMIN | List all users |
| PATCH | `/api/admin/users/{id}/status` | ADMIN | Change user status |
| PATCH | `/api/admin/users/{id}/role` | ADMIN | Change user role |

---

## Usage Examples

### Register

```http
POST /api/auth/register
```

Request body:

```json
{
  "name": "Adil",
  "email": "adil@example.com",
  "password": "password123"
}
```

Example response:

```json
{
  "user": {
    "id": 1,
    "name": "Adil",
    "email": "adil@example.com",
    "role": "USER",
    "status": "ACTIVE",
    "emailVerified": false
  },
  "verificationToken": "verification-token-here",
  "verificationUrl": "/api/auth/verify-email?token=verification-token-here"
}
```

---

### Login

```http
POST /api/auth/login
```

Request body:

```json
{
  "email": "adil@example.com",
  "password": "password123"
}
```

Example response:

```json
{
  "accessToken": "jwt-access-token-here",
  "refreshToken": "refresh-token-here",
  "tokenType": "Bearer"
}
```

---

### Refresh Token

```http
POST /api/auth/refresh
```

Request body:

```json
{
  "refreshToken": "refresh-token-here"
}
```

Example response:

```json
{
  "accessToken": "new-jwt-access-token-here",
  "refreshToken": "new-refresh-token-here",
  "tokenType": "Bearer"
}
```

---

### Verify Email

```http
GET /api/auth/verify-email?token=verification-token-here
```

Example response:

```json
{
  "message": "Email verified successfully"
}
```

---

### Get My Profile

```http
GET /api/profile/me
```

Header:

```text
Authorization: Bearer jwt-access-token-here
```

Example response:

```json
{
  "id": 1,
  "name": "Adil",
  "email": "adil@example.com",
  "role": "USER",
  "status": "ACTIVE",
  "emailVerified": true
}
```

---

### Update My Profile

```http
PUT /api/profile/me
```

Header:

```text
Authorization: Bearer jwt-access-token-here
```

Request body:

```json
{
  "name": "Adil Updated",
  "email": "adilupdated@example.com"
}
```

Example response:

```json
{
  "id": 1,
  "name": "Adil Updated",
  "email": "adilupdated@example.com",
  "role": "USER",
  "status": "ACTIVE",
  "emailVerified": true
}
```

---

### Change Password

```http
PATCH /api/profile/me/password
```

Header:

```text
Authorization: Bearer jwt-access-token-here
```

Request body:

```json
{
  "currentPassword": "password123",
  "newPassword": "newpassword123"
}
```

Successful response:

```text
204 No Content
```

---

### List Users

```http
GET /api/admin/users
```

Header:

```text
Authorization: Bearer admin-jwt-access-token-here
```

Requires `ADMIN` role.

Example response:

```json
[
  {
    "id": 1,
    "name": "Admin",
    "email": "admin@example.com",
    "role": "ADMIN",
    "status": "ACTIVE",
    "emailVerified": true
  },
  {
    "id": 2,
    "name": "Adil",
    "email": "adil@example.com",
    "role": "USER",
    "status": "ACTIVE",
    "emailVerified": true
  }
]
```

---

### Change User Status

```http
PATCH /api/admin/users/{id}/status
```

Header:

```text
Authorization: Bearer admin-jwt-access-token-here
```

Request body:

```json
{
  "status": "DISABLED"
}
```

Example response:

```json
{
  "id": 2,
  "name": "Adil",
  "email": "adil@example.com",
  "role": "USER",
  "status": "DISABLED",
  "emailVerified": true
}
```

Available statuses:

```text
ACTIVE
DISABLED
LOCKED
```

---

### Change User Role

```http
PATCH /api/admin/users/{id}/role
```

Header:

```text
Authorization: Bearer admin-jwt-access-token-here
```

Request body:

```json
{
  "role": "ADMIN"
}
```

Example response:

```json
{
  "id": 2,
  "name": "Adil",
  "email": "adil@example.com",
  "role": "ADMIN",
  "status": "ACTIVE",
  "emailVerified": true
}
```

Available roles:

```text
USER
ADMIN
```

---

## Text-Based API Output Examples

This project does not include screenshot files. Instead, the README provides text-based request and response examples for the main API flows.

### Successful Login Output

```json
{
  "accessToken": "jwt-access-token-here",
  "refreshToken": "refresh-token-here",
  "tokenType": "Bearer"
}
```

### Successful Admin Users Output

```json
[
  {
    "id": 1,
    "name": "Admin",
    "email": "admin@example.com",
    "role": "ADMIN",
    "status": "ACTIVE",
    "emailVerified": true
  },
  {
    "id": 2,
    "name": "Adil",
    "email": "adil@example.com",
    "role": "USER",
    "status": "ACTIVE",
    "emailVerified": true
  }
]
```

### Successful Email Verification Output

```json
{
  "message": "Email verified successfully"
}
```

### Refresh Token Rotation Output

```json
{
  "accessToken": "new-jwt-access-token-here",
  "refreshToken": "new-refresh-token-here",
  "tokenType": "Bearer"
}
```

---

## Validation Rules

### Register Request

| Field | Rule |
|---|---|
| name | Required |
| email | Required and must be valid email format |
| password | Required and minimum 8 characters |

### Login Request

| Field | Rule |
|---|---|
| email | Required and must be valid email format |
| password | Required |

### Change Password Request

| Field | Rule |
|---|---|
| currentPassword | Required |
| newPassword | Required and minimum 8 characters |

### Refresh Token Request

| Field | Rule |
|---|---|
| refreshToken | Required |

---

## Error Response Format

The API returns centralized JSON error responses.

Example validation error:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "validationErrors": {
    "email": "Email format is invalid",
    "password": "Password must be at least 8 characters"
  }
}
```

Example duplicate email error:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 409,
  "error": "Conflict",
  "message": "Email already exists",
  "path": "/api/auth/register",
  "validationErrors": null
}
```

Example unauthorized error:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 401,
  "error": "Unauthorized",
  "message": "Authentication is required to access this resource",
  "path": "/api/profile/me",
  "validationErrors": null
}
```

Example forbidden error:

```json
{
  "timestamp": "2026-07-09T02:58:10.3295289",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have permission to access this resource",
  "path": "/api/admin/users",
  "validationErrors": null
}
```

---

## Security

- Passwords are never stored in plain text.
- Passwords are hashed using BCrypt.
- JWT is used for stateless authentication.
- Refresh token rotation is implemented.
- Old refresh tokens are revoked after use.
- Email verification is simulated using verification tokens.
- Admin endpoints are protected by role-based authorization.
- Repeated failed login attempts temporarily lock the account.
- Security errors return consistent JSON responses.
- Sensitive configuration values can be overridden using environment variables.

---

## Project Status

### Must-Have Requirements

| Requirement | Status |
|---|---|
| User Registration | Completed |
| User Login with JWT | Completed |
| Profile API | Completed |
| Admin User Management | Completed |
| BCrypt Password Security | Completed |
| Validation and Centralized Error Handling | Completed |

### Bonus Requirements

| Requirement | Status |
|---|---|
| Refresh Token Support with Token Rotation | Completed |
| Account Lockout after Repeated Failed Login Attempts | Completed |
| Email Verification Simulation using Verification Token | Completed |

---

## Author

Developed as a secure Spring Boot backend project.

---

## License

This project is for educational and portfolio purposes.
