package com.smartcampus.campusIntellect.repository;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.jpa.repository.Query;

import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;
import org.springframework.data.repository.query.Param;


import java.util.List;

@Repository
@Transactional(readOnly = true)
public interface InstitutionRepository extends GenericRepository<Institution>{

    @Query("select i.institutionCode from Institution i")
    List<String> findAllInstitutionCodes();

    @Query("SELECT i FROM Institution i WHERE i.uniqueId = :uniqueId")
    Institution findByUniqueId(@Param("uniqueId") String uniqueId);

    @Query("SELECT i FROM Institution i WHERE i.id = :id")
    java.util.Optional<Institution> findByLongId(@Param("id") Long id);

    Institution findByInstitutionCode(String InstitutionCode);
}
