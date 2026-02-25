package com.workflow.engine;

import com.workflow.model.*;
import com.workflow.service.DependencyResolver;
import com.workflow.service.ExecutionLogger;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class WorkflowEngine implements IWorkflowEngine {
    private final ExecutorService executorService;
    private final DependencyResolver dependencyResolver;
    private final Map<String, Workflow> workflows;
    private final Map<String, CompletableFuture<WorkflowExecutionResult>> runningWorkflows;
    private final Map<String, Map<String, TaskStatus>> workflowStates;
    private final Map<String, WorkflowExecutionResult> completedWorkflows;

    public WorkflowEngine(int threadPoolSize) {
        this.executorService = Executors.newFixedThreadPool(threadPoolSize);
        this.dependencyResolver = new DependencyResolver();
        this.workflows = new ConcurrentHashMap<>();
        this.runningWorkflows = new ConcurrentHashMap<>();
        this.workflowStates = new ConcurrentHashMap<>();
        this.completedWorkflows = new ConcurrentHashMap<>();
    }

    public WorkflowEngine() {
        this(Runtime.getRuntime().availableProcessors());
    }

    public WorkflowExecutionResult submitWorkflow(Workflow workflow) {
        dependencyResolver.validateDAG(workflow);
        workflows.put(workflow.getId(), workflow);

        try {
            WorkflowExecutionResult result = executeWorkflow(workflow).get();
            completedWorkflows.put(workflow.getId(), result);
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Workflow execution interrupted: " + workflow.getId());
            throw new RuntimeException("Workflow execution interrupted: " + workflow.getId(), e);
        } catch (ExecutionException e) {
            System.err.println("Workflow execution failed: " + workflow.getId() + " - " + e.getCause().getMessage());
            throw new RuntimeException("Workflow execution failed: " + workflow.getId(), e.getCause());
        }
    }

    public CompletableFuture<WorkflowExecutionResult> submitWorkflowAsync(Workflow workflow) {
        dependencyResolver.validateDAG(workflow);
        workflows.put(workflow.getId(), workflow);
        CompletableFuture<WorkflowExecutionResult> future = executeWorkflow(workflow);
        runningWorkflows.put(workflow.getId(), future);
        return future;
    }

    private CompletableFuture<WorkflowExecutionResult> executeWorkflow(Workflow workflow) {
        return CompletableFuture.supplyAsync(() -> {
            long startTime = System.currentTimeMillis();
            ExecutionLogger logger = new ExecutionLogger();
            Map<String, TaskStatus> taskStatuses = new ConcurrentHashMap<>();
            Map<String, TaskExecutionResult> taskResults = new ConcurrentHashMap<>();
            Map<String, CompletableFuture<Void>> taskFutures = new ConcurrentHashMap<>();

            for (Task task : workflow.getTasks()) {
                taskStatuses.put(task.getId(), TaskStatus.PENDING);
                taskFutures.put(task.getId(), new CompletableFuture<>());
            }

            workflowStates.put(workflow.getId(), taskStatuses);

            for (Task task : workflow.getTasks()) {
                scheduleTask(task, workflow, taskStatuses, taskResults, taskFutures, logger);
            }


            CompletableFuture<Void> allTasks = CompletableFuture.allOf(
                    taskFutures.values().toArray(new CompletableFuture[0])
            );

            try {
                allTasks.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("Workflow execution interrupted: " + workflow.getId());
            } catch (ExecutionException e) {
                System.err.println("One or more tasks failed in workflow: " + workflow.getId());
                if (e.getCause() != null) {
                    System.err.println("Cause: " + e.getCause().getMessage());
                }
            }

            long endTime = System.currentTimeMillis();
            WorkflowStatus workflowStatus = determineWorkflowStatus(taskResults);

            WorkflowExecutionResult result = new WorkflowExecutionResult(
                    workflow.getId(),
                    workflowStatus,
                    taskResults,
                    logger.getLogs(),
                    endTime - startTime
            );

            completedWorkflows.put(workflow.getId(), result);
            return result;
        }, executorService);
    }

    private void scheduleTask(Task task, Workflow workflow,
                             Map<String, TaskStatus> taskStatuses,
                             Map<String, TaskExecutionResult> taskResults,
                             Map<String, CompletableFuture<Void>> taskFutures,
                             ExecutionLogger logger) {

        CompletableFuture<Void> existingFuture = taskFutures.get(task.getId());
        CompletableFuture<Void> executionFuture;

        if (task.getDependencies().isEmpty()) {
            executionFuture = CompletableFuture.runAsync(() -> {
                executeTaskWithRetries(task, logger, taskStatuses, taskResults);
            }, executorService);
        } else {
            CompletableFuture<?>[] dependencyFutures = task.getDependencies().stream()
                    .map(taskFutures::get)
                    .toArray(CompletableFuture[]::new);

            executionFuture = CompletableFuture.allOf(dependencyFutures)
                    .thenRunAsync(() -> {
                        if (!areDependenciesSatisfied(task, taskStatuses)) {
                            logger.logTaskSkipped(task.getId(), "Dependencies not satisfied");
                            taskStatuses.put(task.getId(), TaskStatus.SKIPPED);
                            taskResults.put(task.getId(), new TaskExecutionResult(
                                    task.getId(), TaskStatus.SKIPPED, 0, "Dependencies not satisfied"
                            ));
                            return;
                        }

                        executeTaskWithRetries(task, logger, taskStatuses, taskResults);
                    }, executorService);
        }

        executionFuture.whenComplete((result, ex) -> {
            if (ex != null) {
                existingFuture.completeExceptionally(ex);
            } else {
                existingFuture.complete(null);
            }
        });
    }

    private void executeTaskWithRetries(Task task, ExecutionLogger logger,
                                       Map<String, TaskStatus> taskStatuses,
                                       Map<String, TaskExecutionResult> taskResults) {
        taskStatuses.put(task.getId(), TaskStatus.RUNNING);
        logger.logTaskStart(task.getId());

        int maxAttempts = task.getMaxRetries() + 1;
        int attempt = 0;
        Exception lastException = null;

        while (attempt < maxAttempts) {
            try {
                if (attempt > 0) {
                    logger.logTaskRetry(task.getId());
                }

                task.getExecutionFunction().call();

                logger.logTaskSuccess(task.getId());
                taskStatuses.put(task.getId(), TaskStatus.SUCCESS);
                taskResults.put(task.getId(), new TaskExecutionResult(
                        task.getId(), TaskStatus.SUCCESS, attempt + 1
                ));
                return;

            } catch (Exception e) {
                lastException = e;
                attempt++;

                System.err.println("Task " + task.getId() + " failed on attempt " + attempt +
                                 ": " + e.getMessage());

                if (attempt < maxAttempts) {
                    long backoffMs = 100 * (long) Math.pow(2, attempt - 1);
                    try {
                        Thread.sleep(backoffMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        System.err.println("Task " + task.getId() + " retry interrupted");
                        String interruptMsg = "Task interrupted during retry backoff";
                        logger.logTaskFailure(task.getId(), interruptMsg);
                        taskStatuses.put(task.getId(), TaskStatus.FAILED);
                        taskResults.put(task.getId(), new TaskExecutionResult(
                                task.getId(), TaskStatus.FAILED, attempt, interruptMsg
                        ));
                        return;
                    }
                }
            }
        }

        String errorMessage = lastException != null ? lastException.getMessage() : "Unknown error";
        System.err.println("Task " + task.getId() + " exhausted all " + maxAttempts +
                         " attempts. Final error: " + errorMessage);
        logger.logTaskFailure(task.getId(), errorMessage);
        taskStatuses.put(task.getId(), TaskStatus.FAILED);
        taskResults.put(task.getId(), new TaskExecutionResult(
                task.getId(), TaskStatus.FAILED, attempt, errorMessage
        ));
    }

    private boolean areDependenciesSatisfied(Task task, Map<String, TaskStatus> taskStatuses) {
        for (String dependencyId : task.getDependencies()) {
            TaskStatus status = taskStatuses.get(dependencyId);
            if (status != TaskStatus.SUCCESS) {
                return false;
            }
        }
        return true;
    }

    private WorkflowStatus determineWorkflowStatus(Map<String, TaskExecutionResult> taskResults) {
        boolean hasFailure = false;
        boolean hasSuccess = false;
        boolean hasSkipped = false;

        for (TaskExecutionResult result : taskResults.values()) {
            switch (result.getStatus()) {
                case SUCCESS:
                    hasSuccess = true;
                    break;
                case FAILED:
                    hasFailure = true;
                    break;
                case SKIPPED:
                    hasSkipped = true;
                    break;
            }
        }

        if (hasFailure) {
            return hasSuccess ? WorkflowStatus.PARTIAL : WorkflowStatus.FAILED;
        } else if (hasSkipped) {
            return WorkflowStatus.PARTIAL;
        } else {
            return WorkflowStatus.SUCCESS;
        }
    }

    public TaskStatus getTaskStatus(String workflowId, String taskId) {
        Map<String, TaskStatus> taskStatusMap = workflowStates.get(workflowId);
        if (taskStatusMap == null) {
            throw new IllegalArgumentException("Workflow not found: " + workflowId);
        }

        TaskStatus status = taskStatusMap.get(taskId);
        if (status == null) {
            throw new IllegalArgumentException(
                    "Task " + taskId + " not found in workflow " + workflowId);
        }

        return status;
    }

    public WorkflowExecutionResult getWorkflowResult(String workflowId) {
        return completedWorkflows.get(workflowId);
    }

    public boolean isWorkflowRunning(String workflowId) {
        CompletableFuture<WorkflowExecutionResult> future = runningWorkflows.get(workflowId);
        return future != null && !future.isDone();
    }

    public void cancelWorkflow(String workflowId) {
        CompletableFuture<WorkflowExecutionResult> future = runningWorkflows.get(workflowId);
        if (future != null) {
            future.cancel(true);
            runningWorkflows.remove(workflowId);
        }
    }

    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
