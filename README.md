# Amazon UI Automation

This project now includes a small browser-based dashboard for running the TestNG suites.

## Run the dashboard

```bash
mvn spring-boot:run
```

Open `http://localhost:8080` in your browser.

## Available suites

- `all` runs the full suite from `testng.xml`
- `amazon` runs `tests.AmazonTests`
- `search` runs `tests.SearchTests`

## Notes

- The dashboard launches `mvn test` behind the scenes and streams the console output back to the page.
- You still can run the suite directly from the terminal with `mvn test`.
