package com.workflow.service;

import com.workflow.model.TaskStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
class TaskLogBuilder {
    private String taskId;
    private TaskStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int attempts;
    private String error;

    TaskLogBuilder(String taskId) {
        this.taskId = taskId;
    }
}
