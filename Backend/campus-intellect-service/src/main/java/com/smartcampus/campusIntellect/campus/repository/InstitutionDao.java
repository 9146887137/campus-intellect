package com.smartcampus.campusIntellect.campus.repository;

import com.enttribe.core.generic.dao.IGenericDao;
import com.smartcampus.campusIntellect.campus.model.Institution;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Adapts {@link InstitutionRepository} to the generic DAO contract campus-core's
 * {@code AbstractService} is written against.
 *
 * <p>Delegates for the same reason {@code DepartmentDao} does: so the repository stays the one
 * way these rows are reached, rather than an EntityManager in one path and Spring Data in the
 * other.
 *
 * <p>The writing methods are inherited by the service but never called: these rows are synced
 * from the identity registry, and {@code InstitutionService} exposes only lookups.
 */
@Repository("campusInstitutionDao")
public class InstitutionDao implements IGenericDao<Long, Institution> {

    private final InstitutionRepository repository;

    public InstitutionDao(InstitutionRepository repository) {
        this.repository = repository;
    }

    @Override
    public Institution create(Institution entity) {
        return repository.save(entity);
    }

    @Override
    public Institution update(Institution entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Institution entity) {
        repository.delete(entity);
    }

    @Override
    public Institution findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public List<Institution> findAll() {
        return repository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
