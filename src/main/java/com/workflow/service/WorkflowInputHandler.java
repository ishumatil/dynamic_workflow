package com.workflow.service;

import java.util.Scanner;

public class WorkflowInputHandler {
    private final Scanner scanner;

    public WorkflowInputHandler(Scanner scanner) {
        this.scanner = scanner;
    }

    public int promptForOption() {
        System.out.println("Options:");
        System.out.println("1. Create new workflow");
        System.out.println("2. Resume from saved state");
        System.out.print("Choose option (1 or 2): ");
        return Integer.parseInt(scanner.nextLine().trim());
    }

    public String promptForWorkflowId() {
        System.out.print("\nEnter workflow ID: ");
        return scanner.nextLine().trim();
    }

    public int promptForNumberOfTasks() {
        System.out.print("Enter number of tasks: ");
        return Integer.parseInt(scanner.nextLine().trim());
    }

    public String promptForTaskId() {
        System.out.print("Task ID: ");
        return scanner.nextLine().trim();
    }

    public long promptForDuration() {
        System.out.print("Task duration (ms): ");
        return Long.parseLong(scanner.nextLine().trim());
    }

    public boolean promptForShouldFail() {
        System.out.print("Should task fail? (yes/no): ");
        return scanner.nextLine().trim().equalsIgnoreCase("yes");
    }

    public int promptForMaxRetries() {
        System.out.print("Max retries (default 3): ");
        String retriesStr = scanner.nextLine().trim();
        return retriesStr.isEmpty() ? 3 : Integer.parseInt(retriesStr);
    }

    public String promptForDependencies() {
        System.out.print("Dependencies (comma-separated, or press Enter for none): ");
        return scanner.nextLine().trim();
    }

    public int promptForWorkflowSelection(int maxOptions) {
        System.out.print("\nSelect workflow to resume (enter number): ");
        return Integer.parseInt(scanner.nextLine().trim());
    }
}
