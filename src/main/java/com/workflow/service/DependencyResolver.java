package com.workflow.service;

import com.workflow.model.Task;
import com.workflow.model.TaskStatus;
import com.workflow.model.Workflow;
import java.util.*;

public class DependencyResolver {

    public void validateDAG(Workflow workflow) {
        Set<String> visiting = new HashSet<>();
        Set<String> visited = new HashSet<>();

        for (Task task : workflow.getTasks()) {
            if (!visited.contains(task.getId())) {
                if (hasCycle(task, workflow, visiting, visited)) {
                    throw new IllegalArgumentException(
                            "Workflow contains a cycle involving task: " + task.getId());
                }
            }
        }

        for (Task task : workflow.getTasks()) {
            for (String dependency : task.getDependencies()) {
                if (!workflow.hasTask(dependency)) {
                    throw new IllegalArgumentException(
                            "Task " + task.getId() + " depends on non-existent task: " + dependency);
                }
            }
        }
    }

    private boolean hasCycle(Task task, Workflow workflow, Set<String> visiting, Set<String> visited) {
        visiting.add(task.getId());

        for (String dependencyId : task.getDependencies()) {
            if (visiting.contains(dependencyId)) {
                return true;
            }
            if (!visited.contains(dependencyId)) {
                Task dependency = workflow.getTask(dependencyId);
                if (dependency != null && hasCycle(dependency, workflow, visiting, visited)) {
                    return true;
                }
            }
        }

        visiting.remove(task.getId());
        visited.add(task.getId());
        return false;
    }

    public List<Task> getRootTasks(Workflow workflow) {
        List<Task> rootTasks = new ArrayList<>();
        for (Task task : workflow.getTasks()) {
            if (task.getDependencies().isEmpty()) {
                rootTasks.add(task);
            }
        }
        return rootTasks;
    }

    public List<Task> getDependentTasks(String taskId, Workflow workflow) {
        List<Task> dependents = new ArrayList<>();
        for (Task task : workflow.getTasks()) {
            if (task.getDependencies().contains(taskId)) {
                dependents.add(task);
            }
        }
        return dependents;
    }

    public boolean areDependenciesSatisfied(Task task, Map<String, TaskStatus> statusMap) {
        for (String dependencyId : task.getDependencies()) {
            TaskStatus status = statusMap.get(dependencyId);
            if (status != TaskStatus.SUCCESS) {
                return false;
            }
        }
        return true;
    }
}
