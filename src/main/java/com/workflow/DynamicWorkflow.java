package com.workflow;

import com.workflow.controller.WorkflowController;
import com.workflow.model.Task;
import com.workflow.model.TaskMetadata;
import com.workflow.model.Workflow;
import com.workflow.model.WorkflowExecutionResult;
import com.workflow.service.TaskDefinitionService;
import com.workflow.service.WorkflowInputHandler;
import com.workflow.service.WorkflowStateService;

import java.util.*;

public class DynamicWorkflow {

    private final WorkflowInputHandler inputHandler;
    private final TaskDefinitionService taskDefinitionService;
    private final WorkflowStateService stateService;
    private final Map<String, TaskMetadata> taskMetadataMap;

    public DynamicWorkflow(Scanner scanner) {
        this.inputHandler = new WorkflowInputHandler(scanner);
        this.taskDefinitionService = new TaskDefinitionService(inputHandler);
        this.stateService = new WorkflowStateService(taskDefinitionService);
        this.taskMetadataMap = new HashMap<>();
    }

    public static void main(String[] args) {
        System.out.println("=== Workflow Execution Engine ===");
        System.out.println("Interactive Mode\n");

        Scanner scanner = new Scanner(System.in);
        DynamicWorkflow app = new DynamicWorkflow(scanner);

        try {
            app.run();
        } catch (Exception e) {
            System.err.println("\nError: " + e.getMessage());
            e.printStackTrace();
        } finally {
            scanner.close();
        }
    }

    public void run() throws Exception {
        int option = inputHandler.promptForOption();

        String workflowId;
        List<Task> tasks;
        Map<String, TaskMetadata> metadataMap;

        if (option == 2) {
            WorkflowStateService.WorkflowResumeResult resumeResult =
                stateService.resumeFromSavedState(inputHandler);

            if (resumeResult == null || resumeResult.getTasks().isEmpty()) {
                System.out.println("No workflow to execute. Exiting.");
                return;
            }

            workflowId = resumeResult.getWorkflowId();
            tasks = resumeResult.getTasks();
            metadataMap = resumeResult.getMetadataMap();
        } else {
            workflowId = inputHandler.promptForWorkflowId();
            int numTasks = inputHandler.promptForNumberOfTasks();

            tasks = new ArrayList<>();
            metadataMap = new HashMap<>();

            System.out.println("\nDefine tasks:");
            for (int i = 0; i < numTasks; i++) {
                System.out.println("\n--- Task " + (i + 1) + " ---");
                TaskDefinitionService.TaskDefinitionResult result = taskDefinitionService.defineTask();
                tasks.add(result.getTask());
                metadataMap.put(result.getTask().getId(), result.getMetadata());
            }
        }

        Workflow workflow = new Workflow(workflowId, tasks);
        displayWorkflowSummary(workflowId, tasks);
        WorkflowExecutionResult result = executeWorkflow(workflow);
        displayExecutionResults(result);
        stateService.saveWorkflowState(workflowId, tasks, metadataMap, result);
    }

    private void displayWorkflowSummary(String workflowId, List<Task> tasks) {
        System.out.println("\n=== Workflow Summary ===");
        System.out.println("Workflow ID: " + workflowId);
        System.out.println("Total tasks: " + tasks.size());
        System.out.println("\nTask Dependencies:");
        for (Task task : tasks) {
            System.out.println("  " + task.getId() + " -> " + task.getDependencies());
        }
    }

    private WorkflowExecutionResult executeWorkflow(Workflow workflow) {
        System.out.println("\n=== Executing Workflow ===");
        try (WorkflowController controller = new WorkflowController()) {
            return controller.submitWorkflow(workflow);
        }
    }

    private void displayExecutionResults(WorkflowExecutionResult result) {
        System.out.println("\n=== Execution Complete ===");
        System.out.println("Status: " + result.getStatus());
        System.out.println("Total execution time: " + result.getTotalExecutionTimeMs() + "ms");
        System.out.println("\nTask Results:");
        result.getTaskResults().forEach((taskId, taskResult) -> {
            System.out.println("  " + taskId + ": " + taskResult.getStatus() +
                             " (attempts: " + taskResult.getAttempts() + ")");
        });

        System.out.println("\nExecution Logs:");
        result.getLogs().forEach(log -> {
            System.out.println("  [" + log.getStatus() + "] " + log.getTaskId() +
                             " - Start: " + log.getStartTime() +
                             ", End: " + log.getEndTime());
        });
    }
}
