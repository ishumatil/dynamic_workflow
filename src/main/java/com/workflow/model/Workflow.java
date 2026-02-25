package com.workflow.model;

import lombok.Getter;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Getter
public class Workflow {
    private final String id;
    private final List<Task> tasks;
    private final Map<String, Task> taskMap;

    public Workflow(String id, List<Task> tasks) {
        this.id = id;
        this.tasks = tasks;
        this.taskMap = tasks.stream()
                .collect(Collectors.toMap(Task::getId, task -> task));
    }

    public Task getTask(String taskId) {
        return taskMap.get(taskId);
    }

    public boolean hasTask(String taskId) {
        return taskMap.containsKey(taskId);
    }
}
