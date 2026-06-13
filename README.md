# Kafka Order Processing Demo

A multi-service demo application showing how Apache Kafka works with Spring Boot and React.

## Architecture

```
                    ┌──────────────────┐
                    │  Kafka Broker    │
                    │  (localhost:9092)│
                    └──┬──────┬──────┬─┘
                       │      │      │
          orders.create│      │      │orders.status
                       ▼      ▼      ▼
              ┌──────────┐ ┌──────────┐ ┌──────────┐
              │ Inventory│ │Notificat.│ │ Analytics│
              │ Service  │ │ Service  │ │ Service  │
              │ :8081    │ │ :8082    │ │ :8083    │
              └──────────┘ └──────────┘ └──────────┘
                       ▲
                       │ POST /api/orders
              ┌──────────────────┐
              │  Order Service   │
              │  :8080           │
              └──────────────────┘
                       ▲
                       |
              ┌──────────────────┐
              │   React Frontend │
              │   :5173          │
              └──────────────────┘
```

## Prerequisites

- Java 25
- Docker & Docker Compose
- Node.js 18+
- Maven 3.8+

## Quick Start

### 1. Start Kafka

```bash
docker-compose up -d
```

Wait for Kafka to be ready (check with `docker-compose ps`).

### 2. Build common module

```bash
cd common
mvn clean install
cd ..
```

### 3. Run each Spring Boot service

Open 4 terminal windows:

```bash
# Terminal 1
cd order-service
mvn spring-boot:run

# Terminal 2
cd inventory-service
mvn spring-boot:run

# Terminal 3
cd notification-service
mvn spring-boot:run

# Terminal 4
cd analytics-service
mvn spring-boot:run
```

### 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 in your browser.

## How It Works

### Kafka Topics

| Topic             | Producer         | Consumers                          |
|-------------------|------------------|------------------------------------|
| `orders.created`  | order-service    | inventory, notification, analytics |
| `orders.status`   | inventory-service| order-service                      |

### Consumer Groups

Each service uses a unique consumer group so all receive every message independently:

| Service            | Group Name           |
|--------------------|----------------------|
| inventory-service  | inventory-group      |
| notification-service | notification-group |
| analytics-service  | analytics-group      |

### Order Flow

1. Frontend sends `POST /api/orders?customerId=xxx` to the order-service
2. Order-service publishes an `OrderEvent` to `orders.created` topic
3. All three downstream services consume the event:
   - **inventory-service** checks stock, reserves items, publishes `OrderStatusEvent` to `orders.status`
   - **notification-service** logs a notification (fire-and-forget)
   - **analytics-service** increments order counters
4. Order-service receives the status update and streams it to the frontend via SSE
5. Frontend displays the live status: CREATED → CONFIRMED or FAILED

## API Endpoints

| Method | Endpoint                    | Description                    |
|--------|-----------------------------|--------------------------------|
| POST   | /api/orders?customerId=xxx  | Create an order                |
| GET    | /api/orders/{id}/status     | SSE stream of status updates   |
| GET    | /api/analytics              | Current analytics counts       |

## Verify Consumer Groups

```bash
docker exec kafka kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --list
```

View details of a specific group:

```bash
docker exec kafka kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --group inventory-group \
  --describe
```

## Ports

| Service              | Port  |
|----------------------|-------|
| order-service        | 8080  |
| inventory-service    | 8081  |
| notification-service | 8082  |
| analytics-service    | 8083  |
| frontend (dev)       | 5173  |
