package com.tharushika.qa.amazon_ui_automation.dashboard;

import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Service
public class TestRunnerService {

    private static final Map<String, SuiteOption> SUITES = Map.of(
            "all", new SuiteOption("all", "Run All Tests", "Executes the full TestNG suite."),
            "amazon", new SuiteOption("amazon", "Run AmazonTests", "Runs the product search flow test only."),
            "search", new SuiteOption("search", "Run SearchTests", "Runs the search coverage tests only.")
    );

    public List<SuiteOption> getSuites() {
        return List.of(SUITES.get("all"), SUITES.get("amazon"), SUITES.get("search"));
    }

    public void runSuiteWithStreaming(String suiteId, Consumer<String> logCallback) {
        SuiteOption suite = SUITES.getOrDefault(suiteId, SUITES.get("all"));
        String suiteFile = switch (suite.id()) {
            case "amazon" -> "testng-amazon.xml";
            case "search" -> "testng-search.xml";
            default -> "testng.xml";
        };

        String mvnCommand = isWindows() ? "mvn.cmd" : "mvn";
        List<String> command = List.of(mvnCommand, "-DsuiteXmlFile=" + suiteFile, "test");

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(Path.of("").toAbsolutePath().normalize().toFile());
        processBuilder.redirectErrorStream(true);

        try {
            Process process = processBuilder.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                logCallback.accept(line + "\n");
            }
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            logCallback.accept("Error: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
    }

    public List<ReportInfo> getReports() {
        try {
            Path allureResults = Path.of("allure-results");
            if (!Files.exists(allureResults)) {
                return new ArrayList<>();
            }
            return Files.list(allureResults)
                    .filter(p -> p.toString().endsWith("-result.json"))
                    .map(p -> {
                        try {
                            String content = Files.readString(p);
                            return new ReportInfo(p.getFileName().toString(), content);
                        } catch (IOException e) {
                            return null;
                        }
                    })
                    .filter(r -> r != null)
                    .sorted((a, b) -> b.fileName().compareTo(a.fileName()))
                    .toList();
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    public TestRunResult runSuite(String suiteId) {
        SuiteOption suite = SUITES.getOrDefault(suiteId, SUITES.get("all"));
        String suiteFile = switch (suite.id()) {
            case "amazon" -> "testng-amazon.xml";
            case "search" -> "testng-search.xml";
            default -> "testng.xml";
        };

        String mvnCommand = isWindows() ? "mvn.cmd" : "mvn";
        List<String> command = List.of(mvnCommand, "-DsuiteXmlFile=" + suiteFile, "test");

        Instant start = Instant.now();
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(Path.of("").toAbsolutePath().normalize().toFile());
        processBuilder.redirectErrorStream(true);

        try {
            Process process = processBuilder.start();
            CompletableFuture<String> outputFuture = CompletableFuture.supplyAsync(() -> {
                try {
                    return readOutput(process.getInputStream());
                } catch (IOException ioException) {
                    return ioException.getMessage();
                }
            });

            int exitCode = process.waitFor();
            String output = outputFuture.join();
            long durationMs = Duration.between(start, Instant.now()).toMillis();
            return new TestRunResult(
                    suite.id(),
                    suiteFile,
                    String.join(" ", command),
                    exitCode == 0,
                    exitCode,
                    durationMs,
                    output
            );
        } catch (IOException exception) {
            long durationMs = Duration.between(start, Instant.now()).toMillis();
            return new TestRunResult(
                    suite.id(),
                    suiteFile,
                    String.join(" ", command),
                    false,
                    -1,
                    durationMs,
                    exception.getMessage()
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            long durationMs = Duration.between(start, Instant.now()).toMillis();
            return new TestRunResult(
                    suite.id(),
                    suiteFile,
                    String.join(" ", command),
                    false,
                    -1,
                    durationMs,
                    exception.getMessage()
            );
        }
    }

    private String readOutput(InputStream inputStream) throws IOException {
        try (InputStream stream = inputStream; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            stream.transferTo(buffer);
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
    }
}
