package com.tharushika.qa.amazon_ui_automation.dashboard;

public record TestRunResult(
        String suiteId,
        String suiteFile,
        String command,
        boolean success,
        int exitCode,
        long durationMs,
        String output
) {
}
