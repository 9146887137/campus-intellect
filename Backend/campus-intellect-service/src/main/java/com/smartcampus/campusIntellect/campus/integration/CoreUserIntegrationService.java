package com.smartcampus.campusIntellect.campus.integration;

import com.smartcampus.campusIntellect.campus.dto.CallerContext;

/**
 * Talks to campus-core about the signed-in user.
 *
 * <p>Campus-core is a separate service, so the call lives behind an integration interface rather
 * than inside a business service: the URL, the headers, the token and the handling of a core
 * outage all belong here, and nothing downstream should know core is reached over HTTP at all.
 */
public interface CoreUserIntegrationService {

    /**
     * Resolves the caller of the request being handled.
     *
     * @return who they are and which institute they work in
     * @throws com.smartcampus.campusIntellect.campus.exception.CampusAuthenticationException
     *         if the request carries no usable token, or core does not recognise it
     * @throws com.smartcampus.campusIntellect.campus.exception.CoreUnavailableException
     *         if campus-core cannot be reached
     */
    CallerContext resolveCaller();
}
