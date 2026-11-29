package com.smartcampus.campusIntellect.campus.integration.impl;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;
import com.smartcampus.campusIntellect.campus.exception.CampusAuthenticationException;
import com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException;
import com.smartcampus.campusIntellect.campus.integration.CoreUserIntegrationService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Map;

/**
 * Implementation of {@link CoreUserIntegrationService}.
 *
 * <p>Forwards the caller's own bearer token to campus-core rather than using a service account.
 * Core then answers for that person, so this service can never see more than the caller could,
 * and an expired token fails here rather than quietly returning somebody else's institute.
 */
@Service("campusCoreUserIntegrationService")
public class CoreUserIntegrationServiceImpl implements CoreUserIntegrationService {

    private static final Logger logger = LogManager.getLogger(CoreUserIntegrationServiceImpl.class);

    private static final String ME_INSTITUTES_PATH = "/campus/users/me/institutes";
    private static final String BEARER_PREFIX = "Bearer ";

    private final RestClient restClient;

    public CoreUserIntegrationServiceImpl(
            RestClient.Builder restClientBuilder,
            @Value("${campus.core.base-url:http://localhost:8080/api}") String coreBaseUrl) {
        this.restClient = restClientBuilder.baseUrl(coreBaseUrl).build();
    }

    @Override
    public CallerContext resolveCaller() {
        String token = currentBearerToken();
        Map<String, Object> body = fetchInstitutes(token);
        return toCallerContext(body);
    }

    /**
     * The Authorization header of the request being handled.
     *
     * @return the full header value
     * @throws CampusAuthenticationException if the request has none
     */
    private String currentBearerToken() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new CampusAuthenticationException("No request in scope, so no caller to resolve.");
        }

        HttpServletRequest request = attributes.getRequest();
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            throw new CampusAuthenticationException("The request carries no bearer token.");
        }
        return header;
    }

    /** Asks core who the token belongs to. */
    private Map<String, Object> fetchInstitutes(String authorizationHeader) {
        try {
            logger.debug("Resolving the caller against campus-core");
            return restClient.get()
                    .uri(ME_INSTITUTES_PATH)
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new CampusAuthenticationException(
                                "campus-core rejected the token with " + response.getStatusCode());
                    })
                    .body(Map.class);
        } catch (CampusAuthenticationException authenticationFailure) {
            throw authenticationFailure;
        } catch (Exception failure) {
            logger.error("Could not reach campus-core to resolve the caller", failure);
            throw new CoreUnavailableException("campus-core could not be reached.", failure);
        }
    }

    /**
     * Reads the user and the institute out of core's answer.
     *
     * <p>Core returns every institute the person holds a role at; the one marked primary is the
     * one this service works in. A person with no institute is refused rather than defaulted to
     * the first row, because defaulting would silently put their work somewhere arbitrary.
     */
    @SuppressWarnings("unchecked")
    private CallerContext toCallerContext(Map<String, Object> body) {
        if (body == null || body.get("userId") == null) {
            throw new CampusAuthenticationException("campus-core returned no user for this token.");
        }

        Long userId = toLong(body.get("userId"));
        Long instituteId = toLong(body.get("primaryInstituteId"));

        if (instituteId == null) {
            List<Map<String, Object>> institutes =
                    (List<Map<String, Object>>) body.getOrDefault("institutes", List.of());
            instituteId = firstActiveInstituteId(institutes);
        }

        if (instituteId == null) {
            throw new CampusAuthenticationException(
                    "The caller holds no institute, so there is nothing to read or write here.");
        }

        logger.debug("Caller resolved: user {} at institute {}", userId, instituteId);
        return new CallerContext(userId, instituteId);
    }

    /** The first institute whose role is live, or null when none is. */
    private Long firstActiveInstituteId(List<Map<String, Object>> institutes) {
        for (Map<String, Object> membership : institutes) {
            if ("ACTIVE".equals(membership.get("roleStatus"))) {
                return toLong(membership.get("instituteId"));
            }
        }
        return null;
    }

    /** JSON numbers arrive as Integer or Long depending on size. */
    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return null;
    }
}
