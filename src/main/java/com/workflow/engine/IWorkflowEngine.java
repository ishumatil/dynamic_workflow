package com.workflow.engine;

import com.workflow.model.TaskStatus;
import com.workflow.model.Workflow;
import com.workflow.model.WorkflowExecutionResult;

import java.util.concurrent.CompletableFuture;

public interface IWorkflowEngine {
    WorkflowExecutionResult submitWorkflow(Workflow workflow);
    CompletableFuture<WorkflowExecutionResult> submitWorkflowAsync(Workflow workflow);
    TaskStatus getTaskStatus(String workflowId, String taskId);
    WorkflowExecutionResult getWorkflowResult(String workflowId);
    boolean isWorkflowRunning(String workflowId);
    void cancelWorkflow(String workflowId);
    void shutdown();
}
