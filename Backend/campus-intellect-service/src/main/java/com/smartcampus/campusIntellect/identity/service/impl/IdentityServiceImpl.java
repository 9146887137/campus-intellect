package com.smartcampus.campusIntellect.identity.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.smartcampus.campusIntellect.dto.DepartmentIdentityWrapper;
import com.smartcampus.campusIntellect.dto.InstituteIdentityWrapper;
import com.smartcampus.campusIntellect.dto.TeacherIdentityWrapper;
import com.smartcampus.campusIntellect.identity.service.IdentityService;
import com.smartcampus.campusIntellect.repository.DepartmentRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import lombok.extern.slf4j.Slf4j;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

@Service
// @Slf4j
public class IdentityServiceImpl implements IdentityService{

    private static final String INSIDE_CLASS_METHOD="Inside @class IdentityServiceImpl @method:{}";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(IdentityServiceImpl.class);


    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private DepartmentRepository departmentRepository;
    
    @Autowired
    private TeacherRepository teacherRepository;

    @Override
    public String getInstituteIdentity(InstituteIdentityWrapper identityWrapper) {
        log.info(INSIDE_CLASS_METHOD,"getInstituteIdentity");
        String name = Objects.requireNonNull(identityWrapper.getInstituteName(), "instituteName is required");
        String city = Objects.requireNonNull(identityWrapper.getCity(), "city is required");
        log.debug("Extracted values - name: {}, city: {}", name, city);
        
        String prefix = buildPrefix(name, city);

        List<String> existingCodes = institutionRepository.findAllInstitutionCodes();
        int nextSerial = findNextSerial(existingCodes, prefix);
        String serialStr = String.format(Locale.ROOT, "%03d", nextSerial);
        String uniqueCode = prefix + "-" + serialStr;
        log.info("Generated unique code: {}", uniqueCode);
        return uniqueCode;
    }

    private String buildPrefix(String name, String city){
        String condensedName = abbreviateName(name, 4);
        String cityCode = sanitizeAlphaNumeric(city).toUpperCase(Locale.ROOT);
        cityCode = cityCode.length() > 3 ? cityCode.substring(0, 3) : cityCode;
        return condensedName + "-" + cityCode;
    }

    private String abbreviateName(String name, int maxLetters){
        String[] words = sanitizeAlphaNumeric(name).split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)));
                if (sb.length() == maxLetters) break;
            }
        }
        return sb.toString();
    }

    private String sanitizeAlphaNumeric(String input){
        String nfdNormalizedString = Normalizer.normalize(input, Normalizer.Form.NFD);
        String withoutDiacritics = nfdNormalizedString.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String nonAlphaNum = withoutDiacritics.replaceAll("[^A-Za-z0-9 ]", " ");
        return nonAlphaNum.trim().replaceAll("\\s+", " ");
    }

    private int findNextSerial(List<String> existingCodes, String prefix){
        if(existingCodes == null || existingCodes.isEmpty()){
            return 1;
        }
        final Pattern pattern = Pattern.compile(Pattern.quote(prefix) + "-([0-9]{3})$");
        Optional<Integer> max = existingCodes.stream()
            .map(code -> {
                if(code == null) return null;
                String c = code.trim();
                Matcher m = pattern.matcher(c);
                if(m.find()){
                    return Integer.parseInt(m.group(1));
                }
                return null;
            })
            .filter(Objects::nonNull)
            .max(Comparator.naturalOrder());
        return max.map(v -> v + 1).orElse(1);
    }

    @Override
    public String getDepartmentIdentity(DepartmentIdentityWrapper identityWrapper) {
        String instituteCode = identityWrapper.getInstituteCode();
        String departmentName = identityWrapper.getDepartmentName();

        // Use improved abbreviation logic: take first two letters of each word, up to 4 letters total
        String[] words = departmentName == null ? new String[0] : departmentName.trim().split("\\s+");
        StringBuilder deptAbbr = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                deptAbbr.append(Character.toUpperCase(w.charAt(0)));
                if (w.length() > 1) {
                    deptAbbr.append(Character.toUpperCase(w.charAt(1)));
                }
            }
            if (deptAbbr.length() >= 4) break;
        }
        String deptCode = deptAbbr.length() > 0 ? deptAbbr.substring(0, Math.min(4, deptAbbr.length())) : "XX";

        List<String> existingCodes = departmentRepository.findAllDepartmentCodes(instituteCode);
        int nextSerial = findNextSerial(existingCodes, instituteCode + "-" + deptCode);
        String serialStr = String.format("%03d", nextSerial);

        String departmentCode = instituteCode + "-" + deptCode + "-" + serialStr;
        log.info("Generated department code: {}", departmentCode);
        return departmentCode;
    }

    @Override
    public String getTeacherIdentity(TeacherIdentityWrapper identityWrapper) {
        log.info(INSIDE_CLASS_METHOD, "getTeacherIdentity");
        
        String instituteCode = Objects.requireNonNull(identityWrapper.getInstituteCode(), "instituteCode is required");
        String departmentName = Objects.requireNonNull(identityWrapper.getDepartmentName(), "departmentName is required");
        
        log.debug("Extracted values - instituteCode: {}, departmentName: {}", instituteCode, departmentName);
        
        // Create teacher ID prefix: INSTITUTE_CODE-DEPT_CODE
        String deptCode = buildDepartmentCode(departmentName);
        String prefix = instituteCode + "-" + deptCode;
        
        // Get all existing teacher IDs globally to ensure uniqueness
        List<String> existingTeacherIds = teacherRepository.findAllTeacherIdsByInstituteId(identityWrapper.getInstituteId());
        int nextSerial = findNextTeacherSerial(existingTeacherIds, prefix);
        
        // Format: INSTITUTE_CODE-DEPT_CODE-TEACHER_XXXX
        String serialStr = String.format(Locale.ROOT, "%04d", nextSerial);
        String teacherId = prefix + "-T" + serialStr;
        
        log.info("Generated unique teacher ID: {}", teacherId);
        return teacherId;
    }
    
    /**
     * Builds department code from department name
     * @param departmentName the department name
     * @return abbreviated department code
     */
    private String buildDepartmentCode(String departmentName) {
        String[] words = sanitizeAlphaNumeric(departmentName).split("\\s+");
        StringBuilder deptCode = new StringBuilder();
        
        for (String word : words) {
            if (!word.isEmpty()) {
                deptCode.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) {
                    deptCode.append(Character.toUpperCase(word.charAt(1)));
                }
            }
            if (deptCode.length() >= 4) break;
        }
        
        return deptCode.length() > 0 ? deptCode.substring(0, Math.min(4, deptCode.length())) : "XX";
    }
    
    /**
     * Finds the next serial number for teacher ID generation
     * @param existingTeacherIds list of existing teacher IDs
     * @param prefix the prefix to match
     * @return next serial number
     */
    private int findNextTeacherSerial(List<String> existingTeacherIds, String prefix) {
        if (existingTeacherIds == null || existingTeacherIds.isEmpty()) {
            return 1;
        }
        
        // Pattern to match: PREFIX-TXXXX
        final Pattern pattern = Pattern.compile(Pattern.quote(prefix) + "-T([0-9]{4})$");
        Optional<Integer> max = existingTeacherIds.stream()
            .map(id -> {
                if (id == null) return null;
                String trimmedId = id.trim();
                Matcher matcher = pattern.matcher(trimmedId);
                if (matcher.find()) {
                    return Integer.parseInt(matcher.group(1));
                }
                return null;
            })
            .filter(Objects::nonNull)
            .max(Comparator.naturalOrder());
            
        return max.map(v -> v + 1).orElse(1);
    }


}
