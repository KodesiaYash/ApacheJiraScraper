# High-Level System Architecture: JIRA Scraping & Processing Pipeline

## System Overview

This document outlines the architecture of a distributed system that scrapes JIRA issues, processes them, and makes them available for LLM consumption. The system consists of two main components:

1. **JIRA Scraper Scheduler** (Producer)
2. **Data Transform Worker** (Consumer)

## High-Level Architecture

```mermaid
graph LR
    subgraph ScraperScheduler[JIRA Scraper Scheduler]
        A[Quartz Scheduler] -->|Triggers| B[JIRA API Client]
        B -->|Fetches| C[JIRA REST API]
        B -->|Publishes| D[Kafka Topics]
        B <-->|Checkpoints| E[(PostgreSQL)]
    end

    subgraph Kafka
        D -->|jira-issues| F[Data Transform Workers]
    end

    subgraph DataTransformWorker[Data Transform Worker]
        F -->|Consumes| G[Message Processor]
        G -->|Enriches| H[JIRA API]
        G -->|Transforms| I[Data Transformer]
        I -->|Stores| J[(MongoDB)]
        J -->|Feeds| K[LLM Services]
    end

    style ScraperScheduler fill:#f0f8ff,stroke:#333,stroke-width:2px
    style Kafka fill:#f5f5f5,stroke:#333,stroke-width:2px
    style DataTransformWorker fill:#f0fff0,stroke:#333,stroke-width:2px
```

## Component Interactions

### 1. JIRA Scraper Scheduler (Producer)
- **Purpose**: Periodically fetches JIRA issues and publishes them to Kafka
- **Key Features**:
  - Configurable scheduling (e.g., every 6 hours)
  - Checkpointing to track processed issues
  - Rate limiting and retry mechanisms
  - Fault-tolerant design

### 2. Kafka Message Broker
- **Role**: Decouples producers from consumers
- **Topics**:
  - `jira-issues`: Raw JIRA issues from the scraper
  - `jira-issues-dlq`: Failed messages for manual inspection
- **Benefits**:
  - Buffering during consumer downtime
  - Horizontal scalability
  - Message retention and replay capability

### 3. Data Transform Worker (Consumer)
- **Purpose**: Processes raw JIRA issues and stores them in a structured format
- **Key Features**:
  - Concurrent message processing
  - Data enrichment from JIRA API
  - Transformation to LLM-friendly format
  - Dead letter queue handling

## Key Architectural Features

### 1. Decoupled Architecture
- **Asynchronous Processing**: Producers and consumers operate independently
- **Loose Coupling**: Components communicate via Kafka topics
- **Independent Scaling**: Each component can be scaled based on load

### 2. Fault Tolerance
- **At-least-once Delivery**: Ensures no data loss
- **Dead Letter Queue**: Handles poison pills
- **Checkpointing**: Enables recovery from failures
- **Circuit Breakers**: Prevents cascading failures

### 3. Scalability
- **Horizontal Scaling**: Both workers can be scaled out
- **Partitioning**: Kafka topics can be partitioned for parallel processing
- **Stateless Workers**: Enables easy scaling

### 4. Data Consistency
- **Idempotent Operations**: Safe to retry operations
- **Exactly-once Processing**: Achieved through Kafka transactions
- **Data Validation**: Ensures data quality

### 5. Observability
- **Metrics**: Track system health and performance
- **Logging**: Centralized logging for debugging
- **Tracing**: End-to-end request tracking

## Data Flow

1. **Scheduling & Scraping**
   - Scheduler triggers at configured intervals
   - Fetches new/updated issues from JIRA API
   - Publishes raw issues to Kafka
   - Updates checkpoint in PostgreSQL

2. **Message Consumption**
   - Workers consume messages from Kafka
   - Each message contains a JIRA issue
   - Messages are processed in parallel

3. **Data Enrichment**
   - Fetches additional metadata from JIRA API
   - Enriches the issue with related data
   - Applies business rules and validations

4. **Transformation & Storage**
   - Transforms data to LLM-friendly format
   - Stores enriched data in MongoDB
   - Makes data available for LLM consumption

## Deployment Architecture

```mermaid
graph TD
    subgraph K8s_Cluster[Kubernetes Cluster]
        subgraph Scraper[Scraper Deployment]
            S1[Scraper Pod 1]
            S2[Scraper Pod 2]
        end
        
        subgraph Worker[Worker Deployment]
            W1[Worker Pod 1]
            W2[Worker Pod 2]
            W3[Worker Pod 3]
        end
        
        subgraph Kafka_Deployment[Kafka]
            K1[Kafka Broker 1]
            K2[Kafka Broker 2]
        end
        
        subgraph Database[Databases]
            P[(PostgreSQL)]
            M[(MongoDB)]
        end
        
        S1 & S2 -->|Publish| K1 & K2
        K1 & K2 -->|Consume| W1 & W2 & W3
        W1 & W2 & W3 -->|Read/Write| P & M
    end
    
    JIRA[JIRA Cloud] <-->|API| Scraper
    LLM[LLM Services] -->|Query| M
    
    style K8s_Cluster fill:#f9f9f9,stroke:#333,stroke-width:2px
    style JIRA fill:#e1f5fe,stroke:#333
    style LLM fill:#e8f5e9,stroke:#333
```

## Benefits of This Architecture

1. **Resilience**: Handles failures gracefully with minimal data loss
2. **Scalability**: Can handle varying loads by adding more workers
3. **Maintainability**: Clear separation of concerns
4. **Extensibility**: Easy to add new processors or data sinks
5. **Observability**: Built-in monitoring and logging

## Future Enhancements

1. **Stream Processing**: Add real-time analytics using Kafka Streams
2. **Schema Registry**: Enforce schema evolution for message formats
3. **Multi-region Deployment**: For global availability
4. **Advanced Observability**: 
   - **Distributed Tracing**: Implement OpenTelemetry for end-to-end request tracing across services
   - **Custom Metrics**: Add business-level metrics (e.g., issues processed per project, enrichment latency)
   - **Log Aggregation**: Centralize logs with structured metadata for better correlation
   - **Service Level Objectives (SLOs)**: Define and monitor SLOs for system reliability
   - **Anomaly Detection**: Implement ML-based anomaly detection for system metrics
   - **Real-time Dashboards**: Create Grafana dashboards for system health and business KPIs
   - **Alerting Framework**: Set up multi-level alerting with proper escalation paths
   - **Synthetic Monitoring**: Simulate user journeys to validate system behavior

5. **Automated Testing**: 
   - **End-to-end Testing**: Comprehensive testing of the entire pipeline
   - **Chaos Engineering**: Introduce controlled failures to test system resilience
   - **Performance Benchmarking**: Regular performance testing to identify bottlenecks

6. **Observability as Code**: 
   - Define monitoring and alerting configurations in code
   - Version control all observability configurations
   - Automated deployment of monitoring resources

7. **Enhanced Logging**:
   - Structured logging with consistent field naming
   - Request correlation IDs across services
   - Sampling for high-volume logs to reduce storage costs

8. **Client-Side Metrics**:
   - Track client experience metrics
   - Monitor API response times from different regions
   - Measure end-to-end processing latency
