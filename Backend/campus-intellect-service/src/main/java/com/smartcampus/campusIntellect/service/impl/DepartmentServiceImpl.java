package com.smartcampus.campusIntellect.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.smartcampus.campusIntellect.dto.DepartmentIdentityWrapper;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.generic.service.impl.AbstractService;
import com.smartcampus.campusIntellect.identity.service.IdentityService;
import com.smartcampus.campusIntellect.model.Department;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.ClassInfo;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.generic.GenericRepository;
import com.smartcampus.campusIntellect.service.DepartmentService;
import com.smartcampus.campusIntellect.service.TeacherService;
import com.smartcampus.campusIntellect.dto.DepartmentUpdateWrapper;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;
import com.smartcampus.campusIntellect.dto.CreateDepartmentRequestDto;
import com.smartcampus.campusIntellect.dto.ClassInfoRequestDto;
import com.smartcampus.campusIntellect.enums.TeacherStatus;
import com.smartcampus.campusIntellect.enums.TeacherType;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;


@Service
// @Slf4j
public class DepartmentServiceImpl extends AbstractService<Integer, Department> implements DepartmentService {

    private final static String INSIDE_CLASS_METHOD = "Inside @class DepartmentServiceImpl @method:{}";
    private final static String FAILURE_JSON="failure";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DepartmentServiceImpl.class);


    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private IdentityService identityService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private ClassInfoRepository classInfoRepository;

     @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    public DepartmentServiceImpl(GenericRepository<Department> genericRepository) {
        super(genericRepository, Department.class);
    }

    @Override
    public Department create(Department department) {
        try {
            log.info(INSIDE_CLASS_METHOD, "create department:{}",department);
            Institution inputInstitution = department.getInstitution();
            log.info("institute:{}",inputInstitution);
            Institution institution = null;
            
            if (inputInstitution != null && inputInstitution.getUniqueId() != null) {
                institution = institutionRepository.findByUniqueId(inputInstitution.getUniqueId());
            } else if (inputInstitution != null && inputInstitution.getInstitutionCode() != null) {
                institution = institutionRepository.findByInstitutionCode(inputInstitution.getInstitutionCode());
            } else if (inputInstitution != null && inputInstitution.getId() != null) {
                // Fetch by ID if only ID is provided
                institution = institutionRepository.findByLongId(inputInstitution.getId())
                    .orElseThrow(() -> new BusinessException("Institution not found with ID: " + inputInstitution.getId()));
            }
            log.debug("Inside @create institution:{}",institution);
            if(institution==null){
                throw new BusinessException("Institute not found");
            }
            department.setInstitution(institution);
            department.setUniqueId(UUID.randomUUID().toString());
            
            // Department code should be provided from UI (generated via generateDepartmentCode API)
            // Only generate if not provided - but ensure institution is set first
            if (department.getDepartmentCode() == null || department.getDepartmentCode().trim().isEmpty()) {
                DepartmentIdentityWrapper wrapper = new DepartmentIdentityWrapper();
                // Now institution is fetched and set, so we can safely build the wrapper
                wrapper.setInstituteCode(institution.getInstitutionCode());
                wrapper.setDepartmentName(department.getName());
                String departmentCode = identityService.getDepartmentIdentity(wrapper);
                department.setDepartmentCode(departmentCode);
            }
            
            Teacher teacher=department.getHod();
            log.info("Inside @create department:{},hod:{}",department,department.getHod());
            department.setHod(null);
            Department dbDepartment = departmentRepository.saveAndFlush(department);
            log.debug("Department created successfully..!:{}",dbDepartment);
            teacher.setDepartment(dbDepartment);
            teacher =(Teacher)teacherService.create(teacher,Boolean.TRUE);
            
            dbDepartment.setHod(teacher);
            log.info("Department created successfully");
            return departmentRepository.save(dbDepartment);
        } catch (Exception e) {
            log.error("Error during the create Department", e.getMessage());
            throw new BusinessException(e.getMessage());
        }
    }

    private void buildDepartmentIdentityWrapper(Department department, DepartmentIdentityWrapper wrapper) {
        if (department.getInstitution() != null) {
            wrapper.setInstituteCode(department.getInstitution().getInstitutionCode());
        }
        wrapper.setDepartmentName(department.getName());
    }

    @Override
    public String importDepartments(MultipartFile file, String uniqueId) {
        log.info(INSIDE_CLASS_METHOD, "importDepartments");

        Institution institution = institutionRepository.findByUniqueId(uniqueId);
        if (institution == null) {
            throw new BusinessException("No institute found with uniqueId: " + uniqueId);
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException("File is empty or null");
        }
        if (!isValidExcelFile(file)) {
            throw new BusinessException("Invalid file format. Please upload an Excel (.xlsx) file");
        }

        try (InputStream inputStream = file.getInputStream();
            Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new BusinessException("No sheet found in the Excel file");
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                throw new BusinessException("Excel file has no header row");
            }

            Map<String, Integer> headerMap = new HashMap<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                String header = getCellValueAsString(headerRow.getCell(c));
                if (header != null) {
                    headerMap.put(header.trim().toLowerCase(), c);
                }
            }

            int successCount = 0;
            int errorCount = 0;
            List<String> errors = new ArrayList<>();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                try {
                    Department department = parseDepartmentFromRow(row, headerMap, institution);
                    if (isDepartMentAlreadyExist(department.getName(), institution.getId())) {
                        errorCount++;
                        errors.add("Row " + (i + 1) + ": Department already exists: " + department.getName());
                        continue;
                    }

                    // Save department
                    Department savedDept = super.create(department);
                    successCount++;
                    log.info("Created department: {}", savedDept.getName());

                } catch (Exception e) {
                    errorCount++;
                    String msg = "Row " + (i + 1) + ": " + e.getMessage();
                    errors.add(msg);
                    log.error(msg);
                }
            }

            if (!errors.isEmpty()) {
                errors.forEach(err -> log.error("Import error: {}", err));
            }

            return "Successfully created " + successCount + " departments. " + errorCount + " records failed.";

        } catch (IOException e) {
            log.error("Error reading Excel file: {}", e.getMessage());
            throw new BusinessException("Error reading Excel file: " + e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error during import: {}", e.getMessage());
            throw new BusinessException("Unexpected error: " + e.getMessage());
        }
    }

    private boolean isValidExcelFile(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        return fileName != null && (fileName.endsWith(".xlsx") || fileName.endsWith(".xls"));
    }

    public Integer getColIdx(String field, Map<String, Integer> headerMap, Map<String, List<String>> fieldHeaders) {
        List<String> possibleHeaders = fieldHeaders.get(field);
        if (possibleHeaders != null) {
            for (String possibleHeader : possibleHeaders) {
                Integer idx = headerMap.get(possibleHeader.toLowerCase());
                if (idx != null) return idx;
            }
        }
        return null;
    }

    private Boolean isDepartMentAlreadyExist(String name, Long instituteId) {
        try {
            Department department = departmentRepository.findByNameAndInstitutionId(name, instituteId);
            return department != null;
        } catch (Exception e) {
            return true;
        }
    }


    private Department parseDepartmentFromRow(Row row, Map<String, Integer> headerMap, Institution institution) {
        try {
            // Correcting lambda usage for row/field lookups -- use a local helper function.
            java.util.function.Function<String, String> get = (key) -> {
                Integer idx = headerMap.get(key.toLowerCase());
                return idx != null ? getCellValueAsString(row.getCell(idx)) : null;
            };

            Department department = new Department();
            department.setUniqueId(UUID.randomUUID().toString());
            department.setInstitution(institution);

            // Department details
            String deptName = get.apply("department name");
            if (deptName == null || deptName.trim().isEmpty())
                throw new BusinessException("Department Name is required");

            department.setName(deptName.trim());
            department.setDescription(java.util.Optional.ofNullable(get.apply("department description")).orElse(""));

            // Generate department code
            DepartmentIdentityWrapper wrapper = new DepartmentIdentityWrapper();
            wrapper.setInstituteCode(institution.getInstitutionCode());
            wrapper.setDepartmentName(deptName);
            String deptCode = get.apply("department code");
            department.setDepartmentCode(deptCode);

            // HOD details
            String hodTeacherCode = get.apply("hod teacher id");
            String hodName = get.apply("hod name");
            String hodEmail = get.apply("hod email");
            String hodPhone = get.apply("hod phone");
            String hodGender = get.apply("hod gender");
            String hodDOB = get.apply("hod dob");
            String hodType = get.apply("hod type");
            String hodStatus = get.apply("hod status");
            String hodQualification = get.apply("hod qualification");
            String hodSpecialization = get.apply("hod specialization");
            String hodExperience = get.apply("hod experience");
            String hodAddress = get.apply("hod address");
            String hodCity = get.apply("hod city");
            String hodState = get.apply("hod state");
            String hodPincode = get.apply("hod pincode");

            if (hodName != null && !hodName.trim().isEmpty()) {
                Teacher hod = new Teacher();
                hod.setUniqueId(UUID.randomUUID().toString());
                hod.setInstitution(institution);
                hod.setDepartment(department);

                // Split full name
                String[] nameParts = hodName.trim().split(" ", 2);
                hod.setFirstName(nameParts[0]);
                hod.setLastName(nameParts.length > 1 ? nameParts[1] : "");

                hod.setEmail(hodEmail);
                hod.setPhoneNumber(Long.valueOf(hodPhone));
                hod.setAddress(hodAddress);
                hod.setCity(hodCity);
                hod.setState(hodState);
                hod.setPincode(hodPincode);
                hod.setQualification(hodQualification);
                hod.setSpecialization(hodSpecialization);
                hod.setExperience(hodExperience);

                if (hodGender != null)
                    hod.setGender(com.smartcampus.campusIntellect.enums.Gender.valueOf(hodGender.toUpperCase()));
                if (hodStatus != null)
                    hod.setStatus(com.smartcampus.campusIntellect.enums.TeacherStatus.valueOf(hodStatus.toUpperCase()));
                if (hodType != null)
                    hod.setType(com.smartcampus.campusIntellect.enums.TeacherType.valueOf(hodType.toUpperCase()));
                if (hodDOB != null)
                    hod.setDateOfBirth(java.time.LocalDate.parse(hodDOB));

                // Generate Teacher ID
                // (If logic was here, add if needed)
                hod.setTeacherId(hodTeacherCode);

                department.setHod(hod);
            }

            return department;

        } catch (Exception e) {
            throw new BusinessException("Error parsing department/teacher data: " + e.getMessage());
        }
    }


    private String getCellValueAsString(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC:
                if (org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toLocalDate().toString();
                } else {
                    double d = cell.getNumericCellValue();
                    return d == (long) d ? String.valueOf((long) d) : String.valueOf(d);
                }
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try { return cell.getStringCellValue(); }
                catch (Exception e) { return String.valueOf(cell.getNumericCellValue()); }
            default: return null;
        }
    }

    @Override
    public byte[] exportDepartment(String uniqueId) {
        log.info(INSIDE_CLASS_METHOD, "exportDepartment");
        ByteArrayOutputStream outputStream = null;
        Workbook workbook = null;
        try {
            Institution institution = institutionRepository.findByUniqueId(uniqueId);
            if (institution == null) {
                throw new BusinessException("No Institute exist with uniqueId:" + uniqueId);
            }
            List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institution.getId());
            if (departments == null || departments.isEmpty()) {
                throw new BusinessException("No departments found for the given institute uniqueId: " + uniqueId);
            }
            log.debug("Departments:{} associated with institute id:{}", departments, institution.getId());

            outputStream = new ByteArrayOutputStream();
            workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("Departments");

            Row headerRow = sheet.createRow(0);
            // Headers including all Department and HoD details
            String[] headers = {
                "Department Name",
                "Department Description",
                "Institution Code",
                "Department Code",
                "HoD Name",
                "HoD Email",
                "HoD Phone",
                "HoD Teacher Id",
                "HoD Gender",
                "HoD DOB",
                "HoD Type",
                "HoD Status",
                "HoD Qualification",
                "HoD Specialization",
                "HoD Experience",
                "HoD Address",
                "HoD City",
                "HoD State",
                "HoD Pincode"
            };
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }
            log.debug("header row:{}", headerRow);

            int rowNum = 1;
            for (Department department : departments) {
                Row row = sheet.createRow(rowNum++);
                // Department fields
                row.createCell(0).setCellValue(department.getName() != null ? department.getName() : "");
                row.createCell(1).setCellValue(department.getDescription() != null ? department.getDescription() : "");
                row.createCell(2).setCellValue(
                    department.getInstitution() != null && department.getInstitution().getInstitutionCode() != null
                        ? department.getInstitution().getInstitutionCode() : ""
                );
                row.createCell(3).setCellValue(department.getDepartmentCode() != null ? department.getDepartmentCode() : "");

                // HoD fields: Teacher object can be null
                Teacher hod = department.getHod();
                row.createCell(4).setCellValue(hod != null && hod.getFirstName() != null ? hod.getFirstName() + (hod.getLastName() != null ? " " + hod.getLastName() : "") : "");
                row.createCell(5).setCellValue(hod != null && hod.getEmail() != null ? hod.getEmail() : "");
                row.createCell(6).setCellValue(hod != null && hod.getPhoneNumber() != null ? String.valueOf(hod.getPhoneNumber()) : "");
                row.createCell(7).setCellValue(hod != null && hod.getTeacherId() != null ? hod.getTeacherId() : "");
                row.createCell(8).setCellValue(hod != null && hod.getGender() != null ? hod.getGender().toString() : "");
                row.createCell(9).setCellValue(hod != null && hod.getDateOfBirth() != null ? hod.getDateOfBirth().toString() : "");
                row.createCell(10).setCellValue(hod != null && hod.getType() != null ? hod.getType().toString() : "");
                row.createCell(11).setCellValue(hod != null && hod.getStatus() != null ? hod.getStatus().toString() : "");
                row.createCell(12).setCellValue(hod != null && hod.getQualification() != null ? hod.getQualification() : "");
                row.createCell(13).setCellValue(hod != null && hod.getSpecialization() != null ? hod.getSpecialization() : "");
                row.createCell(14).setCellValue(hod != null && hod.getExperience() != null ? hod.getExperience() : "");
                row.createCell(15).setCellValue(hod != null && hod.getAddress() != null ? hod.getAddress() : "");
                row.createCell(16).setCellValue(hod != null && hod.getCity() != null ? hod.getCity() : "");
                row.createCell(17).setCellValue(hod != null && hod.getState() != null ? hod.getState() : "");
                row.createCell(18).setCellValue(hod != null && hod.getPincode() != null ? hod.getPincode() : "");
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(outputStream);
            log.info("Exported department data successfully.");

            // Return the byte array 
            byte[] bytes = outputStream.toByteArray();
            return bytes;
        } catch (Exception e) {
            log.error("Error during export the departments by uniqueId:{} : {}", uniqueId, e.getMessage(), e);
            throw new BusinessException("failed to export Departments Error:" + e.getMessage());
        } finally {
            if (workbook != null) {
                try {
                    workbook.close();
                } catch (Exception ex) {
                    log.warn("Exception while closing workbook: {}", ex.getMessage(), ex);
                }
            }
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (Exception ex) {
                    log.warn("Exception while closing outputStream: {}", ex.getMessage(), ex);
                }
            }
        }
    }

    @Override
    public List<Department> findAllByInstitutionId(Long institutionId) {
        List<Department> departments = departmentRepository.findDepartMentsByInstituteId(institutionId);
        for (Department dept : departments) {
            entityManager.detach(dept);
            if (dept.getInstitution() != null) {
                entityManager.detach(dept.getInstitution());
            }
        }
        return departments;
    }

    @Override
    public List<Department> findAllDepartmentsByInstitute(String uniqueId) {
       try {
        Institution institution=institutionRepository.findByUniqueId(uniqueId);
        if(institution==null){
            throw new BusinessException("No Institution found with given uniqueId:"+uniqueId);
        }
        List<Department> departments=institution.getDepartments();
        log.debug("Deapartments list:{}",departments);
        return (departments!=null&&!departments.isEmpty())?departments:new ArrayList<>();
       } catch (Exception e) {
        log.error("Error during finding the departmnets by uniqueID:{}",uniqueId);
        throw new BusinessException("failed to find the departments Error:"+e.getMessage());
       }
    }

    @Override
    public Department findByUniqueId(String uniqueId) {
        try {
            Department department = departmentRepository.findByUniqueId(uniqueId);
            if (department == null) {
                throw new BusinessException("No Department found with given uniqueId: " + uniqueId);
            }
            return department;
        } catch (Exception e) {
            log.error("Error during finding department by uniqueId:{}", uniqueId, e);
            throw new BusinessException("Failed to find the department. Error: " + e.getMessage());
        }
    }

    @Override
    public java.util.Optional<Department> findByLongId(Long id) {
        return departmentRepository.findByLongId(id);
    }

    @Transactional
    public Department update(DepartmentUpdateWrapper wrapper){
      try {
        log.info(INSIDE_CLASS_METHOD,"update");
        Department department=wrapper.getDepartment();
        Department dbDepartment = departmentRepository.findByUniqueId(department.getUniqueId());
        if (dbDepartment == null) {
            throw new BusinessException("Department not found");
        }
        // HOD (non-admin) can only update their own department
        if (securityContextUtils.isTeacherOrHodWithDepartmentScope()) {
            Long userDeptId = securityContextUtils.getCurrentUserDepartmentId();
            if (userDeptId == null || dbDepartment.getId().longValue() != userDeptId) {
                throw new BusinessException("You can only edit your own department");
            }
        }
        updateDepartmentData(dbDepartment, department);

        if(department.getHod()!=null){
            Teacher oldHod = dbDepartment.getHod();
            Teacher newHod = wrapper.getNewHod();
            if(!oldHod.getId().equals(newHod.getId())){ 
                Integer oldHodId = (int) (long) oldHod.getId();
                Optional<Teacher> teacherHod = teacherRepository.findById(oldHodId);
                
                validateTeacherExist(teacherHod);
                Teacher dbTeacherHod=teacherHod.get();
                Teacher wrapperTeacher=department.getHod();
                updateOldHodStatusAndType(wrapperTeacher, dbTeacherHod);
                teacherRepository.save(dbTeacherHod);

                setNullHod(dbTeacherHod);

                Integer newHodId = (int) (long) newHod.getId();
                Optional<Teacher> teacher = teacherRepository.findById(newHodId);
                validateTeacherExist(teacher);
                newHod=teacher.get();
                if(!newHod.getStatus().equals(TeacherStatus.ACTIVE)){
                    throw new BusinessException("New HOD is Not ACTIVE Teacher");
                }
                newHod.setType(TeacherType.HOD);
                Instant mofifiedDate = Instant.now();
                newHod.setModifiedTime(Date.from(mofifiedDate));
                teacherRepository.save(newHod);

                dbDepartment.setHod(newHod);
                dbDepartment.setModifiedTime(Date.from(mofifiedDate));
                return super.update(dbDepartment);
            }
        }
        return super.update(dbDepartment);
      } catch (Exception e) {
        e.printStackTrace();
        throw new BusinessException(" failed to update Department");
      }
    }

    private void validateTeacherExist(Optional<Teacher> teacher){
        log.info(INSIDE_CLASS_METHOD,"validateTeacherExist");
        if(!teacher.isPresent()){
            throw new BusinessException("No Teacher found with given Teacher Id");
        }
    }

    private void updateOldHodStatusAndType(Teacher oldHod,Teacher dbHod){
        log.info(INSIDE_CLASS_METHOD,"updateOldHodStatusAndType");
        dbHod.setStatus(oldHod.getStatus());
        if(oldHod.getType()!=null){
            dbHod.setType(oldHod.getType());
        }
        Instant mofifiedDate = Instant.now();
        dbHod.setModifiedTime(Date.from(mofifiedDate));
    }

    private void updateDepartmentData(Department oldDepartment,Department newDepartment){
        oldDepartment.setName(newDepartment.getName());
        oldDepartment.setDescription(newDepartment.getDescription());
    }

    private void setNullHod(Teacher dbTeacherHod){
        Department oldDept = departmentRepository.findByHod(dbTeacherHod);
        if (oldDept != null) {
            oldDept.setHod(null);
            departmentRepository.save(oldDept);
        }
    }
    
    @Override
    @Transactional
    public Department assignTeachersToDepartment(Long departmentId, java.util.List<Long> teacherIds, Long hodId) {
        Department department = departmentRepository.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + departmentId));
        
        Long institutionId = department.getInstitution().getId();
        for (Long teacherId : teacherIds) {
            Teacher teacher = teacherRepository.findByLongId(teacherId)
                .orElseThrow(() -> new BusinessException("Teacher not found with ID: " + teacherId));
            
            if (!teacher.getInstitution().getId().equals(institutionId)) {
                throw new BusinessException("Teacher with ID " + teacherId + " does not belong to the same institution");
            }
            
            entityManager.createNativeQuery("UPDATE TEACHER SET DEPARTMENT_FK = :departmentId WHERE ID = :teacherId")
                .setParameter("departmentId", departmentId)
                .setParameter("teacherId", teacherId)
                .executeUpdate();
        }
        if (hodId != null) {
            if (!teacherIds.contains(hodId)) {
                throw new BusinessException("HOD must be one of the assigned teachers");
            }
            // Demote all existing HODs in this department to PROFESSOR (only one HOD per department)
            entityManager.createNativeQuery(
                "UPDATE TEACHER SET TYPE = 'PROFESSOR' WHERE DEPARTMENT_FK = :departmentId AND TYPE = 'HOD'")
                .setParameter("departmentId", departmentId)
                .executeUpdate();
            // Set the new HOD
            entityManager.createNativeQuery("UPDATE TEACHER SET TYPE = :hodType WHERE ID = :hodId")
                .setParameter("hodType", TeacherType.HOD.name())
                .setParameter("hodId", hodId)
                .executeUpdate();
            entityManager.createNativeQuery("UPDATE DEPARTMENT SET HEAD_OF_DEPARTMENT_FK = :hodId WHERE ID = :departmentId")
                .setParameter("hodId", hodId)
                .setParameter("departmentId", departmentId)
                .executeUpdate();
        }
        return departmentRepository.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found after update"));
    }
    
    @Override
    public List<Teacher> getDepartmentTeachers(Long departmentId) {
        Department department = departmentRepository.findByLongId(departmentId)
            .orElseThrow(() -> new BusinessException("Department not found with ID: " + departmentId));
        return teacherRepository.findAllByInstitutionIdAndDepartmentId(
            department.getInstitution().getId(), departmentId);
    }
    
    @Override
    public String generateDepartmentCode(String departmentName, Long institutionId) {
        log.info(INSIDE_CLASS_METHOD, "generateDepartmentCode");
        try {
            // Get institution
            Institution institution = institutionRepository.findByLongId(institutionId)
                .orElseThrow(() -> new BusinessException("Institution not found with ID: " + institutionId));
            
            // Build department identity wrapper
            DepartmentIdentityWrapper wrapper = new DepartmentIdentityWrapper();
            wrapper.setInstituteCode(institution.getInstitutionCode());
            wrapper.setDepartmentName(departmentName);
            
            // Generate department code using identity service
            String departmentCode = identityService.getDepartmentIdentity(wrapper);
            log.info("Generated department code: {} for department: {}", departmentCode, departmentName);
            return departmentCode;
        } catch (Exception e) {
            log.error("Error generating department code: {}", e.getMessage(), e);
            throw new BusinessException("Failed to generate department code: " + e.getMessage());
        }
    }
    
    @Override
    @Transactional
    public Department createWithDetails(CreateDepartmentRequestDto request) {
        log.info(INSIDE_CLASS_METHOD, "createWithDetails");
        try {
            // Step 1: Validate and fetch institution
            Institution institution = validateAndGetInstitution(request.getInstitutionId());
            
            // Step 2: Create the department
            List<Department> departments=departmentRepository.findAllByInstitutionIdAndName(institution.getId(), request.getName());
            if(departments!=null && !departments.isEmpty()){
                throw new BusinessException("Department  with name:"+request.getName()+" already exists");
            }
            Department savedDepartment = createDepartment(request, institution);
            log.info("Department created with ID: {}", savedDepartment.getId());
            
            // Step 3: Assign teachers to department
            if (request.getTeacherIds() != null && !request.getTeacherIds().isEmpty()) {
                assignTeachersToDepartment(savedDepartment, request.getTeacherIds(), request.getHodId(), institution);
                // Refresh department after teacher assignment
                savedDepartment = departmentRepository.findByLongId(savedDepartment.getId())
                    .orElse(savedDepartment);
            }
            
            // Step 4: Create classes
            if (request.getClasses() != null && !request.getClasses().isEmpty()) {
                createClassesForDepartment(savedDepartment, request.getClasses(), request.getTeacherIds(), institution);
            }
            
            // Return department (avoid refresh to prevent circular dependency issues)
            return savedDepartment;
                
        } catch (Exception e) {
            log.error("Error creating department with details: {}", e.getMessage(), e);
            throw new BusinessException("Failed to create department with details: " + e.getMessage());
        }
    }
    
    /**
     * Validates and fetches the institution
     */
    private Institution validateAndGetInstitution(Long institutionId) {
        if (institutionId == null) {
            throw new BusinessException("Institution ID is required");
        }
        return institutionRepository.findByLongId(institutionId)
            .orElseThrow(() -> new BusinessException("Institution not found with ID: " + institutionId));
    }
    
    /**
     * Creates a new department
     */
    private Department createDepartment(CreateDepartmentRequestDto request, Institution institution) {
        Department department = new Department();
        department.setName(request.getName());
        department.setDepartmentCode(request.getDepartmentCode());
        department.setDescription(request.getDescription());
        department.setInstitution(institution);
        department.setUniqueId(UUID.randomUUID().toString());
        
        return departmentRepository.saveAndFlush(department);
    }
    
    private void assignTeachersToDepartment(Department department, List<Long> teacherIds, Long hodId, Institution institution) {
        log.info("Assigning {} teachers to department", teacherIds.size());
        
        for (Long teacherId : teacherIds) {
            Long teacherInstitutionId = getTeacherInstitutionId(teacherId);
            if (teacherInstitutionId == null) {
                throw new BusinessException("Teacher not found with ID: " + teacherId);
            }
            if (!teacherInstitutionId.equals(institution.getId())) {
                throw new BusinessException("Teacher with ID " + teacherId + " does not belong to the same institution");
            }
            
            String nativeQuery = "UPDATE TEACHER SET DEPARTMENT_FK = :departmentId WHERE ID = :teacherId";
            int updated = entityManager.createNativeQuery(nativeQuery)
                .setParameter("departmentId", department.getId())
                .setParameter("teacherId", teacherId)
                .executeUpdate();
            
            if (updated == 0) {
                throw new BusinessException("Failed to assign teacher with ID: " + teacherId);
            }
        }
        
        if (hodId != null) {
            if (!teacherIds.contains(hodId)) {
                throw new BusinessException("HOD must be one of the assigned teachers");
            }
            // Demote all existing HODs in this department to PROFESSOR (only one HOD per department)
            entityManager.createNativeQuery(
                "UPDATE TEACHER SET TYPE = 'PROFESSOR' WHERE DEPARTMENT_FK = :departmentId AND TYPE = 'HOD'")
                .setParameter("departmentId", department.getId())
                .executeUpdate();
            // Set the new HOD
            entityManager.createNativeQuery("UPDATE TEACHER SET TYPE = :hodType WHERE ID = :hodId")
                .setParameter("hodType", TeacherType.HOD.name())
                .setParameter("hodId", hodId)
                .executeUpdate();
            entityManager.createNativeQuery("UPDATE DEPARTMENT SET HEAD_OF_DEPARTMENT_FK = :hodId WHERE ID = :departmentId")
                .setParameter("hodId", hodId)
                .setParameter("departmentId", department.getId())
                .executeUpdate();
        }
        
        entityManager.flush();
        entityManager.clear();
        log.info("Teachers assigned successfully");
    }
    
    /**
     * Creates classes for the department
     */
    private void createClassesForDepartment(Department department, List<ClassInfoRequestDto> classRequests, 
                                           List<Long> assignedTeacherIds, Institution institution) {
        log.info("Creating {} classes for department", classRequests.size());
        
        for (ClassInfoRequestDto classRequest : classRequests) {
            ClassInfo classInfo = buildClassInfo(classRequest, department, institution);
            
            // Assign class teacher if provided
            if (classRequest.getClassTeacherId() != null) {
                Teacher classTeacher = validateAndAssignClassTeacher(
                    classRequest.getClassTeacherId(), 
                    department, 
                    institution, 
                    assignedTeacherIds
                );
                
                // Check if teacher is already assigned as class teacher to another class
                List<ClassInfo> existingClasses = classInfoRepository.findAllByClassTeacherId(classRequest.getClassTeacherId());
                if (!existingClasses.isEmpty()) {
                    throw new BusinessException("Teacher " + classTeacher.getFirstName() + " " + classTeacher.getLastName() + 
                        " is already assigned as class teacher to another class. A teacher can only be class teacher of one class at a time.");
                }
                
                classInfo.setClassTeacher(classTeacher);
            }
            
            // Save class
            classInfoRepository.save(classInfo);
            log.info("Class created: {} - Section {}", classRequest.getClassName(), classRequest.getSection());
        }
    }
    
    /**
     * Builds a ClassInfo entity from the request DTO
     */
    private ClassInfo buildClassInfo(ClassInfoRequestDto classRequest, Department department, Institution institution) {
        ClassInfo classInfo = new ClassInfo();
        classInfo.setInstitution(institution);
        classInfo.setDepartment(department);
        classInfo.setClassName(classRequest.getClassName());
        classInfo.setAcademicYear(classRequest.getAcademicYear());
        classInfo.setSection(classRequest.getSection());
        classInfo.setClassType(classRequest.getClassType());
        classInfo.setDescription(classRequest.getDescription());
        classInfo.setMaxStudents(classRequest.getMaxStudents());
        classInfo.setUniqueId(UUID.randomUUID().toString());
        return classInfo;
    }
    
    private Teacher validateAndAssignClassTeacher(Long classTeacherId, Department department, 
                                                  Institution institution, List<Long> assignedTeacherIds) {
        boolean isAssignedInTransaction = assignedTeacherIds != null && 
                                         assignedTeacherIds.contains(classTeacherId);
        
        if (isAssignedInTransaction) {
            Teacher classTeacher = teacherRepository.findByLongId(classTeacherId)
                .orElseThrow(() -> new BusinessException("Class teacher not found with ID: " + classTeacherId));
            
            Long teacherInstitutionId = getTeacherInstitutionId(classTeacherId);
            if (!teacherInstitutionId.equals(institution.getId())) {
                throw new BusinessException("Class teacher must belong to the same institution");
            }
            
            return classTeacher;
        }
        
        Long teacherInstitutionId = getTeacherInstitutionId(classTeacherId);
        if (!teacherInstitutionId.equals(institution.getId())) {
            throw new BusinessException("Class teacher must belong to the same institution");
        }
        
        Long teacherDepartmentId = getTeacherDepartmentId(classTeacherId);
        if (teacherDepartmentId == null || !teacherDepartmentId.equals(department.getId())) {
            throw new BusinessException("Class teacher must belong to the same department. Please assign teacher to department first.");
        }
        
        Teacher classTeacher = teacherRepository.findByLongId(classTeacherId)
            .orElseThrow(() -> new BusinessException("Class teacher not found with ID: " + classTeacherId));
        
        return classTeacher;
    }
    
    private Long getTeacherInstitutionId(Long teacherId) {
        String query = "SELECT t.institution.id FROM Teacher t WHERE t.id = :teacherId";
        return entityManager.createQuery(query, Long.class)
            .setParameter("teacherId", teacherId)
            .getSingleResult();
    }
    
    private Long getTeacherDepartmentId(Long teacherId) {
        String query = "SELECT t.department.id FROM Teacher t WHERE t.id = :teacherId";
        List<Long> results = entityManager.createQuery(query, Long.class)
            .setParameter("teacherId", teacherId)
            .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }
    
    @Override
    @Transactional
    public void deleteDepartmentByUniqueId(String uniqueId) {
        if (uniqueId == null || uniqueId.trim().isEmpty()) {
            throw new BusinessException("Department unique ID cannot be null or empty");
        }

        Department department = departmentRepository.findByUniqueId(uniqueId);
        if (department == null) {
            throw new BusinessException("Department not found with unique ID: " + uniqueId);
        }

        // Unassign teachers efficiently (avoid loading entire object graphs)
        List<Long> teacherIds = department.getTeachers().stream().map(Teacher::getId).toList();
        if (teacherIds != null && !teacherIds.isEmpty()) {
            // Use a bulk update JPQL to minimize memory and avoid n+1 problem/stack overflow:
            entityManager.createQuery("UPDATE Teacher t SET t.department = NULL WHERE t.id IN :teacherIds")
                    .setParameter("teacherIds", teacherIds)
                    .executeUpdate();
        }

        // Unassign classes efficiently
        List<Long> classInfoIds = department.getClasses().stream().map(ClassInfo::getId).toList();
        if (classInfoIds != null && !classInfoIds.isEmpty()) {
            entityManager.createQuery("UPDATE ClassInfo c SET c.department = NULL WHERE c.id IN :classInfoIds")
                    .setParameter("classInfoIds", classInfoIds)
                    .executeUpdate();
        }

        log.info("Unassigned teachers and classes");

        // Remove department references
        department.setTeachers(null);
        department.setClasses(null);
        department.setHod(null);
        department.setInstitution(null);
        department=departmentRepository.save(department);

        // It's safer to delete directly after nulling the FKs elsewhere, to avoid stack issues
        departmentRepository.delete(department);
        log.info("Department deleted successfully; teachers and classes unassigned");
    }
}