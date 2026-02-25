package com.workflow.service;

import com.workflow.model.Task;
import com.workflow.model.TaskMetadata;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

public class TaskDefinitionService {
    private final WorkflowInputHandler inputHandler;

    public TaskDefinitionService(WorkflowInputHandler inputHandler) {
        this.inputHandler = inputHandler;
    }

    public TaskDefinitionResult defineTask() {
        String taskId = inputHandler.promptForTaskId();
        long duration = inputHandler.promptForDuration();
        boolean shouldFail = inputHandler.promptForShouldFail();
        int maxRetries = inputHandler.promptForMaxRetries();
        String depsStr = inputHandler.promptForDependencies();

        List<String> dependencies = parseDependencies(depsStr);
        Callable<Void> function = createTaskFunction(taskId, duration, shouldFail);
        Task task = new Task(taskId, function, dependencies, maxRetries);
        TaskMetadata metadata = new TaskMetadata(duration, shouldFail);

        System.out.println("✓ Task '" + taskId + "' added");
        return new TaskDefinitionResult(task, metadata);
    }

    public Task recreateTask(String taskId, long duration, boolean shouldFail,
                           List<String> dependencies, int maxRetries) {
        Callable<Void> function = createTaskFunction(taskId, duration, shouldFail);
        return new Task(taskId, function, dependencies, maxRetries);
    }

    private List<String> parseDependencies(String depsStr) {
        List<String> dependencies = new ArrayList<>();
        if (!depsStr.isEmpty()) {
            String[] depsArray = depsStr.split(",");
            for (String dep : depsArray) {
                dependencies.add(dep.trim());
            }
        }
        return dependencies;
    }

    private Callable<Void> createTaskFunction(String taskId, long duration, boolean shouldFail) {
        return () -> {
            System.out.println("  [EXECUTING] " + taskId);
            Thread.sleep(duration);

            if (shouldFail) {
                throw new RuntimeException("Task " + taskId + " intentionally failed");
            }

            System.out.println("  [COMPLETED] " + taskId);
            return null;
        };
    }

    public static class TaskDefinitionResult {
        private final Task task;
        private final TaskMetadata metadata;

        public TaskDefinitionResult(Task task, TaskMetadata metadata) {
            this.task = task;
            this.metadata = metadata;
        }

        public Task getTask() {
            return task;
        }

        public TaskMetadata getMetadata() {
            return metadata;
        }
    }
}
