# Library Management System

A Spring Boot-based library management system that provides a robust backend for managing library operations.

## Technologies Used

- **Java 17** - Core programming language
- **Spring Boot 3.4** - Application framework
- **Spring Data JPA** - Database interactions using Hibernate
- **Spring Security** - Authentication and Authorization
- **JWT (JSON Web Token)** - Stateless authentication
- **MySQL 8** - Relational database
- **Bean Validation** - Input validation (Hibernate Validator)

## Key Features

### Authentication & Authorization
- Login with JWT access and refresh tokens
- Accounts are created by admins only
- Role-based access control (Admin, Staff)
- Password encryption with BCrypt
- Stateless session management

### Book Management
- Create, Read, Update, Delete (CRUD) operations for books
- Manage book categories
- Handle book stock and availability
- Cover image upload (jpg, jpeg, png, gif, webp; up to 10 MB)
- Search by name or serial number

### Reader Management
- Manage reader profiles, status and card expiry date
- Look up the borrowings of a reader
- Support for different card types (Student, Teacher, etc.)

### Borrowing System
- Borrow and return books, with a 7-day loan period
- Suspended or blocked readers and expired cards cannot borrow
- Track book condition on return; lost books are not put back in stock
- List overdue borrowings, and weekly or monthly statistics

### Fine & Payment
- Overdue fine of 10,000 VND per day, plus an optional damage fine
- Record, complete, refund and list fine payments
- Support for different payment methods

### Notification System
- Email confirmation when a book is borrowed
- Daily reminder email at 8:00 for overdue books

## Project Structure

The project follows a standard 3-layer architecture (Controller-Service-Repository) with clear separation of concerns:

```
src/main/java/com/library/LibraryManagement
├── controller/     # REST API endpoints (Handling HTTP requests)
├── database/       # SQL script: schema and sample data (db.txt)
├── dto/            # Data Transfer Objects (Request/Response models)
├── entity/         # JPA Entities (Database tables mapping)
├── exception/      # Business exceptions and the global error handler
├── mapper/         # Object mapping (Entity <-> DTO)
├── payload/        # Standardized API response wrappers
├── repository/     # Data Access Layer (Spring Data JPA interfaces)
├── scheduler/      # Scheduled tasks (e.g., checking overdue books)
├── security/       # JWT filters and security configuration
├── service/        # Business logic interfaces
│   └── impl/       # Business logic implementations
└── utils/          # Utility classes (JwtUtils, etc.)
```

## Getting Started

### Prerequisites
- JDK 17 or later
- MySQL 8

Maven is not required, because the project includes the Maven Wrapper.

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/AndrewNguyenITVN/Library-Management-Springboot.git
   cd Library-Management-Springboot
   ```

2. **Create the database**

   The script creates the `library_management` database with its tables and sample data.

   > **Warning:** it starts with `DROP DATABASE`, so running it again deletes all existing data.

   ```bash
   mysql -u root -p --default-character-set=utf8mb4 -e "source src/main/java/com/library/LibraryManagement/database/db.txt"
   ```

3. **Create the configuration file**

   `application.yml` holds passwords and is ignored by git, so create it from the example:

   ```bash
   cp src/main/resources/application-example.yml src/main/resources/application.yml
   ```

   Then replace these values:

   | Setting | Value |
   |---|---|
   | `spring.datasource.username`, `password` | Your MySQL account |
   | `spring.mail.username`, `password` | A Gmail address and its app password. To turn email off, set `spring.mail.host` to `smtp.example.com` |
   | `jwt.accessTokenSecret`, `refreshTokenSecret` | Two different Base64 secrets, for example from `openssl rand -base64 48` |
   | `FileUpload.rootPath` | Folder for uploaded cover images, created if missing |

4. **Set the admin password**

   The sample data contains one admin (`admin`) and five staff accounts (`staff1` to `staff5`), with passwords stored as BCrypt hashes.
   To set your own password, generate a hash with any BCrypt tool, for example:

   ```bash
   docker run --rm httpd:alpine htpasswd -nbBC 12 admin YOUR_PASSWORD
   ```

   Then save the part after `admin:` from the MySQL prompt:

   ```sql
   UPDATE library_management.user SET password = 'YOUR_HASH' WHERE username = 'admin';
   ```

5. **Run the application**
   ```bash
   # Windows
   .\mvnw.cmd spring-boot:run

   # Linux and macOS
   sh ./mvnw spring-boot:run
   ```
   The API will be available at `http://localhost:8080`.

## Pagination

List endpoints for books, readers, borrowings and fine payments accept `page` (from 0, default 0) and `size` (1 to 100, default 20).
`data` holds the items of the requested page and `pagination` describes the full list:

```json
{
  "success": true,
  "data": [],
  "pagination": { "page": 0, "size": 20, "totalElements": 45, "totalPages": 3 }
}
```

Categories, the payments of a single borrowing, and borrowing statistics are returned in full.

## Security Configuration

The application uses a custom JWT filter to intercept requests.
- **Public endpoints:** `/api/auth/login`, `/api/auth/refresh-token` and `/api/auth/logout`
- **Protected endpoints:** Everything else requires a valid Bearer Token in the `Authorization` header.

Log in to get a token, then send it with each request:

```http
POST /api/auth/login
Content-Type: application/json

{ "username": "admin", "password": "YOUR_PASSWORD" }
```

```http
GET /api/books
Authorization: Bearer ACCESS_TOKEN
```

Access tokens last 15 minutes and refresh tokens 7 days by default.

## API Overview

| Path | Purpose | Admin only |
|---|---|---|
| `/api/auth` | Log in, refresh token, log out, create accounts | Create accounts (`/register`) |
| `/api/books` | List, search, create, update, delete books | Create, update, delete |
| `/api/categories` | List, create, update categories | Create, update |
| `/api/readers` | List, search, create, update readers | |
| `/api/borrowings` | Borrow, return, list, overdue list, statistics, pay a fine | Statistics (`/stats`) |
| `/api/fine-payments` | List, create, update, delete fine payments | Delete |

Everything not marked as admin only is available to both admin and staff.

## Running the tests

```bash
# Windows
.\mvnw.cmd test

# Linux and macOS
sh ./mvnw test
```

The tests use an in-memory H2 database, so they need neither MySQL nor `application.yml`.
