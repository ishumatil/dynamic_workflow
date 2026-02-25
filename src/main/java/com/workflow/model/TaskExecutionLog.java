package com.workflow.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class TaskExecutionLog {
    private final String taskId;
    private final TaskStatus status;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final int attempts;
    private final int retriesUsed;
    private final String error;
}
