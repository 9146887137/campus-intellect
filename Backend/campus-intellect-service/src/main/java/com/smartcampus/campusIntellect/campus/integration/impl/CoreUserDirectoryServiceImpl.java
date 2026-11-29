package com.smartcampus.campusIntellect.campus.integration.impl;

import com.smartcampus.campusIntellect.campus.dto.CorePerson;
import com.smartcampus.campusIntellect.campus.integration.CoreUserDirectoryService;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementation of {@link CoreUserDirectoryService}.
 *
 * <p>Reads names from campus-core one id at a time - core exposes no batch lookup - and keeps
 * what it learns for a short while. A page of departments is typically the work of one or two
 * people, so the cache turns a page of twenty-five rows into one call, and the next page into
 * none.
 *
 * <p>The cache holds display names only, never tokens, roles or contact details, and it expires
 * so a renamed person stops being wrong within minutes rather than at the next restart. Its size
 * is bounded: an unbounded map keyed by something a caller can influence is a slow memory leak.
 *
 * <p>Like the rest of this service's talk to core, the caller's own bearer token is forwarded
 * rather than a service account, so core answers as the person who asked.
 */
@Service("campusCoreUserDirectoryService")
public class CoreUserDirectoryServiceImpl implements CoreUserDirectoryService {

    private static final Logger logger = LogManager.getLogger(CoreUserDirectoryServiceImpl.class);

    private static final String USER_PATH = "/campus/users/{userId}";
    private static final String BEARER_PREFIX = "Bearer ";

    private static final String FIRST_NAME = "firstName";
    private static final String LAST_NAME = "lastName";
    private static final String FULL_NAME = "fullName";
    private static final String CONTACT_DETAILS = "contactDetails";
    private static final String PRIMARY_EMAIL = "primaryEmail";
    private static final String PRIMARY_PHONE = "primaryPhone";
    private static final String DATE_OF_BIRTH = "dateOfBirth";
    private static final String GENDER = "gender";
    private static final String KEYCLOAK_ID = "keycloakId";
    private static final String PHOTO_URL = "profileImageUrl";

    private final RestClient restClient;
    private final Duration entryLifetime;
    private final int maxEntries;

    /** What core answered, with the moment it answered. */
    private final Map<Long, CachedName> cache = new ConcurrentHashMap<>();

    public CoreUserDirectoryServiceImpl(
            RestClient.Builder restClientBuilder,
            @Value("${campus.core.base-url:http://localhost:8080/api}") String coreBaseUrl,
            @Value("${campus.core.user-names.cache-seconds:300}") long cacheSeconds,
            @Value("${campus.core.user-names.cache-entries:500}") int maxEntries) {
        this.restClient = restClientBuilder.baseUrl(coreBaseUrl).build();
        this.entryLifetime = Duration.ofSeconds(cacheSeconds);
        this.maxEntries = maxEntries;
    }

    @Override
    public Map<Long, String> namesByIdFor(Collection<Long> userIds) {
        Set<Long> wanted = distinct(userIds);
        if (wanted.isEmpty()) {
            return Map.of();
        }

        logger.debug("Resolving {} user name(s) against campus-core", wanted.size());

        String token = currentBearerToken();
        Map<Long, String> names = new HashMap<>(wanted.size());
        for (Long userId : wanted) {
            String name = nameFor(userId, token);
            if (name != null) {
                names.put(userId, name);
            }
        }
        return names;
    }

    @Override
    public CorePerson personFor(Long userId) {
        if (userId == null) {
            return null;
        }

        logger.debug("Reading campus-core user {}", userId);

        String token = currentBearerToken();
        if (token == null) {
            return null;
        }

        Map<?, ?> body = fetchUser(userId, token);
        return body == null ? null : toPerson(userId, body);
    }

    /** One core user as this service's view of a person. */
    private CorePerson toPerson(Long userId, Map<?, ?> body) {
        Map<?, ?> contact = body.get(CONTACT_DETAILS) instanceof Map<?, ?> details ? details : Map.of();

        return new CorePerson(
                userId,
                text(body.get(FIRST_NAME)),
                text(body.get(LAST_NAME)),
                displayName(body),
                text(contact.get(PRIMARY_EMAIL)),
                text(contact.get(PRIMARY_PHONE)),
                dateOf(body.get(DATE_OF_BIRTH)),
                text(body.get(GENDER)),
                text(body.get(KEYCLOAK_ID)) != null,
                text(body.get(PHOTO_URL)));
    }

    /** A date core sent as an ISO string, or null when it sent nothing usable. */
    private LocalDate dateOf(Object value) {
        String text = text(value);
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text.substring(0, Math.min(10, text.length())));
        } catch (RuntimeException notADate) {
            logger.debug("campus-core sent {} where a date was expected", text);
            return null;
        }
    }

    /** The ids worth asking about: no nulls, no repeats, order kept for a readable log. */
    private Set<Long> distinct(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> wanted = new LinkedHashSet<>(userIds.size());
        for (Long userId : userIds) {
            if (userId != null) {
                wanted.add(userId);
            }
        }
        return wanted;
    }

    /**
     * One name, from the cache when it is still fresh and from core when it is not.
     *
     * <p>Without a token there is nothing to ask core with, so what the cache holds is the whole
     * answer.
     */
    private String nameFor(Long userId, String token) {
        CachedName cached = cache.get(userId);
        if (cached != null && cached.isFresh(entryLifetime)) {
            return cached.name();
        }
        if (token == null) {
            return null;
        }

        String name = fetchName(userId, token);
        if (name != null) {
            remember(userId, name);
        }
        return name;
    }

    /**
     * Asks core who a user id belongs to.
     *
     * <p>A failure is swallowed on purpose. The name decorates a row that has already been read
     * successfully, and losing the decoration is a better answer than losing the row.
     */
    private String fetchName(Long userId, String token) {
        Map<?, ?> body = fetchUser(userId, token);
        return body == null ? null : displayName(body);
    }

    /**
     * Reads one user from core.
     *
     * <p>A failure is swallowed on purpose. What core adds here decorates rows that have
     * already been read successfully, and losing the decoration is a better answer than losing
     * the rows.
     */
    private Map<?, ?> fetchUser(Long userId, String token) {
        try {
            return restClient.get()
                    .uri(USER_PATH, userId)
                    .header(HttpHeaders.AUTHORIZATION, token)
                    .retrieve()
                    .body(Map.class);

        } catch (RuntimeException unavailable) {
            logger.warn("campus-core did not answer for user {}: {}",
                    userId, unavailable.getMessage());
            return null;
        }
    }

    /** Core's own full name when it sent one, otherwise the parts joined. */
    private String displayName(Map<?, ?> body) {
        if (body == null) {
            return null;
        }
        String fullName = text(body.get(FULL_NAME));
        if (fullName != null) {
            return fullName;
        }

        String joined = String.join(" ",
                        Objects.toString(text(body.get(FIRST_NAME)), ""),
                        Objects.toString(text(body.get(LAST_NAME)), ""))
                .trim();
        return joined.isEmpty() ? null : joined;
    }

    private String text(Object value) {
        if (value instanceof String string && !string.isBlank()) {
            return string.trim();
        }
        return null;
    }

    /**
     * Keeps a name for next time.
     *
     * <p>Once the cache is full it is emptied rather than evicted one entry at a time. The point
     * is a bound, not a hit rate: these are a handful of names read again moments later, and a
     * full eviction policy would be more machinery than the problem deserves.
     */
    private void remember(Long userId, String name) {
        if (cache.size() >= maxEntries) {
            logger.debug("User name cache reached {} entries; clearing it", maxEntries);
            cache.clear();
        }
        cache.put(userId, new CachedName(name, Instant.now()));
    }

    /**
     * The Authorization header of the request being handled, or null outside one.
     *
     * <p>Null rather than a failure: a background caller still gets its rows, just without names.
     */
    private String currentBearerToken() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        return header != null && header.startsWith(BEARER_PREFIX) ? header : null;
    }

    /** A name and when it was learnt. */
    private record CachedName(String name, Instant readAt) {

        boolean isFresh(Duration lifetime) {
            return Duration.between(readAt, Instant.now()).compareTo(lifetime) < 0;
        }
    }
}
