package dev.huskuraft.universal.api.platform;

// what a player writes in a bug report or feature request, and which details they chose to send with it
public record ModReport(
        Type type,
        String title,
        String description,
        String contact,
        boolean includeMods,
        boolean includeLogs,
        boolean includeSystemInfo
) {

    public enum Type {
        BUG,
        FEATURE
    }

}
