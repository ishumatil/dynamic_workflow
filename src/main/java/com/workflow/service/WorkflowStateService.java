package com.workflow.service;

import com.workflow.model.Task;
import com.workflow.model.TaskMetadata;
import com.workflow.model.TaskStatus;
import com.workflow.model.WorkflowExecutionResult;
import com.workflow.persistence.SerializableTask;
import com.workflow.persistence.WorkflowPersistence;
import com.workflow.persistence.WorkflowState;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorkflowStateService {
    private final TaskDefinitionService taskDefinitionService;

    public WorkflowStateService(TaskDefinitionService taskDefinitionService) {
        this.taskDefinitionService = taskDefinitionService;
    }

    public WorkflowResumeResult resumeFromSavedState(WorkflowInputHandler inputHandler) {
        try {
            System.out.println("\n=== Resume from Saved State ===");

            File statesDir = new File("workflow-states");
            if (!statesDir.exists() || !statesDir.isDirectory()) {
                System.out.println("No saved workflows found (workflow-states directory does not exist).");
                return null;
            }

            File[] stateFiles = statesDir.listFiles((dir, name) -> name.endsWith(".state"));
            if (stateFiles == null || stateFiles.length == 0) {
                System.out.println("No saved workflows found.");
                return null;
            }

            System.out.println("\nAvailable saved workflows:");
            for (int i = 0; i < stateFiles.length; i++) {
                String fileName = stateFiles[i].getName().replace(".state", "");
                System.out.println((i + 1) + ". " + fileName);
            }

            int selection = inputHandler.promptForWorkflowSelection(stateFiles.length);

            if (selection < 1 || selection > stateFiles.length) {
                System.out.println("Invalid selection.");
                return null;
            }

            String selectedFile = stateFiles[selection - 1].getPath();
            System.out.println("Loading workflow from: " + selectedFile);

            WorkflowState state = WorkflowPersistence.loadWorkflowState(selectedFile);
            System.out.println("✓ Workflow loaded: " + state.getWorkflowId());
            System.out.println("  Saved at: " + state.getSavedAt());
            System.out.println("  Previous execution time: " + state.getElapsedTimeMs() + "ms");

            List<Task> tasks = new ArrayList<>();
            Map<String, TaskMetadata> metadataMap = new HashMap<>();
            System.out.println("\n=== Recreating Tasks ===");

            for (SerializableTask serTask : state.getTasks()) {
                Map<String, Object> params = serTask.getParameters();
                long duration = params.containsKey("duration") ?
                    ((Number) params.get("duration")).longValue() : 1000L;
                boolean shouldFail = params.containsKey("shouldFail") ?
                    (Boolean) params.get("shouldFail") : false;

                Task task = taskDefinitionService.recreateTask(
                    serTask.getId(),
                    duration,
                    shouldFail,
                    serTask.getDependencies(),
                    serTask.getMaxRetries()
                );

                tasks.add(task);
                metadataMap.put(serTask.getId(), new TaskMetadata(duration, shouldFail));

                System.out.println("✓ Task '" + serTask.getId() + "' recreated");
            }

            return new WorkflowResumeResult(state.getWorkflowId(), tasks, metadataMap);

        } catch (Exception e) {
            System.err.println("Failed to resume workflow: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    public void saveWorkflowState(String workflowId, List<Task> tasks,
                                 Map<String, TaskMetadata> metadataMap,
                                 WorkflowExecutionResult result) {
        try {
            System.out.println("\n=== Saving Workflow State ===");

            WorkflowPersistence.ensureStateDirectory();

            List<SerializableTask> serializableTasks = new ArrayList<>();
            for (Task task : tasks) {
                TaskMetadata metadata = metadataMap.get(task.getId());
                Map<String, Object> parameters = new HashMap<>();
                parameters.put("duration", metadata.getDuration());
                parameters.put("shouldFail", metadata.isShouldFail());

                SerializableTask serTask = new SerializableTask(
                    task.getId(),
                    "SIMULATE_WORK",
                    task.getDependencies(),
                    task.getMaxRetries()
                );
                serTask.setParameters(parameters);
                serializableTasks.add(serTask);
            }

            Map<String, TaskStatus> taskStatuses = new HashMap<>();
            result.getTaskResults().forEach((taskId, taskResult) -> {
                taskStatuses.put(taskId, taskResult.getStatus());
            });

            String binaryPath = "workflow-states/" + workflowId + ".state";
            WorkflowPersistence.saveWorkflowState(
                workflowId,
                taskStatuses,
                serializableTasks,
                result.getTotalExecutionTimeMs(),
                binaryPath
            );
            System.out.println("✓ Workflow state saved to: " + binaryPath);

            String jsonPath = "workflow-states/" + workflowId + ".json";
            WorkflowPersistence.saveWorkflowStateAsJson(
                workflowId,
                taskStatuses,
                serializableTasks,
                result.getTotalExecutionTimeMs(),
                jsonPath
            );
            System.out.println("✓ Workflow state saved to: " + jsonPath);

        } catch (Exception e) {
            System.err.println("Failed to save workflow state: " + e.getMessage());
        }
    }

    public static class WorkflowResumeResult {
        private final String workflowId;
        private final List<Task> tasks;
        private final Map<String, TaskMetadata> metadataMap;

        public WorkflowResumeResult(String workflowId, List<Task> tasks,
                                   Map<String, TaskMetadata> metadataMap) {
            this.workflowId = workflowId;
            this.tasks = tasks;
            this.metadataMap = metadataMap;
        }

        public String getWorkflowId() {
            return workflowId;
        }

        public List<Task> getTasks() {
            return tasks;
        }

        public Map<String, TaskMetadata> getMetadataMap() {
            return metadataMap;
        }
    }
}
