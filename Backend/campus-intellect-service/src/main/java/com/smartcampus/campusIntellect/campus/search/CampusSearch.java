package com.smartcampus.campusIntellect.campus.search;

import com.smartcampus.campusIntellect.campus.dto.FiqlSearchRequest;
import com.smartcampus.campusIntellect.campus.dto.PagedResponse;
import com.smartcampus.campusIntellect.campus.exception.InvalidFilterException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.function.Function;

/**
 * The parts every generic search shares: the tenant, the filter, the window and the order.
 *
 * <p>Here rather than in each service because the tenant is the part that must not vary. A list
 * that forgets to apply it is not a slower list, it is one institute reading another's rows, and
 * the only way to be sure every list applies it is for every list to build its query the same
 * way.
 *
 * @param <T> the entity being searched
 */
public final class CampusSearch<T> {

    private final SearchableFields searchable;
    private final Specification<T> always;

    private CampusSearch(SearchableFields searchable, Specification<T> always) {
        this.searchable = searchable;
        this.always = always;
    }

    /**
     * A search over one entity.
     *
     * @param searchable the fields a caller may name
     * @param always     what is true of every row returned - the institute, and the soft-delete
     *                   marker where the entity has one. Never optional, never from the request.
     * @param <T>        the entity
     * @return the search
     */
    public static <T> CampusSearch<T> of(SearchableFields searchable, Specification<T> always) {
        return new CampusSearch<>(searchable, always);
    }

    /**
     * The query for a request: what is always true, and the caller's filter.
     *
     * @param request the caller's filter; may be null
     * @return the specification
     * @throws InvalidFilterException if the filter is not valid or names an unknown field
     */
    public Specification<T> specificationFor(FiqlSearchRequest request) {
        Specification<T> filter = request == null
                ? null
                : FiqlSpecifications.from(request.getFilter(), searchable);

        return filter == null ? always : always.and(filter);
    }

    /**
     * The window and order for a request.
     *
     * <p>Offset and limit rather than page and size, because that is what a caller paging
     * through a filtered list actually has. Spring Data wants a page, so the offset is divided -
     * which is exact whenever the offset is a multiple of the limit, as it is when paging.
     *
     * @param request     the caller's window; may be null
     * @param defaultSort the field to order by when the caller named none
     * @return the page request
     * @throws InvalidFilterException if the caller asked to order by a field this list does not
     *         offer
     */
    public Pageable pageableFor(FiqlSearchRequest request, String defaultSort) {
        int limit = request == null || request.getLimit() == null ? 25 : request.getLimit();
        int offset = request == null || request.getOffset() == null ? 0 : request.getOffset();

        return PageRequest.of(offset / limit, limit, sortFor(request, defaultSort));
    }

    private Sort sortFor(FiqlSearchRequest request, String defaultSort) {
        String selector = request == null ? null : request.getOrderBy();

        if (selector != null && !selector.isBlank() && !searchable.canSortBy(selector)) {
            throw new InvalidFilterException(
                    "Cannot order by '" + selector + "'. Available: " + searchable.available() + ".");
        }

        String property = selector == null || selector.isBlank()
                ? defaultSort
                : searchable.propertyFor(selector);

        boolean descending = request != null && "DESC".equalsIgnoreCase(request.getOrderDirection());
        return Sort.by(descending ? Sort.Direction.DESC : Sort.Direction.ASC, property);
    }

    /**
     * A page of rows as the API returns it.
     *
     * @param page    what the repository returned
     * @param request the caller's window, so the response can echo it back
     * @param mapper  how to turn the rows into responses
     * @param <R>     the response type
     * @return the page
     */
    public <R> PagedResponse<R> toPagedResponse(Page<T> page, FiqlSearchRequest request,
                                                Function<List<T>, List<R>> mapper) {
        int limit = request == null || request.getLimit() == null ? page.getSize() : request.getLimit();
        int offset = request == null || request.getOffset() == null ? 0 : request.getOffset();

        return new PagedResponse<>(
                mapper.apply(page.getContent()),
                limit == 0 ? 0 : offset / limit,
                limit,
                page.getTotalElements());
    }
}
