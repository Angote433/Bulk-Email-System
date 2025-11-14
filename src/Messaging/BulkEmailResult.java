package Messaging;
import java.util.HashMap;
import java.util.Map;

public class BulkEmailResult {
    private int successCount;
    private int failureCount;
    private Map<String, String> errors;
    private long startTime;
    private long endTime;

    public BulkEmailResult() {
        this.successCount = 0;
        this.failureCount = 0;
        this.errors = new HashMap<>();
        this.startTime = System.currentTimeMillis();
    }

    public synchronized void incrementSuccess() {
        successCount++;
    }

    public synchronized void incrementFailure() {
        failureCount++;
    }

    public synchronized void addError(String email, String error) {
        errors.put(email, error);
    }

    public void merge(BulkEmailResult other) {
        this.successCount += other.successCount;
        this.failureCount += other.failureCount;
        this.errors.putAll(other.errors);
    }

    public void markComplete() {
        this.endTime = System.currentTimeMillis();
    }

    public long getDurationMs() {
        return endTime - startTime;
    }

    public int getSuccessCount() { return successCount; }
    public int getFailureCount() { return failureCount; }
    public int getTotalCount() { return successCount + failureCount; }
    public Map<String, String> getErrors() { return errors; }

    @Override
    public String toString() {
        return String.format(
                "Success: %d, Failed: %d, Total: %d, Duration: %.2fs",
                successCount, failureCount, getTotalCount(), getDurationMs() / 1000.0
        );
    }

    public String getDetailedReport() {
        StringBuilder report = new StringBuilder();
        report.append("\n========================================\n");
        report.append("BULK EMAIL REPORT\n");
        report.append("========================================\n");
        report.append(String.format("Total Emails: %d\n", getTotalCount()));
        report.append(String.format("Successful: %d (%.1f%%)\n",
                successCount, getTotalCount() > 0 ? (successCount * 100.0 / getTotalCount()) : 0));
        report.append(String.format("Failed: %d (%.1f%%)\n",
                failureCount, getTotalCount() > 0 ? (failureCount * 100.0 / getTotalCount()) : 0));
        report.append(String.format("Duration: %.2f seconds\n", getDurationMs() / 1000.0));

        if (!errors.isEmpty()) {
            report.append("\n--- Failed Emails ---\n");
            errors.forEach((email, error) ->
                    report.append(String.format("  ✗ %s: %s\n", email, error))
            );
        }

        report.append("========================================\n");
        return report.toString();
    }

}
