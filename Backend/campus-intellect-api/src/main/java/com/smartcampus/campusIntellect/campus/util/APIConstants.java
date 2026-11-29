package com.smartcampus.campusIntellect.campus.util;

/**
 * Constants shared by the campus REST layer.
 *
 * <p>Paths, parameter names, response descriptions and permission scopes are declared here rather
 * than repeated as string literals across the controllers, so a rename is a single edit and
 * SonarQube does not flag duplicated literals.
 *
 * <p>Mirrors campus-core's own {@code APIConstants} on purpose: the two services are read and
 * maintained together, and an API that is laid out differently in each is harder to work with
 * than one that is laid out the same.
 */
public final class APIConstants {

    /** Security scheme the controllers declare in their OpenAPI metadata. */
    public static final String DEFAULT_SCHEME = "default";

    // ---------------------------------------------------------------------
    // Base paths
    // ---------------------------------------------------------------------

    /**
     * Prefix every campus resource sits under, which also selects the security filter chain that
     * validates campus-core's access token. The application's own
     * {@code /campusIntellect} context path is applied on top.
     */
    public static final String PATH_CAMPUS = "/campus";

    /** Base path of the department API. */
    public static final String PATH_DEPARTMENTS = PATH_CAMPUS + "/departments";

    /** Base path of the institution lookup API. */
    public static final String PATH_INSTITUTIONS = PATH_CAMPUS + "/institutions";

    /** The Model Context Protocol endpoint. One path, because the method is in the body. */
    public static final String PATH_MCP = PATH_CAMPUS + "/mcp";

    /** Base path of the staff API. */
    public static final String PATH_STAFF = PATH_CAMPUS + "/staff";

    /** Base path of the programme API. */
    public static final String PATH_PROGRAMS = PATH_CAMPUS + "/programs";

    /** Base path of the course API. */
    public static final String PATH_COURSES = PATH_CAMPUS + "/courses";

    /** Base path of the student API. */
    public static final String PATH_STUDENTS = PATH_CAMPUS + "/students";

    /**
     * Base path of a department's figures and findings.
     *
     * <p>Under the department rather than beside it: both are about one department and neither
     * means anything without it.
     */
    public static final String PATH_DEPARTMENT_ANALYTICS = PATH_DEPARTMENTS + "/{publicId}";

    /**
     * Base path of the department assistant.
     *
     * <p>Under {@code /ai} so that what is generated is never mistaken for what is recorded -
     * in the URL as well as in the response.
     */
    public static final String PATH_DEPARTMENT_AI = PATH_DEPARTMENTS + "/ai";

    // ---------------------------------------------------------------------
    // Path and request parameter names
    // ---------------------------------------------------------------------

    /** Path variable for the public identifier a resource is addressed by. */
    public static final String PUBLIC_ID = "publicId";

    /**
     * Query parameter narrowing a list to one department.
     *
     * <p>A scoping parameter rather than a filter: it takes the public id a list response
     * carries, and the service resolves it against the caller's own institute. The numeric
     * department id is not something a FIQL filter may name.
     */
    public static final String DEPARTMENT_PUBLIC_ID = "departmentPublicId";

    /** Query parameter naming the kind of post a proposed employee code is for. */
    public static final String STAFF_CATEGORY = "staffCategory";

    // ---------------------------------------------------------------------
    // Response descriptions, for the generated documentation
    // ---------------------------------------------------------------------

    /** 200. */
    public static final String RESP_OK = "Successfully read.";

    /** 201. */
    public static final String RESP_CREATED = "Successfully created.";

    /** 204. */
    public static final String RESP_NO_CONTENT = "Successfully deleted.";

    /** 400. */
    public static final String RESP_BAD_REQUEST =
            "The payload failed validation, or it names something this institute does not have.";

    /** 401. */
    public static final String RESP_UNAUTHORIZED = "Authentication failed or credentials are missing.";

    /** 404. */
    public static final String RESP_NOT_FOUND = "No such record exists at this institute.";

    /** 409. */
    public static final String RESP_CONFLICT =
            "A different record already holds one of these unique values, or it changed since it was read.";

    /** 500. */
    public static final String RESP_SERVER_ERROR = "An unexpected error occurred.";

    /** 503, where the assistant rather than core is the service that did not answer. */
    public static final String RESP_AI_UNAVAILABLE =
            "The assistant is switched off or did not answer. The record can still be saved without it.";

    /** 503. */
    public static final String RESP_CORE_UNAVAILABLE = "campus-core did not answer, so the caller is unknown.";

    private APIConstants() {
        // constants holder - not instantiable
    }

    /**
     * Permission scopes the campus APIs are guarded by.
     *
     * <p>Declared in each controller's OpenAPI {@code @SecurityRequirement} so the generated
     * documentation states what a caller needs. Enforcement happens in the security layer.
     */
    public static final class PermissionConstants {

        /** Read or search departments of the caller's institute. */
        public static final String CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH =
                "CAMPUSINTELLECT_DEPARTMENT_READ_SEARCH";

        /** Create, update or retire departments of the caller's institute. */
        public static final String CAMPUSINTELLECT_DEPARTMENT_WRITE = "CAMPUSINTELLECT_DEPARTMENT_WRITE";

        /** Read or search staff. */
        public static final String CAMPUSINTELLECT_STAFF_READ_SEARCH = "CAMPUSINTELLECT_STAFF_READ_SEARCH";

        /** Appoint, change or relieve staff of the caller's institute. */
        public static final String CAMPUSINTELLECT_STAFF_WRITE = "CAMPUSINTELLECT_STAFF_WRITE";

        /** Read or search programmes. */
        public static final String CAMPUSINTELLECT_PROGRAM_READ_SEARCH = "CAMPUSINTELLECT_PROGRAM_READ_SEARCH";

        /** Open, change or retire programmes of the caller's institute. */
        public static final String CAMPUSINTELLECT_PROGRAM_WRITE = "CAMPUSINTELLECT_PROGRAM_WRITE";

        /** Read or search courses. */
        public static final String CAMPUSINTELLECT_COURSE_READ_SEARCH = "CAMPUSINTELLECT_COURSE_READ_SEARCH";

        /** Read or search students. */
        public static final String CAMPUSINTELLECT_STUDENT_READ_SEARCH = "CAMPUSINTELLECT_STUDENT_READ_SEARCH";

        /** Enter, correct or enrol students of the caller's institute. */
        public static final String CAMPUSINTELLECT_STUDENT_WRITE = "CAMPUSINTELLECT_STUDENT_WRITE";

        /** Read or search admission cycles, applications and offers. */
        public static final String CAMPUSINTELLECT_ADMISSION_READ_SEARCH =
                "CAMPUSINTELLECT_ADMISSION_READ_SEARCH";

        /** Take applications, decide them, issue offers and enrol. */
        public static final String CAMPUSINTELLECT_ADMISSION_WRITE = "CAMPUSINTELLECT_ADMISSION_WRITE";

        /** Ask the assistant for a suggestion about the caller's own records. */
        public static final String CAMPUSINTELLECT_AI_SUGGEST = "CAMPUSINTELLECT_AI_SUGGEST";

        /** Read the caller's institutions. */
        public static final String CAMPUSINTELLECT_INSTITUTION_READ_SEARCH =
                "CAMPUSINTELLECT_INSTITUTION_READ_SEARCH";

        private PermissionConstants() {
            // constants holder - not instantiable
        }
    }
}
