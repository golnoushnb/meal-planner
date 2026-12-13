# AI-Powered Meal Planner

An event-driven backend application that helps students plan meals around the ingredients they already have, manage their shopping lists and reduce food waste. The application combines a Spring Boot REST API with asynchronous messaging and a multi-agent LLM workflow powered by the Anthropic Claude API.

## Features

- Manage ingredient inventories, quantities and expiry dates.
- Generate weekly meal plans asynchronously from available ingredients.
- Use specialised LLM agents for recipe generation, nutrition analysis, expiry-aware planning and portion planning.
- Run scheduled expiry checks and publish alerts for ingredients approaching their expiry dates.
- Update ingredient quantities based on generated meal plans and add depleted ingredients to a shopping list.
- Store ingredients, meal plans and shopping items in PostgreSQL, with Redis used to cache ingredient inventories.

## Technology Stack

| Technology | Purpose |
| --- | --- |
| Java 21, Spring Boot 4.0.5 | REST API and backend services |
| Apache Kafka | Asynchronous meal-plan requests and ingredient-expiry events |
| RabbitMQ | Meal-plan completion and expiry-alert notifications |
| PostgreSQL, Spring Data JPA | Persistent storage |
| Redis | Ingredient inventory caching |
| Anthropic Claude API, Spring WebClient | LLM-based meal planning |
| Docker Compose | Local service orchestration |
| Maven, JUnit | Build tooling and basic application-context testing |

## Architecture

```mermaid
flowchart TD
    Client[API Client] --> API[Spring Boot REST API]
    API --> Inventory[Ingredient Service]
    Inventory --> DB[(PostgreSQL)]
    Inventory --> Cache[(Redis)]
    API --> Producer[Meal Plan Request]
    Producer --> Kafka[Apache Kafka]
    Inventory -->|Expiry events| Kafka
    Kafka -->|Meal plan requests| Agents[Claude Agent Workflow]
    Agents -->|Save plan and update inventory| DB
    Agents -->|Plan ready| Rabbit[RabbitMQ]
    Kafka -->|Expiry events| Alerts[Expiry Alert Handler]
    Alerts --> Rabbit
    Rabbit --> Queues[Notification Queues]
```

Kafka decouples meal-plan generation from incoming HTTP requests, while RabbitMQ provides targeted notifications through separate queues. PostgreSQL provides persistent storage and Redis holds cached inventory data. Scheduled expiry checks run daily at 08:00 in the application's scheduler time zone.

### LLM Workflow

Meal plans are generated through five sequential calls to Claude:

1. **Recipe agent:** proposes meals using available ingredients.
2. **Nutrition agent:** analyses the proposed meals.
3. **Expiry agent:** prioritises ingredients according to their expiry dates.
4. **Portion agent:** considers portion sizes.
5. **Merger agent:** combines the outputs into a final meal plan, including ingredient usage and shopping requirements.

The agents run sequentially to help manage API rate limits. Expiry alerts do not automatically trigger an LLM request; meal-plan generation is initiated through the REST API.

## Getting Started

### Prerequisites

- Java 21
- Docker with Docker Compose
- An Anthropic API key with access to the configured Claude model
- Git

### 1. Clone the repository

```bash
git clone https://github.com/golnoushnb/meal-planner.git
cd meal-planner
```

### 2. Configure environment variables

The following setup assumes that credentials in `src/main/resources/application.properties` and `docker-compose.yml` have been replaced with environment-variable references before publishing the repository.

Spring Boot configuration:

```properties
claude.api.key=${ANTHROPIC_API_KEY}
spring.datasource.password=${POSTGRES_PASSWORD}
spring.rabbitmq.password=${RABBITMQ_PASSWORD}
```

Docker Compose should use the matching variables for PostgreSQL and RabbitMQ (`POSTGRES_PASSWORD` and `RABBITMQ_DEFAULT_PASS` respectively), and `PGADMIN_EMAIL` / `PGADMIN_PASSWORD` if running pgAdmin.

Set the values in your terminal (replace the placeholders with your own local values):

```bash
export ANTHROPIC_API_KEY='your-api-key'
export POSTGRES_PASSWORD='your-local-postgres-password'
export RABBITMQ_PASSWORD='your-local-rabbitmq-password'
export PGADMIN_EMAIL='you@example.com'
export PGADMIN_PASSWORD='your-local-pgadmin-password'
```

Do not commit API keys, passwords or `.env` files. If necessary, update `claude.model` in `application.properties` to a model available to your API account.

### 3. Start the infrastructure

```bash
docker compose up -d
```

The Compose configuration provisions Kafka, ZooKeeper, RabbitMQ, Redis and PostgreSQL, together with Kafka UI, pgAdmin and Flink services. The Kafka initialisation service creates the required topics. Flink infrastructure is included, but the current application handles events through Spring Kafka consumers; no Flink processing job is included.

### 4. Run the application

Once the infrastructure is ready, start Spring Boot locally using the Maven wrapper:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

The REST API is configured to run at `http://localhost:8090`.

### Local service interfaces

| Service | Address |
| --- | --- |
| Meal Planner API | http://localhost:8090 |
| Kafka UI | http://localhost:8080 |
| RabbitMQ Management | http://localhost:15672 |
| Flink Dashboard | http://localhost:8081 |
| pgAdmin | http://localhost:5050 |

## REST API

| Method | Endpoint | Description |
| --- | --- | --- |
| POST | `/api/ingredients` | Add an ingredient |
| GET | `/api/ingredients` | List ingredients |
| POST | `/api/ingredients/{id}/used-up` | Move a depleted ingredient to the shopping list |
| DELETE | `/api/ingredients/{id}` | Delete an ingredient |
| GET | `/api/ingredients/shopping-list` | Retrieve the shopping list |
| POST | `/api/ingredients/shopping-list/{id}/bought` | Mark a shopping item as bought |
| POST | `/api/ingredients/check-expiry` | Trigger an expiry check |
| POST | `/api/meal-plans/generate` | Submit an asynchronous meal-plan request |
| GET | `/api/meal-plans` | Retrieve generated meal plans |
| GET | `/api/meal-plans/latest` | Retrieve the latest meal plan |

Ingredient creation, inventory retrieval and shopping-list retrieval accept a `userId` query parameter, which defaults to `student-001`.

### Example: Add an ingredient and generate a meal plan

Replace the example expiry date with a suitable future date before running the command.

```bash
curl -X POST 'http://localhost:8090/api/ingredients?userId=student-001' \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Rice",
    "quantity": "500",
    "unit": "g",
    "expiryDate": "2027-12-31"
  }'

curl -X POST http://localhost:8090/api/meal-plans/generate
```

Meal-plan generation is asynchronous. After the workflow completes, retrieve the result:

```bash
curl http://localhost:8090/api/meal-plans/latest
```

## Project Structure

```text
meal-planner/
├── src/
│   ├── main/
│   │   ├── java/uk/ac/ed/inf/mealplanner/
│   │   │   ├── config/       # Messaging, Redis and HTTP client configuration
│   │   │   ├── controller/   # REST endpoints
│   │   │   ├── model/        # Entities and event models
│   │   │   ├── repository/   # Data access
│   │   │   └── service/      # Business logic and LLM workflow
│   │   └── resources/       # Application configuration
│   └── test/                # Application-context test
├── docker-compose.yml
├── init.sql
├── pom.xml
└── mvnw
```

## Testing and Future Work

The repository includes a basic Spring Boot application-context test. With the local services running and environment variables configured, the test suite can be invoked with:

```bash
./mvnw test
```

This is a backend prototype intended for local development. Areas for further work include:

- Expanding unit and integration test coverage.
- Adding authentication and enforcing per-user isolation across all endpoints and meal-plan generation.
- Validating structured LLM outputs before updating ingredient quantities, including unit conversions and nutritional claims.
- Improving event retry handling, idempotency and cache consistency.
- Adding a frontend for ingredient management and meal-plan visualisation.

## Author

Golnoush Nematbakhsh — [GitHub](https://github.com/golnoushnb)
