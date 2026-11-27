package com.smartcampus.campusIntellect.utils;

/**
 * Normalizes AI / DB template routes to Angular template-router ids.
 */
public final class TemplateRouteNormalizer {

    private TemplateRouteNormalizer() {
    }

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String t = raw.trim();
        if (t.contains("/lectures/open-scheduling-form")) {
            return "lecture-planner";
        }
        String compact = t.replace(" ", "");
        if ("LECTURE|SCHEDULE".equalsIgnoreCase(compact) || "lecture|schedule".equalsIgnoreCase(compact)) {
            return "lecture-planner";
        }
        if ("SUBJECT|MANAGE".equalsIgnoreCase(compact) || "ACADEMICS|MANAGE".equalsIgnoreCase(compact)
                || "DEPARTMENT|ACADEMICS".equalsIgnoreCase(compact)) {
            return "department-academics";
        }
        String lowerKebab = t.toLowerCase().replace("_", "-");
        if ("department-academics".equals(lowerKebab) || "department_academics".equalsIgnoreCase(t)) {
            return "department-academics";
        }
        return t;
    }
}
