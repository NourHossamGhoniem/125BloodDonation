package bloodbank.model;

import java.time.LocalDate;

/** UC-22. Lab results of one donation; decides whether its units are safe. */
public class TestResult {
    private final LocalDate testDate;
    private final String result;
    private final boolean isSafe;

    public TestResult(LocalDate testDate, String result, boolean isSafe) {
        this.testDate = testDate;
        this.result = result == null ? "" : result;
        this.isSafe = isSafe;
    }

    public LocalDate getTestDate() { return testDate; }
    public String getResult() { return result; }
    public boolean isSafe() { return isSafe; }
}
