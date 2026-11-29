package com.smartcampus.campusIntellect.campus.util;

import com.smartcampus.campusIntellect.campus.dto.PageableSearchRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

/**
 * Turns a search request's paging and sorting into a {@link Pageable}.
 *
 * <p>In one place because the rule that matters is the same for every list: a caller may sort
 * only by a property on the allow-list. {@code sortBy} goes into a query, and accepting whatever
 * arrives would let a caller order by a column that is not indexed, or name something that is not
 * a property at all and get an exception instead of a page.
 */
public final class PageRequests {

    private PageRequests() {
        // Helpers only; nothing to construct.
    }

    /**
     * The page to fetch.
     *
     * @param request     the caller's paging and sorting
     * @param sortable    the properties this list may be ordered by
     * @param defaultSort the property to use when the caller named none, or named one that is not
     *                    on the list
     * @return the page request
     */
    public static Pageable of(PageableSearchRequest request, Set<String> sortable, String defaultSort) {
        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 25;

        String property = request.getSortBy();
        if (property == null || !sortable.contains(property)) {
            property = defaultSort;
        }

        Sort.Direction direction = "DESC".equalsIgnoreCase(request.getSortDirection())
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        return PageRequest.of(page, size, Sort.by(direction, property));
    }
}
