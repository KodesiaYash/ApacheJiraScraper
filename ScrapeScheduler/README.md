# JIRA Issue Scraper Scheduler

A robust, fault-tolerant service that periodically scrapes JIRA issues and publishes them to a Kafka stream for downstream processing.

## Overview

This service is designed to:
- Schedule and execute JIRA data collection jobs using Quartz
- Fetch issues from multiple JIRA projects with configurable intervals
- Maintain checkpoints in PostgreSQL to track the last processed issue
- Publish issues to Kafka topics for asynchronous processing
- Handle failures gracefully with automatic retries and exponential backoff

## Architecture

```mermaid
graph TD
    A[Quartz Scheduler] -->|Triggers| B[JIRA Client]
    B -->|Fetches| C[JIRA API]
    B -->|Publishes| D[Kafka]
    B <-->|Reads/Writes| E[(PostgreSQL)]
    D -->|Consumes| F[Worker Services]
```

## Key Features

### 🛡️ Fault Tolerance & Resilience
- **Automatic Retries**: Configurable retry logic with exponential backoff for both JIRA API and database operations
- **Checkpointing**: Persistent storage of last processed timestamp to prevent data loss on failures
- **Circuit Breaking**: Graceful degradation when dependent services are unavailable
- **Idempotent Operations**: Safe to retry operations without duplicating data

### ⚡ Performance
- **Batch Processing**: Efficiently processes issues in configurable batch sizes
- **Non-blocking I/O**: Uses reactive programming model for high throughput
- **Connection Pooling**: Optimized database and HTTP client configurations

### 🔄 Decoupled Architecture
- **Event-Driven**: Asynchronous processing via Kafka topics
- **Scalable Workers**: Multiple worker instances can process messages in parallel
- **Loose Coupling**: Services communicate through well-defined Kafka topics

## Getting Started

### Prerequisites
- Java 17+
- PostgreSQL 13+
- Kafka 2.8+
- Maven 3.6+

### Configuration

Edit `src/main/resources/application.properties`:

```properties
# JIRA Configuration
jira.api.base-url=https://your-jira-instance.atlassian.net
jira.api.page-size=100

# Retry Configuration
jira.api.retry-delay=1000
jira.api.max-retry-attempts=3
jira.api.max-backoff-ms=30000
jira.api.backoff-multiplier=2.0

# Database Configuration
spring.r2dbc.url=r2dbc:postgresql://localhost:5432/jira_scraper
spring.r2dbc.username=postgres
spring.r2dbc.password=postgres

# Kafka Configuration
kafka.server-address=localhost:9092
kafka.topic-issues=jira-issues

# Scheduler Configuration (cron expression)
jira.scheduler.cron=0 0 */6 * * ?  # Every 6 hours
```

### Building and Running

```bash
# Build the project
mvn clean package

# Run the application
java -jar target/ScrapeScheduler-0.0.1-SNAPSHOT.jar
```

## Deployment

The application is containerized and ready for Kubernetes deployment. See the `k8s/` directory for deployment manifests.

```bash
# Build Docker image
docker build -t jira-scraper-scheduler .

# Deploy to Kubernetes
kubectl apply -f k8s/
```

## Monitoring and Observability

The application exposes the following endpoints:
- `/actuator/health` - Application health status
- `/actuator/metrics` - Application metrics
- `/actuator/retry` - Retry statistics

## Error Handling

### Retry Strategy
- **Initial Delay**: 1 second
- **Max Attempts**: 3
- **Backoff Multiplier**: 2x
- **Max Backoff**: 30 seconds

### Error Scenarios
1. **Temporary JIRA API Failure**: Automatic retry with exponential backoff
2. **Database Unavailable**: Retry with circuit breaker pattern
3. **Kafka Unavailable**: Messages are buffered and retried
4. **Permanent Failures**: Logged and skipped to prevent blocking the pipeline
