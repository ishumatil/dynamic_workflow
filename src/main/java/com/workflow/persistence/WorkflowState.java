package com.workflow.persistence;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class WorkflowState implements Serializable {
    private static final long serialVersionUID = 1L;

    private String workflowId;
    private Map<String, TaskStateInfo> taskStates;
    private LocalDateTime savedAt;
    private long elapsedTimeMs;
    private List<SerializableTask> tasks;

    public WorkflowState(String workflowId) {
        this.workflowId = workflowId;
        this.taskStates = new HashMap<>();
        this.savedAt = LocalDateTime.now();
    }
}
