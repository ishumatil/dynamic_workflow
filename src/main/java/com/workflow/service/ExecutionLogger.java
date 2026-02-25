package com.workflow.service;

import com.workflow.model.TaskExecutionLog;
import com.workflow.model.TaskStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ExecutionLogger {
    private final List<TaskExecutionLog> logs;
    private final ConcurrentMap<String, TaskLogBuilder> activeBuilders;

    public ExecutionLogger() {
        this.logs = new ArrayList<>();
        this.activeBuilders = new ConcurrentHashMap<>();
    }

    public void logTaskStart(String taskId) {
        TaskLogBuilder builder = new TaskLogBuilder(taskId);
        builder.setStartTime(LocalDateTime.now());
        builder.setAttempts(1);
        activeBuilders.put(taskId, builder);
    }

    public void logTaskRetry(String taskId) {
        TaskLogBuilder builder = activeBuilders.get(taskId);
        if (builder != null) {
            builder.setAttempts(builder.getAttempts() + 1);
        }
    }

    public void logTaskSuccess(String taskId) {
        TaskLogBuilder builder = activeBuilders.get(taskId);
        if (builder != null) {
            builder.setEndTime(LocalDateTime.now());
            builder.setStatus(TaskStatus.SUCCESS);
            finishLog(taskId, builder);
        }
    }

    public void logTaskFailure(String taskId, String error) {
        TaskLogBuilder builder = activeBuilders.get(taskId);
        if (builder != null) {
            builder.setEndTime(LocalDateTime.now());
            builder.setStatus(TaskStatus.FAILED);
            builder.setError(error);
            finishLog(taskId, builder);
        }
    }

    public void logTaskSkipped(String taskId, String reason) {
        TaskLogBuilder builder = activeBuilders.computeIfAbsent(taskId, TaskLogBuilder::new);
        builder.setStartTime(LocalDateTime.now());
        builder.setEndTime(LocalDateTime.now());
        builder.setStatus(TaskStatus.SKIPPED);
        builder.setError(reason);
        builder.setAttempts(0);
        finishLog(taskId, builder);
    }

    private void finishLog(String taskId, TaskLogBuilder builder) {
        TaskExecutionLog log = new TaskExecutionLog(
                builder.getTaskId(),
                builder.getStatus(),
                builder.getStartTime(),
                builder.getEndTime(),
                builder.getAttempts(),
                Math.max(0, builder.getAttempts() - 1),
                builder.getError()
        );
        synchronized (logs) {
            logs.add(log);
        }
        activeBuilders.remove(taskId);
    }

    public List<TaskExecutionLog> getLogs() {
        synchronized (logs) {
            return new ArrayList<>(logs);
        }
    }
}
