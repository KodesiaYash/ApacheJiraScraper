package com.apache.jira.llmdata.datatransformworker.exception;

/**
 * Exception thrown when there is an error processing a Kafka message.
 */
public class MessageProcessingException extends RuntimeException {
    public MessageProcessingException(String message) {
        super(message);
    }

    public MessageProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
