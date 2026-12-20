# Student Management System

REST API for managing college student records, built with Spring Boot, Spring Data JPA, and MySQL.

## Features

- Full CRUD endpoints for student records (`/api/students`)
- Request payload validation using Jakarta Bean Validation
- Case-insensitive email uniqueness checks and input trimming/normalization
- Centralized JSON error responses (`400`, `404`, `409`, `500`) via `@RestControllerAdvice`
- Isolated H2 integration and Mockito unit tests

## Technology Stack

- Java 21 (compiled with `--release 21`)
- Spring Boot 4.2.1 (Web MVC, Data JPA, Validation)
- MySQL 8.0+ (`mysql-connector-j`)
- H2 Database (test scope)
- JUnit 6, Mockito, Spring MockMvc
- Apache Maven 3.9+

## Project Structure

```text
Student-Management-System/
├── database/
│   └── schema.sql
├── src/
│   ├── main/
│   │   ├── java/com/college/sms/
│   │   │   ├── StudentManagementSystemApplication.java
│   │   │   ├── controller/
│   │   │   │   └── StudentController.java
│   │   │   ├── exception/
│   │   │   │   ├── DuplicateEmailException.java
│   │   │   │   ├── ErrorResponse.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   └── StudentNotFoundException.java
│   │   │   ├── model/
│   │   │   │   └── Student.java
│   │   │   ├── repository/
│   │   │   │   └── StudentRepository.java
│   │   │   └── service/
│   │   │       └── StudentService.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/college/sms/
│       │   ├── controller/
│       │   │   └── StudentControllerIntegrationTest.java
│       │   └── service/
│       │       └── StudentServiceTest.java
│       └── resources/
│           └── application-test.properties
├── application-local.properties.example
├── .gitignore
└── pom.xml
```

## MySQL Setup

### 1. Create the Database and Table

Run [database/schema.sql](database/schema.sql) in MySQL 8.0+:

```bash
mysql -u root -p < database/schema.sql
```

Or execute the SQL directly:

```sql
CREATE DATABASE IF NOT EXISTS student_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE student_management;

CREATE TABLE IF NOT EXISTS students (
    id BIGINT NOT NULL AUTO_INCREMENT,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    email VARCHAR(100) NOT NULL,
    course VARCHAR(100) NOT NULL,
    enrollment_year INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_students_email UNIQUE (email),
    CONSTRAINT chk_students_enrollment_year CHECK (enrollment_year BETWEEN 2000 AND 2100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 2. Configure Local Credentials

The active profile defaults to `local`. Choose one of the following (never commit real passwords):

**Option A — `application-local.properties` (recommended for local runs):**

Copy `application-local.properties.example` to `application-local.properties` in the project root (or `src/main/resources/application-local.properties` if running from outside the project root) and set your credentials:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/student_management
spring.datasource.username=your_mysql_username
spring.datasource.password=your_mysql_password
```

**Option B — Environment variables:**

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/student_management"
$env:DB_USERNAME = "your_mysql_username"
$env:DB_PASSWORD = "your_mysql_password"
$env:SERVER_PORT = "8080"
```

## How to Run

Start the application from the project root:

```bash
mvn spring-boot:run
```

Or build and run the JAR:

```bash
mvn clean package
java -jar target/student-management-system-1.0.0.jar
```

The API listens on `http://localhost:8080` by default.

## REST Endpoints

| Method | Path | Description | Success Status |
| --- | --- | --- | --- |
| `POST` | `/api/students` | Add a new student | `201 Created` |
| `GET` | `/api/students` | List all students (ordered by ID) | `200 OK` |
| `GET` | `/api/students/{id}` | Get a student by ID | `200 OK` |
| `PUT` | `/api/students/{id}` | Update an existing student | `200 OK` |
| `DELETE` | `/api/students/{id}` | Delete a student | `204 No Content` |

### Validation Rules

- `firstName`: required, non-blank, max 50 characters
- `lastName`: required, non-blank, max 50 characters
- `email`: required, valid email format, max 100 characters, unique (case-insensitive)
- `course`: required, non-blank, max 100 characters
- `enrollmentYear`: required integer between `2000` and `2100`

### Example Requests and Responses

#### Create Student (`POST /api/students`)

Request:

```json
{
  "firstName": "Aarav",
  "lastName": "Sharma",
  "email": "aarav.sharma@college.edu",
  "course": "Computer Science",
  "enrollmentYear": 2025
}
```

Response (`201 Created`, includes `Location: http://localhost:8080/api/students/1`):

```json
{
  "id": 1,
  "firstName": "Aarav",
  "lastName": "Sharma",
  "email": "aarav.sharma@college.edu",
  "course": "Computer Science",
  "enrollmentYear": 2025
}
```

#### List Students (`GET /api/students`)

Response (`200 OK`):

```json
[
  {
    "id": 1,
    "firstName": "Aarav",
    "lastName": "Sharma",
    "email": "aarav.sharma@college.edu",
    "course": "Computer Science",
    "enrollmentYear": 2025
  }
]
```

#### Update Student (`PUT /api/students/1`)

Request:

```json
{
  "firstName": "Aarav",
  "lastName": "Verma",
  "email": "aarav.sharma@college.edu",
  "course": "Data Science",
  "enrollmentYear": 2025
}
```

Response (`200 OK`):

```json
{
  "id": 1,
  "firstName": "Aarav",
  "lastName": "Verma",
  "email": "aarav.sharma@college.edu",
  "course": "Data Science",
  "enrollmentYear": 2025
}
```

#### Validation Error (`400 Bad Request`)

```json
{
  "timestamp": "2026-12-20T20:42:38.9366733",
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields are invalid",
  "path": "/api/students",
  "fieldErrors": {
    "email": "Email must be valid",
    "enrollmentYear": "Enrollment year must be 2000 or later"
  }
}
```

#### Not Found (`404 Not Found`) / Duplicate Email (`409 Conflict`)

```json
{
  "timestamp": "2026-12-20T20:42:39.1042150",
  "status": 404,
  "error": "Not Found",
  "message": "Student not found with id: 99",
  "path": "/api/students/99"
}
```

```json
{
  "timestamp": "2026-12-20T20:42:39.2104820",
  "status": 409,
  "error": "Conflict",
  "message": "A student with email 'aarav.sharma@college.edu' already exists",
  "path": "/api/students"
}
```

## Testing

Tests run against an isolated in-memory H2 database (`test` profile) and do not require a local MySQL instance:

```bash
mvn clean test
```
