package com.smartcampus.campusIntellect.campus.repository;

import com.enttribe.core.generic.dao.IGenericDao;
import com.smartcampus.campusIntellect.campus.model.Program;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Adapts {@link ProgramRepository} to campus-core's generic DAO contract. */
@Repository("campusProgramDao")
public class ProgramDao implements IGenericDao<Long, Program> {

    private final ProgramRepository repository;

    public ProgramDao(ProgramRepository repository) {
        this.repository = repository;
    }

    @Override
    public Program create(Program entity) {
        return repository.save(entity);
    }

    @Override
    public Program update(Program entity) {
        return repository.save(entity);
    }

    @Override
    public void delete(Program entity) {
        repository.delete(entity);
    }

    @Override
    public Program findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public List<Program> findAll() {
        return repository.findAll();
    }

    @Override
    public void deleteById(Long id) {
        repository.deleteById(id);
    }
}
