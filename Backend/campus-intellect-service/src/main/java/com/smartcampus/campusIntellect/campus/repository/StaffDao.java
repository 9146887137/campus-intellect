package com.smartcampus.campusIntellect.campus.repository;

import com.enttribe.core.generic.dao.IGenericDao;
import com.smartcampus.campusIntellect.campus.model.Staff;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Adapts {@link StaffRepository} to the generic DAO contract campus-core's
 * {@code AbstractService} is written against.
 *
 * <p>Delegates rather than reaching persistence a second way, for the reason given on
 * {@code DepartmentDao}: one path in and out of these rows.
 */
@Repository("campusStaffDao")
public class StaffDao implements IGenericDao<Long, Staff> {

    private final StaffRepository repository;

    public StaffDao(StaffRepository repository) {
        this.repository = repository;
    }

    @Override
    public Staff create(Staff entity) {
        return repository.save(entity);
    }

    @Override
    public Staff update(Staff entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Staff entity) {
        repository.delete(entity);
    }

    @Override
    public Staff findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public List<Staff> findAll() {
        return repository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
