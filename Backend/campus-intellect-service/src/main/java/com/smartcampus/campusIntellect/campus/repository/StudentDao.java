package com.smartcampus.campusIntellect.campus.repository;

import com.enttribe.core.generic.dao.IGenericDao;
import com.smartcampus.campusIntellect.campus.model.Student;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adapts {@link StudentRepository} to campus-core's generic DAO contract. */
@Repository("campusStudentDao")
public class StudentDao implements IGenericDao<Long, Student> {

    private final StudentRepository repository;

    public StudentDao(StudentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Student create(Student entity) {
        return repository.save(entity);
    }

    @Override
    public Student update(Student entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Student entity) {
        repository.delete(entity);
    }

    @Override
    public Student findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public List<Student> findAll() {
        return repository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
