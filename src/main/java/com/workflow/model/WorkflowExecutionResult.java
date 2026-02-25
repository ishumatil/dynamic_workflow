package com.workflow.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.Map;

@Getter
@AllArgsConstructor
public class WorkflowExecutionResult {
    private final String workflowId;
    private final WorkflowStatus status;
    private final Map<String, TaskExecutionResult> taskResults;
    private final List<TaskExecutionLog> logs;
    private final long totalExecutionTimeMs;
}
