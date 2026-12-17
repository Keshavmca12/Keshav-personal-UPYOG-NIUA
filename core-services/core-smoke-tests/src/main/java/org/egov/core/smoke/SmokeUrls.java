package org.egov.core.smoke;

/**
 * Builds request paths from gateway {@code basePath} values and per-check suffixes.
 */
public final class SmokeUrls {

    private SmokeUrls() {
    }

    public static String endpoint(String basePath, String path) {
        String suffix = path.startsWith("/") ? path : "/" + path;
        if (basePath == null || basePath.isBlank()) {
            return suffix;
        }
        String prefix = basePath.startsWith("/") ? basePath : "/" + basePath;
        if (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        if (suffix.equals(prefix) || suffix.startsWith(prefix + "/")) {
            return suffix;
        }
        return prefix + suffix;
    }
}