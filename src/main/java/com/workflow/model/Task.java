package com.workflow.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.concurrent.Callable;

@Getter
@AllArgsConstructor
public class Task {
    private final String id;
    private final Callable<Void> executionFunction;
    private final List<String> dependencies;
    private final int maxRetries;

    public Task(String id, Callable<Void> executionFunction, List<String> dependencies) {
        this(id, executionFunction, dependencies, 0);
    }
}
