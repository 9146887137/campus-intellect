package com.smartcampus.campusIntellect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;

@Repository
@Transactional(readOnly = true)
public interface DepartmentRepository extends GenericRepository<Department>{
    
    @Query("select i.departmentCode from Department i where i.institution.institutionCode = :institutionCode")
    List<String> findAllDepartmentCodes(@Param("institutionCode") String institutionCode);

    @Query("SELECT d FROM Department d WHERE d.name = :name AND d.institution.id = :institutionId")
    Department findByNameAndInstitutionId(@Param("name") String name, @Param("institutionId") Long institutionId);

    
    @Query("SELECT d FROM Department d WHERE d.institution.id = :institutionId")
    List<Department> findDepartMentsByInstituteId(@Param("institutionId")Long instituteId);

    @Query("SELECT d FROM Department d WHERE d.uniqueId= :uniqueId")
    Department findByUniqueId(@Param("uniqueId") String uniqueId);

    @Query("SELECT d FROM Department d WHERE d.id = :id")
    java.util.Optional<Department> findByLongId(@Param("id") Long id);

    Department findByHod(Teacher teacher);

    @Query("SELECT d FROM Department d WHERE d.institution.id = :institutionId AND LOWER(d.name) = LOWER(:name)")
    List<Department> findAllByInstitutionIdAndName(@Param("institutionId") Long institutionId, @Param("name") String name);

    
    @Query("SELECT d.hod FROM Department d WHERE d.hod IS NOT NULL AND d.hod.status = com.smartcampus.campusIntellect.enums.TeacherStatus.ACTIVE AND d.institution.uniqueId = :uniqueId")
    List<Teacher> findActiveHodOfAllDepartments(@Param("uniqueId") String uniqueId);
}
