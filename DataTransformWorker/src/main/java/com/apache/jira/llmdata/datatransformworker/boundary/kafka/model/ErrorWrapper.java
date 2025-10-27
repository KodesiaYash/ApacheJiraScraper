package com.apache.jira.llmdata.datatransformworker.boundary.kafka.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.kafka.clients.consumer.ConsumerRecord;

import java.io.Serializable;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorWrapper implements Serializable {
    private Object originalMessage;
    private String errorMessage;
    private String stackTrace;
    private String topic;
    private Integer partition;
    private Long offset;
    private Map<String, String> headers;
    private Instant timestamp;

    public static ErrorWrapper from(ConsumerRecord<?, ?> record, Throwable error) {
        Map<String, String> headers = new HashMap<>();
        if (record.headers() != null) {
            record.headers().forEach(header -> 
                headers.put(header.key(), new String(header.value())));
        }
        
        return new ErrorWrapper(
            record.value(),
            error.getMessage(),
            ExceptionUtils.getStackTrace(error),
            record.topic(),
            record.partition(),
            record.offset(),
            headers,
            Instant.now()
        );
    }
}
