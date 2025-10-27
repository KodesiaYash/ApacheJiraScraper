# JIRA Issue Data Transformer

A distributed, fault-tolerant service that processes JIRA issues from Kafka, enriches them with additional metadata, and stores them in MongoDB for LLM consumption.

## Architecture Overview

```mermaid
graph TD
    A[Kafka Topic] --> B[DataTransformWorker]
    B --> C[Apache JIRA API]
    B --> D[Data Transformation]
    D --> E[MongoDB]
    E --> F[LLM Consumption]
```

## JSONL Data Transformation

The service transforms raw Jira issues into a structured JSONL format before storage, ensuring consistency and ease of use for downstream LLM processing.

### Transformation Process
1. **Input**: Raw Jira issue from Kafka
2. **Transformation**:
   - Extract and structure core fields (key, summary, description, etc.)
   - Process and flatten complex nested structures
   - Handle custom fields and metadata
   - Extract and format comments
   - Add processing metadata
3. **Output**: Structured JSONL document stored in MongoDB

### Example JSONL Output
```json
{
  "jiraKey": "PROJ-123",
  "projectKey": "PROJ",
  "issueType": "Task",
  "status": "In Progress",
  "summary": "Implement data transformation",
  "description": "Transform Jira data into structured format...",
  "reporter": {
    "displayName": "John Doe",
    "email": "john@example.com"
  },
  "comments": [
    {
      "author": "Jane Smith",
      "body": "This is a comment",
      "created": "2025-10-27T07:46:08Z"
    }
  ],
  "created": "2025-10-26T10:00:00Z",
  "updated": "2025-10-27T07:30:00Z",
  "metadata": {
    "processedAt": "2025-10-27T07:46:08Z",
    "processorVersion": "1.0.0"
  }
}
```

### Key Benefits
- **Consistent Structure**: Uniform format for all issues
- **LLM-Friendly**: Optimized for machine learning processing
- **Extensible**: Easy to add new fields or transformations
- **Efficient Storage**: Optimized for query performance

## Key Features

### 1. Distributed & Scalable
- **Stateless Design**: Each worker instance operates independently, enabling horizontal scaling
- **Kafka Consumer Groups**: Multiple instances can process messages in parallel while maintaining message ordering per partition
- **Containerized**: Easy deployment using Docker and Kubernetes

### 2. Fault Tolerance
- **At-least-once Processing**: Ensures no data loss during processing
- **Dead Letter Queue**: Failed messages are moved to a DLQ for investigation
- **Checkpointing**: Tracks processed offsets to prevent data loss on restarts

### 3. Data Enrichment
- **JIRA Metadata Enrichment**: Enhances raw issues with additional context from JIRA API
- **Field Normalization**: Standardizes data formats for consistent LLM consumption
- **Incremental Updates**: Efficiently updates only changed fields in MongoDB

### 4. Performance Optimizations
- **Bulk Operations**: Uses MongoDB bulk writes for improved throughput
- **Connection Pooling**: Efficient database connection management
- **Async Processing**: Non-blocking I/O operations for better resource utilization

## Data Flow

1. **Consumption**:
   - Polls messages from configured Kafka topic
   - Each message contains a project ID and JIRA issue data
   - Messages are processed in parallel based on partition assignment

2. **Enrichment**:
   - Fetches additional metadata from JIRA API
   - Transforms and normalizes data fields
   - Applies business logic and validations

3. **Persistence**:
   - Uses MongoDB's atomic `findAndModify` for upsert operations
   - Maintains data consistency with proper error handling
   - Implements retry mechanisms for transient failures

## Configuration

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker addresses | `localhost:9092` |
| `KAFKA_TOPIC` | Source Kafka topic | `jira-issues` |
| `MONGODB_URI` | MongoDB connection string | `mongodb://localhost:27017` |
| `MONGODB_DATABASE` | Target database name | `jira_llm` |
| `JIRA_API_BASE_URL` | Base URL for JIRA REST API | `https://issues.apache.org/jira/rest/api/2` |

### JIRA API Endpoints

- **Get Issue by ID**: `GET {baseUrl}/issue/{issueIdOrKey}?expand=renderedFields,names`
- **Search Issues**: `GET {baseUrl}/search?jql=key={issueKey}`

> **Note**: For public JIRA instances like Apache's, no authentication is required. For private instances, configure appropriate authentication methods.

## Performance Considerations

### Backpressure Handling
The application implements reactive backpressure to handle varying message rates:
- Uses `onBackpressureBuffer` for temporary spikes
- Implements `limitRate` for controlled consumption
- Configurable batch sizes for database operations

### Memory Management
- Uses reactive operators to control memory usage
- Implements chunking for large datasets
- Configurable buffer sizes for stream processing

### Monitoring
- Exposes reactive metrics via Micrometer
- Tracks message processing latency
- Monitors backpressure and queue depths

### Configuration Example
```yaml
spring:
  data:
    mongodb:
      reactive:
        connection-pool:
          max-size: 100
          min-size: 10
  kafka:
    consumer:
      properties:
        max.poll.records: 100
    reactive:
      backpressure:
        low: 32
        high: 64

app:
  processing:
    concurrency: 4
    buffer-size: 1000
    timeout-ms: 5000
```

## Deployment

### Prerequisites
- Java 17+
- Apache Kafka
- MongoDB 5.0+
- Docker (optional)

### Using Docker

```bash
docker build -t jira-data-transform-worker .
docker run -d \
  -e KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
  -e MONGODB_URI=mongodb://mongo:27017 \
  -e JIRA_API_URL=https://your-jira-instance.atlassian.net \
  -e JIRA_API_USERNAME=your-email@example.com \
  -e JIRA_API_TOKEN=your-api-token \
  jira-data-transform-worker
```

### Kubernetes

Deploy using the provided Kubernetes manifests in the `k8s/` directory:

```bash
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/config.yaml
kubectl apply -f k8s/deployment.yaml

## Monitoring & Observability

- **Metrics**: Exposes Prometheus metrics for monitoring
- **Logging**: Structured JSON logging with correlation IDs
- **Tracing**: Distributed tracing

## Features

- **Reactive Architecture**: Built on Project Reactor for non-blocking, asynchronous processing
- **Kafka Consumer**: Reactive Kafka consumer for efficient message processing
- **JIRA API Integration**: Non-blocking HTTP client for JIRA API calls
- **MongoDB Storage**: Reactive MongoDB repository for efficient data access
- **Error Handling**: Reactive Dead Letter Queue (DLQ) with backpressure support
- **Scalability**: Stateless design with reactive streams for horizontal scaling
- **Resilience**: Reactive retries, timeouts, and circuit breakers

## Reactive Architecture

The application leverAGES Project Reactor's `Mono` and `Flux` types to implement a fully non-blocking, backpressure-aware data processing pipeline:

```java
// Example reactive pipeline
Flux<JiraIssue> kafkaFlux = kafkaReceiver.receive()
    .doOnNext(record -> log.debug("Received record: {}", record))
    .map(record -> {
        try {
            return objectMapper.readValue(record.value(), JiraIssue.class);
        } catch (Exception e) {
            throw new ProcessingException("Deserialization failed", e);
        }
    })
    .flatMap(issue -> 
        jiraEnrichmentService.enrich(issue)
            .timeout(Duration.ofSeconds(30))
            .onErrorResume(e -> {
                log.error("Enrichment failed for issue: " + issue.getKey(), e);
                return Mono.error(e);
            })
    )
    .flatMap(enrichedIssue -> 
        mongoRepository.save(enrichedIssue)
            .retryWhen(Retry.backoff(3, Duration.ofMillis(100)))
    );
```

### Key Reactive Components

1. **Reactive Kafka Consumer**
   - Uses `ReactiveKafkaConsumerTemplate` for non-blocking message consumption
   - Implements backpressure handling
   - Supports reactive error handling and retries

2. **Non-blocking JIRA Client**
   - Uses `WebClient` for reactive HTTP requests
   - Implements retry with exponential backoff
   - Handles timeouts and circuit breaking

3. **Reactive MongoDB**
   - Uses `ReactiveMongoTemplate` and `ReactiveMongoRepository`
   - Supports reactive transactions
   - Implements reactive query operations

4. **Error Handling**
   - Reactive error handling with `onErrorResume`, `onErrorContinue`
   - Dead Letter Queue integration with reactive publishing
   - Circuit breakers for external service calls of JIRA updates

- **Latency**: Optimized for near real-time processing
- **Resource Usage**: Efficient memory and CPU utilization


## Future Improvements

### 1. Optimized JIRA Issue Updates

#### Current Implementation
- All incoming JIRA issues are processed and stored regardless of their update timestamp
- This can lead to unnecessary processing and database operations for unchanged issues

#### Planned Enhancement

1. **Timestamp-based Update Filtering**
   - Compare `updated` timestamp of incoming issues with stored versions
   - Skip processing if the incoming issue is not newer than the stored version
   - Implement efficient timestamp comparison using MongoDB queries

2. **Implementation Approach**
   ```java
   @Repository
   public interface JiraIssueRepository extends ReactiveMongoRepository<JiraIssue, String> {
       @Query("{'key': ?0, 'fields.updated': {$lt: ?1}}")
       Mono<JiraIssue> findIfNewer(String key, Instant updated);
   }
   
   // In service layer
   public Mono<JiraIssue> processIssue(JiraIssue incoming) {
       return repository.findIfNewer(incoming.getKey(), incoming.getFields().getUpdated())
           .flatMap(existing -> {
               // Only process if existing is older or doesn't exist
               return processAndSave(incoming);
           })
           .switchIfEmpty(Mono.defer(() -> processAndSave(incoming)));
   }
   ```

3. **Benefits**
   - Reduces unnecessary processing of unchanged issues
   - Lowers database write operations
   - Improves overall system throughput
   - Reduces load on external JIRA API

### 2. Enhanced Checkpointing

#### Current Implementation
- The service currently relies on Kafka's built-in offset management for tracking processed messages
- Offsets are committed after successful message processing or DLQ publishing

#### Planned Enhancements

1. **Distributed Checkpointing**
   - Store consumer group offsets in MongoDB for better durability
   - Enable cross-instance offset synchronization
   - Support for exactly-once processing semantics

2. **Checkpoint Recovery**
   - Automatic recovery from the last known good state after restarts
   - Manual checkpoint management for maintenance and debugging
   - Support for rewinding to specific checkpoints for reprocessing

3. **Performance Optimizations**
   - Batch checkpoint updates to reduce database load
   - Configurable checkpoint intervals based on message volume
   - Compression of checkpoint data for storage efficiency

### 2. Advanced Monitoring and Observability with Grafana Mimir & Loki

#### Metrics Collection (Mimir)
- **Application Metrics**: Track JVM, Kafka consumer lag, and MongoDB performance
- **Business Metrics**: Monitor message processing rates and enrichment success/failure rates
- **Custom Dashboards**: Pre-built Grafana dashboards for different stakeholder views

#### Log Management (Loki)
- **Structured Logging**: Enhanced log correlation with trace IDs
- **Log Aggregation**: Centralized log storage with efficient compression
- **LogQL**: Powerful query language for log analysis and alerting

#### Distributed Tracing
- **End-to-End Tracing**: Track requests across services with OpenTelemetry
- **Performance Analysis**: Identify bottlenecks in the processing pipeline
- **Dependency Mapping**: Visualize service dependencies and call flows

### 3. Enhanced Security

#### Authentication & Secret Management
- **Kubernetes Sidecar Integration**:
  - Use Vault/Secrets Store CSI driver for secret injection
  - Automatic secret rotation without pod restarts
  - Fine-grained access control to secrets

#### Network Security
- **mTLS**: Mutual TLS for all service-to-service communication
- **Network Policies**: Fine-grained control over pod-to-pod communication
- **Egress Filtering**: Restrict outbound connections to known endpoints


### 4. Performance & Scalability
- **Horizontal Scaling**: Auto-scaling based on Kafka lag metrics
- **Resource Optimization**: Fine-tuned JVM and container resource allocation
- **Caching Layer**: Redis integration for frequently accessed data

### 5. Developer Experience
- **Local Development**: Improved Docker Compose setup with all dependencies
- **Testing**: Integration test suite with Testcontainers
- **Documentation**: Interactive API documentation and examples

## Contributing

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a new Pull Request

## License

Apache License 2.0

## Support

For support, please open an issue in the repository.
