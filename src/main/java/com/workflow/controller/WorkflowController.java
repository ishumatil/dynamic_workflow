package com.workflow.controller;

import com.workflow.engine.IWorkflowEngine;
import com.workflow.engine.WorkflowEngine;
import com.workflow.model.TaskStatus;
import com.workflow.model.Workflow;
import com.workflow.model.WorkflowExecutionResult;

import java.util.concurrent.CompletableFuture;

public class WorkflowController implements AutoCloseable {
    private final IWorkflowEngine engine;
    private volatile boolean closed = false;

    public WorkflowController(IWorkflowEngine engine) {
        this.engine = engine;
    }

    public WorkflowController() {
        this(new WorkflowEngine());
    }

    public WorkflowExecutionResult submitWorkflow(Workflow workflow) {
        checkNotClosed();
        return engine.submitWorkflow(workflow);
    }

    public CompletableFuture<WorkflowExecutionResult> submitWorkflowAsync(Workflow workflow) {
        checkNotClosed();
        return engine.submitWorkflowAsync(workflow);
    }

    public TaskStatus getTaskStatus(String workflowId, String taskId) {
        checkNotClosed();
        return engine.getTaskStatus(workflowId, taskId);
    }

    public WorkflowExecutionResult getWorkflowResult(String workflowId) {
        checkNotClosed();
        return engine.getWorkflowResult(workflowId);
    }

    public boolean isWorkflowRunning(String workflowId) {
        checkNotClosed();
        return engine.isWorkflowRunning(workflowId);
    }

    public void cancelWorkflow(String workflowId) {
        checkNotClosed();
        engine.cancelWorkflow(workflowId);
    }

    public void shutdown() {
        if (!closed) {
            closed = true;
            engine.shutdown();
        }
    }

    @Override
    public void close() {
        shutdown();
    }

    private void checkNotClosed() {
        if (closed) {
            throw new IllegalStateException("WorkflowController is closed");
        }
    }

    public boolean isClosed() {
        return closed;
    }
}
