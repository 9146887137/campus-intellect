package com.smartcampus.campusIntellect.campus.repository;

import com.enttribe.core.generic.dao.IGenericDao;
import com.smartcampus.campusIntellect.campus.model.Department;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Adapts {@link DepartmentRepository} to the generic DAO contract campus-core's
 * {@code AbstractService} is written against.
 *
 * <p>The service implementation inherits its plain create, update and delete from
 * {@code AbstractService}, which reaches persistence through {@code IGenericDao}. The searching
 * and counting need Spring Data specifications, which need a repository. Rather than run two
 * persistence mechanisms over the same rows - an EntityManager in one path and Spring Data in the
 * other, each with its own first-level cache - this delegates, so the repository stays the single
 * way these rows are read and written.
 */
@Repository("campusDepartmentDao")
public class DepartmentDao implements IGenericDao<Long, Department> {

    private final DepartmentRepository repository;

    public DepartmentDao(DepartmentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Department create(Department entity) {
        return repository.save(entity);
    }

    @Override
    public Department update(Department entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Department entity) {
        repository.delete(entity);
    }

    @Override
    public Department findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public List<Department> findAll() {
        return repository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
