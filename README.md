# AI-Powered Meal Planner

A full-stack meal planning application that helps students make better use of the ingredients they already have, reduce food waste and simplify weekly meal planning.

## Motivation

Planning meals around available ingredients, expiry dates and nutritional needs can be time-consuming. I built this project to explore how LLM-based agents and event-driven software architecture can work together to automate this process, while keeping the application responsive during meal plan generation.

## Features

- Manage fridge inventory, ingredient quantities and expiry dates.
- Generate weekly meal plans using specialised Claude-based agents.
- Receive expiry warnings and manage shopping lists.
- Update ingredient quantities based on generated meal plans.
- View meal plans and manage inventory through a React dashboard.

## Architecture

```mermaid
flowchart TD
    UI[React Dashboard] <-->|REST API| API[Spring Boot Backend]
    API --> DB[(PostgreSQL)]
    API --> Cache[(Redis)]
    API -->|Meal plan requests and expiry events| Kafka[Apache Kafka]
    Kafka --> Worker[Meal Plan Service]
    Worker -->|Meal plan requests| Agents[Claude Agent Workflow]
    Agents --> Worker
    Worker -->|Save plans and update inventory| DB
    Worker -->|Completion and expiry notifications| MQ[RabbitMQ]
```

Kafka handles asynchronous events, RabbitMQ handles notifications, PostgreSQL stores application data, and Redis caches ingredient inventories. Docker Compose manages the local infrastructure.

### Agent workflow

```mermaid
flowchart LR
    Recipe[Recipe Agent] --> Nutrition[Nutrition Agent]
    Nutrition --> Expiry[Expiry Agent]
    Expiry --> Portion[Portion Agent]
    Portion --> Merger[Merger Agent]
    Merger --> Plan[Meal Plan]
```

Five sequential Claude calls generate recipes, assess nutrition, consider expiry dates and portions, and combine the outputs into a final meal plan.

## Tech Stack

**Frontend:** React, JavaScript, CSS  
**Backend:** Java, Spring Boot, REST APIs  
**Messaging:** Apache Kafka, RabbitMQ  
**Data:** PostgreSQL, Redis  
**AI:** Anthropic Claude API  
**Infrastructure:** Docker Compose, Maven

## Running Locally

Requires Java 21, Node.js, npm, Docker Compose and a valid Anthropic API key. Configure local database and RabbitMQ credentials to match `docker-compose.yml`, exporting any environment variables referenced in the configuration. Keep credentials out of Git.

From the repository root, start the infrastructure:

```bash
docker compose up -d postgres redis rabbitmq zookeeper kafka kafka-init
```

Set `ANTHROPIC_API_KEY` in your shell, then start the backend:

```bash
./mvnw spring-boot:run
```

In a separate terminal, start the frontend:

```bash
cd dashboard
npm ci
npm start
```

Dashboard: http://localhost:3000 | Backend: http://localhost:8090

The current implementation is a local prototype with a fixed demo user. AI meal generation requires access to the Claude model configured in the backend.
