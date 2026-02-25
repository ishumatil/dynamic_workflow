package com.workflow.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskExecutionResult {
    private final String taskId;
    private final TaskStatus status;
    private final int attempts;
    private final String error;

    public TaskExecutionResult(String taskId, TaskStatus status, int attempts) {
        this(taskId, status, attempts, null);
    }
}
