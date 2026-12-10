
# LLM Chatbot – AI-Powered Conversational Application

A secure, AI-powered conversational application developed using **Java 21, Spring Boot, Spring AI, Google Gemini, and PostgreSQL**.

This project provides a conversational AI platform where users can register, authenticate using JWT, create conversations, interact with Google Gemini, and retrieve their conversation history.

## Key Highlights

- AI-powered conversations using Google Gemini.
- User registration and authentication.
- JWT-based authentication and authorization.
- Secure password storage using BCrypt.
- User-specific conversation management.
- Persistent conversation history.
- RESTful APIs with Swagger documentation.
- Global exception handling and input validation.
- Unit testing using JUnit 5 and Mockito.
- Docker-based application deployment.

## Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java 21 |
| Backend Framework | Spring Boot 4.1.2 |
| AI Integration | Spring AI |
| AI Model | Google Gemini 3.5 Flash |
| Database | PostgreSQL 16 |
| Authentication | Spring Security + JWT |
| Password Encryption | BCrypt |
| API Documentation | Swagger / OpenAPI |
| Database Access | JDBC |
| Build Tool | Apache Maven |
| Containerization | Docker |
| Container Orchestration | Docker Compose |
| Testing | JUnit 5 + Mockito |
| IDE | Eclipse IDE |

## Architecture Overview

The application follows a layered architecture.

- **Controller Layer:** Handles incoming REST API requests.
- **Service Layer:** Implements business logic.
- **Repository Layer:** Communicates with PostgreSQL using JDBC.
- **Security Layer:** Handles JWT authentication and authorization.
- **AI Integration Layer:** Connects the application to Google Gemini through Spring AI.
- **Database Layer:** Stores users, conversations, and chat memory.

## Features

### 1. User Management

- Register new users.
- Validate user registration details.
- Prevent duplicate email registration.
- Securely store passwords using BCrypt.

### 2. Authentication and Security

- User login with email and password.
- JWT token generation and validation.
- Protect APIs using Spring Security.
- Restrict access to user-owned conversations.

### 3. AI Chat

- Send messages to Google Gemini.
- Receive AI-generated responses.
- Create new conversations automatically.
- Continue existing conversations.
- Maintain conversation context.

### 4. Conversation Management

- Create conversations.
- Retrieve user conversations.
- Retrieve individual conversations.
- Delete conversations.
- Support pagination and sorting.
- Automatically update conversation titles.

### 5. API Documentation

- Swagger UI integration.
- OpenAPI documentation.
- JWT Bearer authentication support.

### 6. Testing and Error Handling

- Unit testing using JUnit 5 and Mockito.
- Integration testing through API requests.
- Centralized exception handling.
- Structured API error responses.
- Request validation.

### 7. Docker Deployment

- Dockerized Spring Boot application.
- PostgreSQL container.
- Docker Compose configuration.
- Persistent PostgreSQL volume.
- Database health checks.
- Database initialization scripts.

## API Endpoints

**Base URL:**

`http://localhost:8082`

### Authentication APIs

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/users/register` | Register a new user | Public |
| POST | `/api/auth/login` | Authenticate user and generate JWT | Public |

### Chat APIs

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/chat` | Send a message to the AI chatbot | Protected |

### Conversation APIs

| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/api/conversations` | Create a conversation | Protected |
| GET | `/api/conversations` | Retrieve user conversations | Protected |
| GET | `/api/conversations/{id}` | Retrieve a specific conversation | Protected |
| DELETE | `/api/conversations/{id}` | Delete a conversation | Protected |

All protected endpoints require a valid JWT Bearer token.

## API Documentation

Swagger UI provides interactive API documentation and testing.

**Swagger URL:**

http://localhost:8082/swagger-ui/index.html

## Prerequisites

Install the following before running the application:

- Java JDK 21
- Apache Maven 3.9+
- Docker Desktop
- Google Gemini API Key

## Environment Configuration

Create a `.env` file in the project root directory.

Add the following environment variables:

```properties
GEMINI_API_KEY=your_gemini_api_key
DB_PASSWORD=your_database_password
APP_JWT_SECRET=your_base64_jwt_secret
```

**Security Note:** Never upload your `.env` file or expose API keys, database passwords, or JWT secrets on GitHub.

## Running the Application Using Docker Compose

### 1. Clone the Repository

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
cd llm-chatbot
```

Replace the placeholder with your actual GitHub repository URL after creating the repository.

### 2. Configure Environment Variables

Create the `.env` file in the project root and configure the required values.

### 3. Build and Start the Application

```bash
docker compose up --build -d
```

### 4. Check Running Containers

```bash
docker compose ps
```

### 5. View Application Logs

```bash
docker compose logs -f chatbot
```

### 6. Access the Application

Application:

http://localhost:8082

Swagger UI:

http://localhost:8082/swagger-ui/index.html

### 7. Stop the Application

```bash
docker compose down
```

## Running Tests

The project uses JUnit 5 and Mockito for unit testing.

### Execute All Tests

```bash
mvn clean test
```

### Build the Application

```bash
mvn clean package
```

### Skip Tests During Packaging

```bash
mvn clean package -DskipTests
```

## Database

The application uses PostgreSQL to store:

- User account information.
- Conversation details.
- AI chat memory.

Docker Compose provides a PostgreSQL 16 container with persistent volume storage.

## Project Structure

```text
llm-chatbot/
│
├── src/
│   ├── main/
│   │   ├── java/com/nowshath/llm/chatbot/
│   │   │   ├── LlmChatbotApplication.java
│   │   │   ├── ai/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── dto/
│   │   │   ├── entity/
│   │   │   ├── exception/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── store/
│   │   │
│   │   └── resources/
│   │       └── db/init/
│   │
│   └── test/
│
├── Dockerfile
├── compose.yaml
├── .dockerignore
├── pom.xml
└── README.md
```

## Future Enhancements

- Real-time chatbot responses using streaming.
- Support for multiple AI model providers.
- Frontend integration using React.
- Conversation search functionality.
- User profile management.
- Cloud deployment.
- CI/CD pipeline integration.

## Author

**NOWSHATH M**

Software Engineer | Java | Spring Boot | Full-Stack Development

- GitHub: [Nowshathtech97](https://github.com/Nowshathtech97)
- LinkedIn: [Nowshath M](https://www.linkedin.com/in/nowshathm/)

## License

This project is developed for learning and portfolio purposes.
