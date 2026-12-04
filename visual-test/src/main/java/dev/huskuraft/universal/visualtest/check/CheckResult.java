package dev.huskuraft.universal.visualtest.check;

public record CheckResult(
        String name,
        boolean passed,
        String detail
) {

    public static CheckResult of(String name, boolean passed, String detail) {
        return new CheckResult(name, passed, detail);
    }

    public static CheckResult fail(String name, String detail) {
        return new CheckResult(name, false, detail);
    }

    public String status() {
        return passed ? "PASS" : "FAIL";
    }

}
