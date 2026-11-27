package com.smartcampus.campusIntellect.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.smartcampus.campusIntellect.dto.DepartmentResposneDto;
import com.smartcampus.campusIntellect.dto.InstitutionResponseDto;
import com.smartcampus.campusIntellect.dto.TeacherIdentityWrapper;
import com.smartcampus.campusIntellect.dto.TeacherResponseDto;
import com.smartcampus.campusIntellect.enums.TeacherType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.identity.service.IdentityService;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;
import com.smartcampus.campusIntellect.service.TeacherService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;


@Service
// @Slf4j
public class TeacherServiceImpl extends AbstractService<Long,Teacher> implements TeacherService{

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(TeacherServiceImpl.class);

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private IdentityService identityService;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    protected TeacherServiceImpl(GenericRepository<Teacher> genericRepository) {
        super(genericRepository, Teacher.class);
    }


    @Override
    public Object create(Teacher teacher,Boolean fromDept) {
       try {
        Institution institution = null;
        Department department = null;
        Department inputDepartment = teacher.getDepartment();
        
        // If department is provided with uniqueId, use it to get institution
        if (inputDepartment != null && inputDepartment.getUniqueId() != null && !inputDepartment.getUniqueId().isEmpty()) {
            String deptUniqueId = inputDepartment.getUniqueId();
            department = departmentRepository.findByUniqueId(deptUniqueId);
            if (department == null) {
                throw new BusinessException("Department not found with uniqueId: " + deptUniqueId);
            }
            institution = department.getInstitution();
            teacher.setDepartment(department);
            teacher.setInstitution(institution);
            isCheckHodExist(department, teacher);
        } else {
            // If no department or department without uniqueId, get institution directly
            if (teacher.getInstitution() == null || teacher.getInstitution().getId() == null) {
                throw new BusinessException("Institution must be provided");
            }
            
            institution = institutionRepository.findByLongId(teacher.getInstitution().getId())
                .orElseThrow(() -> new BusinessException("Institution not found with ID: " + teacher.getInstitution().getId()));
            teacher.setInstitution(institution);
            teacher.setDepartment(null); // No department assigned yet - will be assigned later
            department = null; // Ensure department is null for teacher identity generation
        }
        
        // Build teacher identity - use department name if available, otherwise use "UNASSIGNED"
        TeacherIdentityWrapper identityWrapper = new TeacherIdentityWrapper();
        String departmentName = (department != null) ? department.getName() : "UNASSIGNED";
        buildTeacherIdentityWrapper(
            identityWrapper,
            departmentName,
            institution.getName(),
            institution.getId(),
            institution.getInstitutionCode());
        teacher.setTeacherId(identityService.getTeacherIdentity(identityWrapper));
        teacher.setUniqueId(UUID.randomUUID().toString());
        Teacher savedTeacher = teacherRepository.save(teacher);
        
        if(fromDept){
            return savedTeacher;
        }
        return buildTeacherResponseDto(savedTeacher);
       } catch (Exception e) {
        log.error("Error creating teacher: {}", e.getMessage(), e);
        throw new BusinessException(e.getMessage());
       }
    }

    private TeacherResponseDto buildTeacherResponseDto(Teacher teacher){
        TeacherResponseDto dto=new TeacherResponseDto();
        dto.setId(teacher.getId());
        dto.setUniqueId(teacher.getUniqueId());
        dto.setTeacherId(teacher.getTeacherId());
        dto.setFirstName(teacher.getFirstName());
        dto.setLastName(teacher.getLastName());
        dto.setMiddleName(teacher.getMiddleName());
        dto.setEmail(teacher.getEmail());
        dto.setPhoneNumber(teacher.getPhoneNumber());
        dto.setDateOfBirth(teacher.getDateOfBirth());
        dto.setGender(teacher.getGender());
        dto.setAddress(teacher.getAddress());
        dto.setCity(teacher.getCity());
        dto.setState(teacher.getState());
        dto.setPincode(teacher.getPincode());
        dto.setStatus(teacher.getStatus());
        dto.setType(teacher.getType());
        dto.setQualification(teacher.getQualification());
        dto.setSpecialization(teacher.getSpecialization());
        dto.setExperience(teacher.getExperience());

        if (teacher.getInstitution() != null) {
            Institution inst = teacher.getInstitution();
            InstitutionResponseDto instDto = new InstitutionResponseDto();
            instDto.setId(inst.getId());
            instDto.setUniqueId(inst.getUniqueId());
            instDto.setName(inst.getName());
            instDto.setInstitutionCode(inst.getInstitutionCode());
            instDto.setType(inst.getType() != null ? inst.getType().name() : null);
            instDto.setAddress(inst.getAddress());
            instDto.setCity(inst.getCity());
            instDto.setState(inst.getState());
            instDto.setCountry(inst.getCountry());
            instDto.setPincode(inst.getPincode());
            instDto.setEmail(inst.getEmail());
            instDto.setPhoneNumber(inst.getPhoneNumber());
            instDto.setWebsite(inst.getWebsite());
            instDto.setPrincipalName(inst.getPrincipalName());
            instDto.setPrincipalEmail(inst.getPrincipalEmail());
            instDto.setPrincipalPhone(inst.getPrincipalPhone());
            instDto.setStatus(inst.getStatus() != null ? inst.getStatus().name() : null);
            instDto.setDescription(inst.getDescription());
            dto.setInstitutionDto(instDto);
        }
        if (teacher.getDepartment() != null) {
            Department dept = teacher.getDepartment();
            DepartmentResposneDto deptDto = new DepartmentResposneDto();
            deptDto.setId(dept.getId());
            deptDto.setUniqueId(dept.getUniqueId());
            deptDto.setName(dept.getName());
            deptDto.setDepartmentCode(dept.getDepartmentCode());
            deptDto.setDescription(dept.getDescription());
            dto.setCreator(teacher.getCreator());
            dto.setLastModifier(teacher.getLastModifier());
            dto.setCreatedTime(teacher.getCreatedTime());
            dto.setModifiedTime(teacher.getModifiedTime());
            dto.setDepartmentDto(deptDto);
        }
        return dto;
    }

    private void isCheckHodExist(Department department,Teacher teacher){
        Teacher hod=department.getHod();
        if(hod!=null){
            if(teacher.getType().equals(TeacherType.HOD)){
                throw new BusinessException("Hod of departmenet already exist please proceed with different role");
            }
        }   
    }

    private void buildTeacherIdentityWrapper(TeacherIdentityWrapper identityWrapper, String departmentName,
                                            String instituteName, Long instituteId,String instituteCode) {
        if (identityWrapper == null) {
            throw new IllegalArgumentException("TeacherIdentityWrapper must not be null");
        }
        identityWrapper.setDepartmentName(departmentName);
        identityWrapper.setInstituteName(instituteName);
        identityWrapper.setInstituteId(instituteId);
        identityWrapper.setInstituteCode(instituteCode);
    }


    @Override
    public List<Teacher> findAllByInstitutionId(Long institutionId) {
        if (institutionId == null) {
            throw new BusinessException("Institution id cannot be null");
        }

        List<Teacher> teachers;
        if (securityContextUtils.isTeacherOrHodWithDepartmentScope()) {
            Long deptId = securityContextUtils.getCurrentUserDepartmentId();
            if (deptId != null) {
                teachers = teacherRepository.findAllByInstitutionIdAndDepartmentId(institutionId, deptId);
            } else {
                teachers = List.of();
            }
        } else {
            teachers = teacherRepository.findAllByInstituteId(institutionId);
        }
        log.info("Teacher list:{}", teachers);
        if (teachers == null || teachers.isEmpty()) {
            return List.of();
        }
        return teachers;
    }

    @Override
    public List<Teacher> search(java.util.Map<String, Object> filter, String orderBy, int offset, int limit) {
        if (filter != null && filter.containsKey("institutionId")) {
            Object institutionIdObj = filter.remove("institutionId");
            Long institutionId;
            if (institutionIdObj instanceof Integer) {
                institutionId = ((Integer) institutionIdObj).longValue();
            } else if (institutionIdObj instanceof Long) {
                institutionId = (Long) institutionIdObj;
            } else {
                institutionId = Long.parseLong(institutionIdObj.toString());
            }

            Long departmentId = null;
            if (filter != null && filter.containsKey("departmentId")) {
                Object departmentIdObj = filter.remove("departmentId");
                if (departmentIdObj instanceof Integer) {
                    departmentId = ((Integer) departmentIdObj).longValue();
                } else if (departmentIdObj instanceof Long) {
                    departmentId = (Long) departmentIdObj;
                } else {
                    departmentId = Long.parseLong(departmentIdObj.toString());
                }
            }
            // Teacher/HOD (non-admin): enforce department scope
            if (departmentId == null && securityContextUtils.isTeacherOrHodWithDepartmentScope()) {
                departmentId = securityContextUtils.getCurrentUserDepartmentId();
            }
            if (departmentId != null) {
                return teacherRepository.findAllByInstitutionIdAndDepartmentId(institutionId, departmentId);
            }
            return teacherRepository.findAllByInstitutionId(institutionId);
        }
        return super.search(filter, orderBy, offset, limit);
    }
    
    @Override
    public List<Teacher> findAllByDepartmentId(Long departmentId) {
        if (departmentId == null) {
            throw new BusinessException("Department ID cannot be null");
        }
        Department department = departmentRepository.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + departmentId));
        return teacherRepository.findAllByInstitutionIdAndDepartmentId(
            department.getInstitution().getId(), departmentId);
    }

    @Override
    public List<Teacher> findAvailableForDepartmentAssignment(Long institutionId, Long departmentId) {
        if (institutionId == null) {
            throw new BusinessException("Institution ID cannot be null");
        }
        if (departmentId == null) {
            return teacherRepository.findUnassignedByInstitutionId(institutionId);
        }
        return teacherRepository.findAvailableForDepartmentAssignment(institutionId, departmentId);
    }
    
    @Override
    public Teacher assignTeacherToDepartment(Long teacherId, Long departmentId) {
        Teacher teacher = teacherRepository.findByLongId(teacherId)
            .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + teacherId));
        Department department = departmentRepository.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + departmentId));
        
        validateTeacherMappedWithDepartment(teacher, department);
        // Ensure teacher belongs to same institution
        if (!teacher.getInstitution().getId().equals(department.getInstitution().getId())) {
            throw new BusinessException("Teacher and Department must belong to the same institution");
        }
        
        teacher.setDepartment(department);
        return teacherRepository.save(teacher);
    }

    private void validateTeacherMappedWithDepartment(Teacher teacher, Department department){
        if(teacher.getDepartment() != null && !teacher.getDepartment().getId().equals(department.getId())){
            throw new BusinessException("Teacher is already mapped with another department");
        }
    }
    
    @Override
    public Teacher setHOD(Long teacherId, Long departmentId) {
        Teacher teacher = teacherRepository.findByLongId(teacherId)
            .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + teacherId));
        Department department = departmentRepository.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + departmentId));
        
        if (!teacher.getInstitution().getId().equals(department.getInstitution().getId())) {
            throw new BusinessException("Teacher and Department must belong to the same institution");
        }
        
        if (teacher.getDepartment() == null || !teacher.getDepartment().getId().equals(departmentId)) {
            teacher.setDepartment(department);
        }
        
        // Check if department already has an HOD
        if (department.getHod() != null && !department.getHod().getId().equals(teacherId)) {
            throw new BusinessException("Department already has an HOD. Only one HOD is allowed per department.");
        }
        
        department.setHod(teacher);
        departmentRepository.save(department);
        teacher.setType(TeacherType.HOD);
        return teacherRepository.save(teacher);
    }

    @Override
    public void unassignTeacherFromDepartment(Long departmentId,List<Teacher> teachers) {
        if(teachers == null || teachers.isEmpty()){
            throw new BusinessException("Teachers list cannot be null or empty");
        }
        teachers.forEach(teacher -> {
            teacher.setDepartment(null);
        });
        teacherRepository.saveAll(teachers);
    }

}
