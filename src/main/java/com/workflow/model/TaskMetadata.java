package com.workflow.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TaskMetadata {
    private final long duration;
    private final boolean shouldFail;
}
