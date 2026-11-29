package com.smartcampus.campusIntellect.campus.repository;

import com.enttribe.core.generic.dao.IGenericDao;
import com.smartcampus.campusIntellect.campus.model.Course;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adapts {@link CourseRepository} to campus-core's generic DAO contract. */
@Repository("campusCourseDao")
public class CourseDao implements IGenericDao<Long, Course> {

    private final CourseRepository repository;

    public CourseDao(CourseRepository repository) {
        this.repository = repository;
    }

    @Override
    public Course create(Course entity) {
        return repository.save(entity);
    }

    @Override
    public Course update(Course entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Course entity) {
        repository.delete(entity);
    }

    @Override
    public Course findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public List<Course> findAll() {
        return repository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
