package com.tharushika.qa.amazon_ui_automation.dashboard;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/tests")
public class TestRunnerController {

    private final TestRunnerService testRunnerService;

    public TestRunnerController(TestRunnerService testRunnerService) {
        this.testRunnerService = testRunnerService;
    }

    @GetMapping("/suites")
    public List<SuiteOption> suites() {
        return testRunnerService.getSuites();
    }

    @PostMapping("/run")
    public ResponseEntity<TestRunResult> run(@RequestBody TestRunRequest request) {
        return ResponseEntity.ok(testRunnerService.runSuite(request.suiteId()));
    }

    @GetMapping("/run-stream")
    public SseEmitter runStream(@RequestParam String suiteId) {
        SseEmitter emitter = new SseEmitter(300000L);
        new Thread(() -> {
            try {
                testRunnerService.runSuiteWithStreaming(suiteId, line -> {
                    try {
                        emitter.send(SseEmitter.event().data(line));
                    } catch (Exception exception) {
                        emitter.completeWithError(exception);
                    }
                });
                emitter.complete();
            } catch (Exception exception) {
                emitter.completeWithError(exception);
            }
        }).start();
        return emitter;
    }

    @GetMapping("/reports")
    public List<ReportInfo> reports() {
        return testRunnerService.getReports();
    }
}
