package com.smartcampus.campusIntellect.service.generic;

import java.util.List;
import java.util.Map;

/**
 * A generic service interface providing CRUD operations for entities of type T.
 *
 * @param <T> The entity type.
 */
public interface GenericService<P, T> {

  /**
   * Creates a new entity.
   *
   * @param entity The entity to create.
   * @return The created entity.
   */
  T create(T entity);

  /**
   * Updates an existing entity.
   *
   * @param entity The entity to update.
   * @return The updated entity.
   */
  T update(T entity);

  /**
   * Finds an entity by its unique identifier.
   *
   * @param id The identifier of the entity to find.
   * @return An Optional containing the entity if found, or empty if not
   * found.
   */
  T findById(P id);

  /**
   * Finds multiple entities by their unique identifiers.
   *
   * @param id The list of identifiers of the entities to find.
   * @return A list of entities found.
   */
  List<T> findAllById(List<Integer> id);

  /**
   * Deletes an entity by its unique identifier.
   *
   * @param id The identifier of the entity to delete.
   */
  void deleteById(P id);

  /**
   * Deletes a list of entities.
   *
   * @param entities The list of entities to delete.
   */
  void deleteAll(List<T> entities);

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
  List<T> search(Map<String, Object> filter, String orderBy, int offset, int limit);


}
