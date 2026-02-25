package com.workflow.persistence;

import com.workflow.model.Task;
import com.workflow.model.TaskStatus;
import com.workflow.model.Workflow;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class WorkflowPersistence {

    public static void saveWorkflowState(String workflowId,
                                        Map<String, TaskStatus> taskStatuses,
                                        List<SerializableTask> tasks,
                                        long elapsedTimeMs,
                                        String filePath) throws IOException {
        WorkflowState state = new WorkflowState(workflowId);
        state.setElapsedTimeMs(elapsedTimeMs);
        state.setTasks(tasks);

        for (Map.Entry<String, TaskStatus> entry : taskStatuses.entrySet()) {
            TaskStateInfo info = new TaskStateInfo(
                entry.getKey(),
                entry.getValue(),
                0  // Attempts not tracked in this simple version
            );
            state.getTaskStates().put(entry.getKey(), info);
        }

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filePath))) {
            oos.writeObject(state);
        }
    }

    public static WorkflowState loadWorkflowState(String filePath) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filePath))) {
            return (WorkflowState) ois.readObject();
        }
    }

    public static void saveWorkflowStateAsJson(String workflowId,
                                              Map<String, TaskStatus> taskStatuses,
                                              List<SerializableTask> tasks,
                                              long elapsedTimeMs,
                                              String filePath) throws IOException {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"workflowId\": \"").append(escapeJson(workflowId)).append("\",\n");
        json.append("  \"savedAt\": \"").append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append("\",\n");
        json.append("  \"elapsedTimeMs\": ").append(elapsedTimeMs).append(",\n");

        json.append("  \"taskStates\": {\n");
        int count = 0;
        for (Map.Entry<String, TaskStatus> entry : taskStatuses.entrySet()) {
            if (count > 0) json.append(",\n");
            json.append("    \"").append(escapeJson(entry.getKey())).append("\": {\n");
            json.append("      \"status\": \"").append(entry.getValue()).append("\"\n");
            json.append("    }");
            count++;
        }
        json.append("\n  },\n");

        json.append("  \"tasks\": [\n");
        for (int i = 0; i < tasks.size(); i++) {
            SerializableTask task = tasks.get(i);
            if (i > 0) json.append(",\n");
            json.append("    {\n");
            json.append("      \"id\": \"").append(escapeJson(task.getId())).append("\",\n");
            json.append("      \"taskType\": \"").append(escapeJson(task.getTaskType())).append("\",\n");
            json.append("      \"maxRetries\": ").append(task.getMaxRetries()).append(",\n");

            json.append("      \"dependencies\": [");
            for (int j = 0; j < task.getDependencies().size(); j++) {
                if (j > 0) json.append(", ");
                json.append("\"").append(escapeJson(task.getDependencies().get(j))).append("\"");
            }
            json.append("],\n");

            json.append("      \"parameters\": {");
            int paramCount = 0;
            for (Map.Entry<String, Object> param : task.getParameters().entrySet()) {
                if (paramCount > 0) json.append(", ");
                json.append("\"").append(escapeJson(param.getKey())).append("\": ");
                json.append(serializeJsonValue(param.getValue()));
                paramCount++;
            }
            json.append("}\n");

            json.append("    }");
        }
        json.append("\n  ]\n");

        json.append("}\n");

        Files.write(Paths.get(filePath), json.toString().getBytes());
    }

    public static SerializableTask toSerializableTask(Task task, String taskType,
                                                      Map<String, Object> parameters) {
        SerializableTask serTask = new SerializableTask(
            task.getId(),
            taskType,
            task.getDependencies(),
            task.getMaxRetries()
        );
        if (parameters != null) {
            serTask.setParameters(parameters);
        }
        return serTask;
    }

    public static String getDefaultStatePath(String workflowId) {
        return "workflow-states/" + workflowId + "-" +
               LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) +
               ".state";
    }

    public static void ensureStateDirectory() throws IOException {
        Files.createDirectories(Paths.get("workflow-states"));
    }

    private static String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }

    private static String serializeJsonValue(Object value) {
        if (value == null) {
            return "null";
        } else if (value instanceof String) {
            return "\"" + escapeJson((String) value) + "\"";
        } else if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        } else {
            return "\"" + escapeJson(value.toString()) + "\"";
        }
    }
}
