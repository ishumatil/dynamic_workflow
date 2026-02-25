package com.workflow.persistence;

import com.workflow.model.TaskStatus;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class TaskStateInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String taskId;
    private TaskStatus status;
    private int attempts;
    private String error;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public TaskStateInfo(String taskId, TaskStatus status, int attempts) {
        this.taskId = taskId;
        this.status = status;
        this.attempts = attempts;
    }
}
