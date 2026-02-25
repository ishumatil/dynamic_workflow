package com.workflow.persistence;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class SerializableTask implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String taskType;
    private Map<String, Object> parameters;
    private List<String> dependencies;
    private int maxRetries;

    public SerializableTask(String id, String taskType, List<String> dependencies, int maxRetries) {
        this.id = id;
        this.taskType = taskType;
        this.dependencies = dependencies;
        this.maxRetries = maxRetries;
        this.parameters = new HashMap<>();
    }
}
