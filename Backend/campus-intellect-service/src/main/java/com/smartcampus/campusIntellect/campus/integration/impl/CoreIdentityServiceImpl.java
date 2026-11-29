package com.smartcampus.campusIntellect.campus.integration.impl;

import com.smartcampus.campusIntellect.campus.exception.CampusAuthenticationException;
import com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException;
import com.smartcampus.campusIntellect.campus.integration.CoreIdentityService;
import com.smartcampus.campusIntellect.campus.model.StaffCategory;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Implementation of {@link CoreIdentityService}.
 *
 * <p>Calls campus-core's sync endpoints, which upsert a person keyed on the owning system and
 * that system's own id. This service sends {@code CAMPUS_INTELLECT} and the staff record's
 * public id, so the same appointment always resolves to the same core user however many times
 * it is sent.
 *
 * <p>The caller's own bearer token is forwarded rather than a service account, as everywhere
 * else this service talks to core: core then answers for the person who asked, and an
 * administrator cannot create people at an institute they do not work at by going through this
 * service.
 *
 * <p>No password, no token and no Keycloak credential passes through here. Core owns the
 * identity provider and this service never holds the keys to it.
 */
@Service("campusCoreIdentityService")
public class CoreIdentityServiceImpl implements CoreIdentityService {

    private static final Logger logger = LogManager.getLogger(CoreIdentityServiceImpl.class);

    private static final String TEACHER_SYNC_PATH = "/campus/sync/teachers";
    private static final String USER_SYNC_PATH = "/campus/sync/users";
    private static final String STUDENT_SYNC_PATH = "/campus/sync/students";
    private static final String BEARER_PREFIX = "Bearer ";

    private static final String INVITATION_PATH = "/campus/users/{userId}/invitation";

    private static final String SOURCE_SYSTEM = "CAMPUS_INTELLECT";
    private static final String CORE_USER_ID = "coreUserId";

    private final RestClient restClient;

    public CoreIdentityServiceImpl(
            RestClient.Builder restClientBuilder,
            @Value("${campus.core.base-url:http://localhost:8080/api}") String coreBaseUrl) {
        this.restClient = restClientBuilder.baseUrl(coreBaseUrl).build();
    }

    @Override
    public Long mirrorStaff(StaffIdentity identity) {
        logger.info("Mirroring staff {} into campus-core as {}",
                identity.staffPublicId(), roleOf(identity.category()));

        Map<String, Object> body = payloadFor(identity);
        Map<?, ?> answer = post(pathFor(identity.category()), body, identity.staffPublicId());

        Long userId = userIdIn(answer);
        if (userId == null) {
            throw new CoreUnavailableException(
                    "campus-core mirrored staff " + identity.staffPublicId() + " but returned no user id.",
                    null);
        }

        logger.info("Staff {} is campus-core user {}", identity.staffPublicId(), userId);
        return userId;
    }

    @Override
    public Long mirrorStudent(StudentIdentity identity) {
        logger.info("Mirroring student {} into campus-core", identity.studentPublicId());

        Map<?, ?> answer = post(STUDENT_SYNC_PATH, payloadFor(identity), identity.studentPublicId());

        Long userId = userIdIn(answer);
        if (userId == null) {
            throw new CoreUnavailableException(
                    "campus-core mirrored student " + identity.studentPublicId()
                            + " but returned no user id.", null);
        }

        logger.info("Student {} is campus-core user {}", identity.studentPublicId(), userId);
        return userId;
    }

    /**
     * What core is sent about a student.
     *
     * <p>The same shape as a member of staff, with the role core's student alias implies and
     * the admission number as the role's code. Only fields that were given are included: core
     * reads an omitted field as unchanged, and sending nulls would wipe what another system
     * knows about the same person.
     */
    private Map<String, Object> payloadFor(StudentIdentity identity) {
        Map<String, Object> body = new HashMap<>();
        body.put("sourceSystem", SOURCE_SYSTEM);
        body.put("sourceUniqueId", identity.studentPublicId());
        body.put("firstName", identity.firstName());
        body.put("lastName", identity.lastName());
        body.put("role", "STUDENT");
        // A role core stores with no status is a role nothing can tell is live.
        body.put("roleStatus", "ACTIVE");

        putIfPresent(body, "gender", identity.gender());
        putIfPresent(body, "roleCode", identity.admissionNumber());
        putIfPresent(body, "programName", identity.programName());
        putIfPresent(body, "institutionCode", identity.institutionCode());
        putIfPresent(body, "institutionName", identity.institutionName());
        putDate(body, "dateOfBirth", identity.dateOfBirth());
        putDate(body, "admissionDate", identity.admissionDate());

        Map<String, Object> contact = new HashMap<>();
        putIfPresent(contact, "primaryEmail", identity.personalEmail());
        putIfPresent(contact, "primaryPhone", identity.personalPhone());
        if (!contact.isEmpty()) {
            body.put("contactDetails", contact);
        }
        return body;
    }

    @Override
    public Invitation inviteToSignIn(Long coreUserId) {
        logger.info("Asking campus-core to invite user {} to sign in", coreUserId);

        String token = currentBearerToken();
        try {
            Map<?, ?> answer = restClient.post()
                    .uri(INVITATION_PATH, coreUserId)
                    .header(HttpHeaders.AUTHORIZATION, token)
                    .retrieve()
                    .body(Map.class);

            return toInvitation(answer);

        } catch (RuntimeException failure) {
            logger.error("campus-core would not invite user {}", coreUserId, failure);
            throw new CoreUnavailableException(
                    "campus-core could not invite this person to sign in.", failure);
        }
    }

    /** Core's answer, with anything missing read as "it did not happen". */
    private Invitation toInvitation(Map<?, ?> answer) {
        if (answer == null) {
            return new Invitation(false, false, "campus-core returned nothing.");
        }
        return new Invitation(
                Boolean.TRUE.equals(answer.get("hasAccount")),
                Boolean.TRUE.equals(answer.get("invitationSent")),
                answer.get("message") instanceof String message ? message : "");
    }

    /**
     * Teaching staff become teachers; everybody else becomes staff.
     *
     * <p>Core has a dedicated alias for teachers because that is the role most satellites
     * create, and using it means this service does not have to name the role at all.
     */
    private String pathFor(StaffCategory category) {
        return category == StaffCategory.TEACHING ? TEACHER_SYNC_PATH : USER_SYNC_PATH;
    }

    private String roleOf(StaffCategory category) {
        return category == StaffCategory.TEACHING ? "TEACHER" : "STAFF";
    }

    /**
     * What core is sent.
     *
     * <p>Only fields that were given are included. Core treats an omitted field as "unchanged",
     * so sending nulls for everything a form left empty would wipe details another system had
     * already recorded about the same person.
     */
    private Map<String, Object> payloadFor(StaffIdentity identity) {
        Map<String, Object> body = new HashMap<>();
        body.put("sourceSystem", SOURCE_SYSTEM);
        body.put("sourceUniqueId", identity.staffPublicId());
        body.put("firstName", identity.firstName());
        body.put("lastName", identity.lastName());
        body.put("role", roleOf(identity.category()));
        // Said explicitly: a role core stores with no status is a role nothing can tell is live,
        // and the caller's own sign-in resolves their institute by looking for a live one.
        body.put("roleStatus", "ACTIVE");

        putIfPresent(body, "middleName", identity.middleName());
        putIfPresent(body, "gender", identity.gender());
        putIfPresent(body, "roleCode", identity.employeeCode());
        putIfPresent(body, "designation", identity.designation());
        putIfPresent(body, "departmentName", identity.departmentName());
        putIfPresent(body, "qualification", identity.qualification());
        putIfPresent(body, "specialization", identity.specialization());
        putIfPresent(body, "institutionCode", identity.institutionCode());
        putIfPresent(body, "institutionName", identity.institutionName());
        putIfPresent(body, "profileImageUrl", identity.photoUrl());
        putDate(body, "dateOfBirth", identity.dateOfBirth());
        putDate(body, "appointmentDate", identity.joiningDate());

        Map<String, Object> contact = contactFor(identity);
        if (!contact.isEmpty()) {
            body.put("contactDetails", contact);
        }
        return body;
    }

    private Map<String, Object> contactFor(StaffIdentity identity) {
        Map<String, Object> contact = new HashMap<>();
        putIfPresent(contact, "primaryEmail", identity.personalEmail());
        putIfPresent(contact, "primaryPhone", identity.personalPhone());
        return contact;
    }

    /**
     * Sends the payload and hands back what core said.
     *
     * <p>Every failure becomes {@link CoreUnavailableException}, including a rejection: from
     * this service's point of view the outcome is the same - the person is not in core yet, the
     * appointment stands, and the link can be retried. The cause is logged, which is the only
     * record of it.
     */
    private Map<?, ?> post(String path, Map<String, Object> body, String staffPublicId) {
        String token = currentBearerToken();
        try {
            return restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, token)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

        } catch (RuntimeException failure) {
            logger.error("campus-core would not mirror staff {}", staffPublicId, failure);
            throw new CoreUnavailableException(
                    "campus-core could not record the person behind this appointment.", failure);
        }
    }

    private Long userIdIn(Map<?, ?> answer) {
        if (answer == null) {
            return null;
        }
        Object value = answer.get(CORE_USER_ID);
        return value instanceof Number number ? number.longValue() : null;
    }

    /**
     * The Authorization header of the request being handled.
     *
     * @throws CampusAuthenticationException if the request has none, since core would refuse it
     */
    private String currentBearerToken() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new CampusAuthenticationException("No request in scope, so no caller to act as.");
        }

        HttpServletRequest request = attributes.getRequest();
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new CampusAuthenticationException("The request carries no bearer token.");
        }
        return header;
    }

    private void putIfPresent(Map<String, Object> body, String key, String value) {
        if (value != null && !value.isBlank()) {
            body.put(key, value.trim());
        }
    }

    private void putDate(Map<String, Object> body, String key, LocalDate value) {
        if (value != null) {
            body.put(key, value.toString());
        }
    }
}
