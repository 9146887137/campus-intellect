package com.smartcampus.campusIntellect.generic.service.impl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;
import com.smartcampus.campusIntellect.service.generic.GenericService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Id;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.TypedQuery;
import jakarta.transaction.Transactional;

public abstract class AbstractService<P, T> implements GenericService<P, T> {

    private static String INSIDE_CLASS_LOG = "Inside @class AbstractService and @Method:{}";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AbstractService.class);

    protected GenericRepository<T> genericRepository;

    protected Class<T> entityType;

    @PersistenceContext
    protected EntityManager entityManager;

    protected AbstractService(GenericRepository<T> genericRepository, Class<T> entityType) {
        this.genericRepository = genericRepository;
        this.entityType = entityType;
    }

    @Override
    public T create(T entity) {
        log.info( INSIDE_CLASS_LOG, "create" );
        return genericRepository.saveAndFlush( entity );
    }

    @Override
    @Transactional
    public T update(T entity) {
        P entityId = extractPrimeryKey( entity );
        T existingEntity = findByPk( entityId );
        if ( existingEntity != null ) {
            return entityManager.merge( entity );
        } else {
            throw new BusinessException( "Entity with id " + entityId + " not found." );
        }
    }

    private T findByPk(P primaryKey) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<T> cq = cb.createQuery( entityType );
        Root<T> root = cq.from( entityType );
        String primaryKeyName = getPrimaryKeyName();
        cq.select( root ).where( cb.equal( root.get( primaryKeyName ), primaryKey ) );
        return entityManager.createQuery( cq ).getSingleResult();
    }

    private String getPrimaryKeyName() {
        for ( Field field : entityType.getDeclaredFields() ) {
            if ( field.isAnnotationPresent( Id.class ) ) {
                return field.getName();
            }
        }
        throw new BusinessException( "No primary key field found in the entity class: " + entityType.getName() );
    }

    @SuppressWarnings( "unchecked" )
    private P extractPrimeryKey(T entity) {
        try {
            for ( Field field : entityType.getDeclaredFields() ) {
                if ( field.isAnnotationPresent( Id.class ) ) {
                    field.setAccessible( true );
                    return (P) field.get( entity );
                }
            }
            return null;
        } catch ( Exception e ) {
            throw new BusinessException( "Faild to finding primary key attributes with entity:" + entity );
        }
    }

    @Override
    public T findById(P id) {
        log.info( INSIDE_CLASS_LOG, "findById" );
        return this.findByPk( id );
    }

    @Override
    public List<T> findAllById(List<Integer> ids) {
        if ( ids == null || ids.isEmpty() ) {
            throw new BusinessException( "Ids to remove should be not null or not empty" );
        }
        return genericRepository.findAllById( ids );
    }

    @Override
    @Transactional
    public void deleteById(P id) {
        log.info( INSIDE_CLASS_LOG, "deleteById" );
        if ( id == null ) {
            throw new BusinessException( "id should be not null " );
        }
        T entity = findByPk( id );
        genericRepository.delete( entity );
    }

    @Override
    @Transactional
    public void deleteAll(List<T> entities) {
        log.info( INSIDE_CLASS_LOG, "deleteAll" );
        genericRepository.deleteAll( entities );
    }

    /**
     * Search entities with dynamic filter, pagination, ordering.
     *
     * @param filter Map<String,Object> for fieldName->value (equals).
     * @param orderBy fieldName to order by, can be null.
     * @param asc     true for ascending, false for descending order.
     * @param offset  offset index (skip how many).
     * @param limit   max number of results to fetch.
     * @return        List of filtered, ordered, paginated results.
     */
    @Override
    public List<T> search(Map<String, Object> filter, String orderBy, int offset, int limit) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        boolean asc = true;
        CriteriaQuery<T> cq = cb.createQuery(entityType);
        Root<T> root = cq.from(entityType);

        List<Predicate> predicates = new ArrayList<>();

        if (filter != null && !filter.isEmpty()) {
            for (Map.Entry<String, Object> entry : filter.entrySet()) {
                if (entry.getValue() != null && entry.getKey() != null) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    
                    if (key.endsWith("_like")) {
                        String fieldName = key.substring(0, key.length() - 5);
                        if (value instanceof String) {
                            predicates.add(cb.like(cb.lower(root.get(fieldName).as(String.class)), 
                                "%" + ((String) value).toLowerCase() + "%"));
                        }
                    } else if (key.endsWith("_in")) {
                        String fieldName = key.substring(0, key.length() - 3);
                        if (value instanceof List) {
                            predicates.add(root.get(fieldName).in((List<?>) value));
                        }
                    } else if (key.endsWith("_gte")) {
                        String fieldName = key.substring(0, key.length() - 5);
                        if (value instanceof Comparable) {
                            predicates.add(cb.greaterThanOrEqualTo(root.get(fieldName), (Comparable) value));
                        }
                    } else if (key.endsWith("_lte")) {
                        String fieldName = key.substring(0, key.length() - 4);
                        if (value instanceof Comparable) {
                            predicates.add(cb.lessThanOrEqualTo(root.get(fieldName), (Comparable) value));
                        }
                    } else if (key.endsWith("_gt")) {
                        String fieldName = key.substring(0, key.length() - 3);
                        if (value instanceof Comparable) {
                            predicates.add(cb.greaterThan(root.get(fieldName), (Comparable) value));
                        }
                    } else if (key.endsWith("_lt")) {
                        String fieldName = key.substring(0, key.length() - 3);
                        if (value instanceof Comparable) {
                            predicates.add(cb.lessThan(root.get(fieldName), (Comparable) value));
                        }
                    } else {
                        predicates.add(cb.equal(root.get(key), value));
                    }
                }
            }
        }

        if (!predicates.isEmpty()) {
            cq.where(cb.and(predicates.toArray(new Predicate[0])));
        }

        if (orderBy != null && !orderBy.isBlank()) {
            boolean isDesc = orderBy.startsWith("-");
            String fieldName = isDesc ? orderBy.substring(1) : orderBy;
            Order order = isDesc ? cb.desc(root.get(fieldName)) : cb.asc(root.get(fieldName));
            cq.orderBy(order);
        }

        TypedQuery<T> q = entityManager.createQuery(cq);

        if (offset >= 0) {
            q.setFirstResult(offset);
        }
        if (limit > 0) {
            q.setMaxResults(limit);
        }

        return q.getResultList();
    }
}
