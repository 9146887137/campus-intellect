package com.smartcampus.campusIntellect.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.dto.LecturePlanRequestDto;
import com.smartcampus.campusIntellect.dto.LecturePlanResponseDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskDto;
import com.smartcampus.campusIntellect.dto.LectureSubtaskGenerateRequestDto;
import com.smartcampus.campusIntellect.dto.LectureTeacherResponseDto;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.enums.LecturePublishStatus;
import com.smartcampus.campusIntellect.enums.TeacherLectureResponseStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.ClassInfo;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.LecturePlan;
import com.smartcampus.campusIntellect.model.LectureSubtask;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.model.Subject;
import com.smartcampus.campusIntellect.model.Teacher;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.ClassInfoRepository;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.LecturePlanRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.SubjectRepository;
import com.smartcampus.campusIntellect.repository.TeacherRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.GroqApiService;
import com.smartcampus.campusIntellect.service.LecturePlanService;
import com.smartcampus.campusIntellect.service.NotificationService;
import com.smartcampus.campusIntellect.service.PromptTemplateService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;

@Service
public class LecturePlanServiceImpl implements LecturePlanService {

    private static final String PROMPT_LECTURE_SUBTASKS = "lecture_subtasks_generate";

    @Autowired
    private LecturePlanRepository lecturePlanRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private ClassInfoRepository classInfoRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Autowired
    private GroqApiService groqApiService;

    @Autowired
    private PromptTemplateService promptTemplateService;

    @Autowired
    private NotificationService notificationService;

    @Override
    @Transactional
    public LecturePlanResponseDto create(LecturePlanRequestDto request) {
        // Only HOD / institution admins can schedule lecture plans.
        if (isTeacherOnlyUser()) {
            throw new BusinessException("Teachers cannot create lecture plans. Contact your HOD.");
        }
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
                .orElseThrow(() -> new BusinessException("Institution not found: " + request.getInstitutionId()));
        ClassInfo classInfo = classInfoRepository.findById(request.getClassInfoId())
                .orElseThrow(() -> new BusinessException("Class not found: " + request.getClassInfoId()));
        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new BusinessException("Subject not found: " + request.getSubjectId()));
        Teacher teacher = teacherRepository.findByLongId(request.getAssignedTeacherId())
                .orElseThrow(() -> new BusinessException("Teacher not found: " + request.getAssignedTeacherId()));

        if (!institution.getId().equals(classInfo.getInstitution().getId())
                || !institution.getId().equals(subject.getClassInfo().getInstitution().getId())
                || !institution.getId().equals(teacher.getInstitution().getId())) {
            throw new BusinessException("Class, subject, or teacher does not belong to the institution.");
        }
        if (!classInfo.getId().equals(subject.getClassInfo().getId())) {
            throw new BusinessException("Subject does not belong to the selected class.");
        }
        if (!teacherBelongsToSameDepartmentAsClass(teacher, classInfo)) {
            throw new BusinessException("Assigned teacher must belong to the selected class department.");
        }
        if (securityContextUtils.isHod() && !securityContextUtils.isInstitutionAdmin()) {
            Long currentDepartmentId = securityContextUtils.getCurrentUserDepartmentId();
            if (currentDepartmentId == null) {
                throw new BusinessException("HOD department not found.");
            }
            Long classDepartmentId = classInfo.getDepartment() != null ? classInfo.getDepartment().getId() : null;
            if (classDepartmentId == null || !currentDepartmentId.equals(classDepartmentId)) {
                throw new BusinessException("You can schedule lectures only for your own department.");
            }
            Long teacherDepartmentId = teacher.getDepartment() != null ? teacher.getDepartment().getId() : null;
            if (teacherDepartmentId == null || !currentDepartmentId.equals(teacherDepartmentId)) {
                throw new BusinessException("You can assign teachers only from your own department.");
            }
        }

        LecturePlan plan = new LecturePlan();
        plan.setTitle(request.getTitle());
        plan.setDescription(request.getDescription());
        plan.setSyllabusUnit(request.getSyllabusUnit());
        plan.setLectureDate(request.getLectureDate());
        plan.setStartTime(request.getStartTime());
        plan.setEndTime(request.getEndTime());
        plan.setLocation(request.getLocation());
        plan.setInstitution(institution);
        plan.setClassInfo(classInfo);
        plan.setSubject(subject);
        plan.setAssignedTeacher(teacher);
        plan.setPublishStatus(request.isPublishNow() ? LecturePublishStatus.PUBLISHED : LecturePublishStatus.DRAFT);
        plan.setTeacherResponse(TeacherLectureResponseStatus.PENDING);

        User creator = resolveCreatorUser();
        if (creator != null) {
            plan.setCreator(creator);
            plan.setLastModifier(creator);
        }

        int order = 0;
        if (request.getSubtasks() != null) {
            for (LectureSubtaskDto dto : request.getSubtasks()) {
                if (dto.getTitle() == null || dto.getTitle().isBlank()) {
                    continue;
                }
                LectureSubtask st = new LectureSubtask();
                st.setLecturePlan(plan);
                st.setSortOrder(dto.getSortOrder() > 0 ? dto.getSortOrder() : order++);
                st.setTitle(dto.getTitle().trim());
                st.setDescription(dto.getDescription());
                st.setAiGenerated(dto.isAiGenerated());
                if (creator != null) {
                    st.setCreator(creator);
                    st.setLastModifier(creator);
                }
                plan.getSubtasks().add(st);
            }
        }

        LecturePlan saved = lecturePlanRepository.save(plan);
        notifyStudentsInClass(saved);
        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LecturePlanResponseDto getById(Long id) {
        LecturePlan plan = lecturePlanRepository.findByIdWithSubtasks(id)
                .orElseThrow(() -> new BusinessException("Lecture plan not found: " + id));
        return toDto(plan);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LecturePlanResponseDto> getCalendarForInstitution(Long institutionId, LocalDate start, LocalDate end,
            Long classInfoId) {
        Long currentUserInstitutionId = securityContextUtils.getCurrentUserInstitutionId();
        if (currentUserInstitutionId != null && !currentUserInstitutionId.equals(institutionId)
                && !securityContextUtils.isInstitutionAdmin()) {
            throw new BusinessException("You are not allowed to access another institution calendar.");
        }

        // Teachers should only see their own assigned lectures.
        if (isTeacherOnlyUser()) {
            Long userId = securityContextUtils.getCurrentUserId();
            if (userId == null) {
                throw new BusinessException("Not authenticated.");
            }
            return getMyAssignments(userId, start, end, classInfoId);
        }

        // Students should only see lectures for their own class.
        if (securityContextUtils.isCurrentUserStudent()) {
            Long userId = securityContextUtils.getCurrentUserId();
            if (userId == null) {
                throw new BusinessException("Not authenticated.");
            }
            Long studentClassId = studentRepository.findByUserId(userId)
                    .map(s -> s.getClassInfo() != null ? s.getClassInfo().getId() : null)
                    .orElseThrow(() -> new BusinessException("No student profile linked to this user."));
            if (studentClassId == null) {
                throw new BusinessException("Student class not assigned.");
            }
            if (classInfoId != null && !studentClassId.equals(classInfoId)) {
                throw new BusinessException("You can only view lectures for your own class.");
            }
            classInfoId = studentClassId;
        }

        List<LecturePlan> list;
        if (classInfoId != null) {
            list = lecturePlanRepository.findByInstitutionClassAndDateRangeWithSubtasks(institutionId, classInfoId, start,
                    end);
        } else {
            list = lecturePlanRepository.findByInstitutionAndDateRangeWithSubtasks(institutionId, start, end);
        }

        if (securityContextUtils.isHod() && !securityContextUtils.isInstitutionAdmin()) {
            Long currentDepartmentId = securityContextUtils.getCurrentUserDepartmentId();
            if (currentDepartmentId != null) {
                list = list.stream()
                        .filter(lp -> lp.getClassInfo() != null
                                && lp.getClassInfo().getDepartment() != null
                                && currentDepartmentId.equals(lp.getClassInfo().getDepartment().getId()))
                        .collect(Collectors.toList());
            }
        }
        return sortAndMap(list);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LecturePlanResponseDto> getMyAssignments(Long userId, LocalDate start, LocalDate end, Long classInfoId) {
        Teacher teacher = teacherRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("No teacher profile linked to this user."));
        List<LecturePlan> list = lecturePlanRepository.findByTeacherClassAndDateRangeWithSubtasks(teacher.getId(),
                classInfoId, start, end);
        return sortAndMap(list);
    }

    @Override
    @Transactional
    public LecturePlanResponseDto applyTeacherResponse(Long lecturePlanId, Long userId, LectureTeacherResponseDto dto) {
        Teacher teacher = teacherRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("No teacher profile linked to this user."));
        LecturePlan plan = lecturePlanRepository.findByIdWithSubtasks(lecturePlanId)
                .orElseThrow(() -> new BusinessException("Lecture plan not found: " + lecturePlanId));
        if (!plan.getAssignedTeacher().getId().equals(teacher.getId())) {
            throw new BusinessException("You are not the assigned teacher for this lecture.");
        }
        TeacherLectureResponseStatus status = dto.getResponseStatus();
        if (status == TeacherLectureResponseStatus.PENDING) {
            throw new BusinessException("Invalid response status.");
        }
        if (status == TeacherLectureResponseStatus.QUERY_RAISED
                && (dto.getQueryText() == null || dto.getQueryText().isBlank())) {
            throw new BusinessException("Please enter your query or clarification.");
        }
        plan.setTeacherResponse(status);
        plan.setTeacherQuery(dto.getQueryText());
        plan.setRespondedAt(LocalDateTime.now());
        User modifier = resolveCreatorUser();
        if (modifier != null) {
            plan.setLastModifier(modifier);
        }
        return toDto(lecturePlanRepository.save(plan));
    }

    @Override
    public List<LectureSubtaskDto> generateSubtasks(LectureSubtaskGenerateRequestDto request) {
        String topic = request.getTopic() != null ? request.getTopic() : "";
        String subjectName = request.getSubjectName() != null ? request.getSubjectName() : "";
        String syllabus = request.getSyllabusUnit() != null ? request.getSyllabusUnit() : "";
        String objective = request.getObjective() != null ? request.getObjective() : "";

        String systemPrompt = promptTemplateService.loadAndReplace(PROMPT_LECTURE_SUBTASKS, Map.of(
                "TOPIC", topic,
                "SUBJECT_NAME", subjectName,
                "SYLLABUS_UNIT", syllabus,
                "OBJECTIVE", objective));
        if (systemPrompt == null || systemPrompt.isBlank()) {
            systemPrompt = fallbackSubtaskSystemPrompt();
        }
        String userPrompt = "Generate subtasks now.";
        String raw = groqApiService.chat(systemPrompt, userPrompt);
        return parseSubtasksFromAi(raw);
    }

    private List<LecturePlanResponseDto> sortAndMap(List<LecturePlan> list) {
        return list.stream()
                .sorted(Comparator.comparing(LecturePlan::getLectureDate).thenComparing(LecturePlan::getStartTime))
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private LecturePlanResponseDto toDto(LecturePlan p) {
        LecturePlanResponseDto dto = new LecturePlanResponseDto();
        dto.setId(p.getId());
        dto.setTitle(p.getTitle());
        dto.setDescription(p.getDescription());
        dto.setSyllabusUnit(p.getSyllabusUnit());
        dto.setLectureDate(p.getLectureDate());
        dto.setStartTime(p.getStartTime());
        dto.setEndTime(p.getEndTime());
        dto.setLocation(p.getLocation());
        dto.setInstitutionId(p.getInstitution() != null ? p.getInstitution().getId() : null);
        dto.setClassInfoId(p.getClassInfo() != null ? p.getClassInfo().getId() : null);
        if (p.getClassInfo() != null) {
            ClassInfo c = p.getClassInfo();
            dto.setClassDisplayName(trimJoin(c.getClassName(), c.getSection()));
        }
        dto.setSubjectId(p.getSubject() != null ? p.getSubject().getId() : null);
        dto.setSubjectName(p.getSubject() != null ? p.getSubject().getSubjectName() : null);
        dto.setAssignedTeacherId(p.getAssignedTeacher() != null ? p.getAssignedTeacher().getId() : null);
        if (p.getAssignedTeacher() != null) {
            Teacher t = p.getAssignedTeacher();
            dto.setAssignedTeacherName(trimJoin(t.getFirstName(), t.getLastName()));
        }
        dto.setPublishStatus(p.getPublishStatus() != null ? p.getPublishStatus().name() : null);
        dto.setTeacherResponse(p.getTeacherResponse() != null ? p.getTeacherResponse().name() : null);
        dto.setTeacherQuery(p.getTeacherQuery());
        dto.setRespondedAt(p.getRespondedAt());
        if (p.getSubtasks() != null) {
            List<LectureSubtaskDto> subs = new ArrayList<>();
            for (LectureSubtask s : p.getSubtasks()) {
                LectureSubtaskDto sd = new LectureSubtaskDto();
                sd.setId(s.getId());
                sd.setSortOrder(s.getSortOrder());
                sd.setTitle(s.getTitle());
                sd.setDescription(s.getDescription());
                sd.setAiGenerated(s.isAiGenerated());
                subs.add(sd);
            }
            subs.sort(Comparator.comparingInt(LectureSubtaskDto::getSortOrder));
            dto.setSubtasks(subs);
        }
        return dto;
    }

    private static String trimJoin(String a, String b) {
        String x = a != null ? a.trim() : "";
        String y = b != null ? b.trim() : "";
        if (x.isEmpty()) return y;
        if (y.isEmpty()) return x;
        return x + " — " + y;
    }

    private User resolveCreatorUser() {
        Long uid = securityContextUtils.getCurrentUserId();
        if (uid == null) {
            return null;
        }
        return userRepository.findById(uid).orElse(null);
    }

    private boolean isTeacherOnlyUser() {
        return securityContextUtils.isTeacher()
                && !securityContextUtils.isHod()
                && !securityContextUtils.isInstitutionAdmin();
    }

    private boolean teacherBelongsToSameDepartmentAsClass(Teacher teacher, ClassInfo classInfo) {
        Long classDepartmentId = classInfo.getDepartment() != null ? classInfo.getDepartment().getId() : null;
        Long teacherDepartmentId = teacher.getDepartment() != null ? teacher.getDepartment().getId() : null;
        if (classDepartmentId == null || teacherDepartmentId == null) {
            return false;
        }
        return classDepartmentId.equals(teacherDepartmentId);
    }

    private void notifyStudentsInClass(LecturePlan plan) {
        if (plan == null || plan.getClassInfo() == null || plan.getInstitution() == null) {
            return;
        }
        Long classId = plan.getClassInfo().getId();
        List<com.smartcampus.campusIntellect.model.Student> students = studentRepository.findAllByClassId(classId);
        if (students == null || students.isEmpty()) {
            return;
        }
        for (com.smartcampus.campusIntellect.model.Student student : students) {
            Long userId = student.getUser() != null ? student.getUser().getId() : null;
            if (userId == null) {
                continue;
            }
            NotificationRequestDto request = new NotificationRequestDto();
            request.setTitle("New lecture scheduled");
            request.setMessage(String.format("%s on %s at %s",
                    plan.getTitle(),
                    plan.getLectureDate(),
                    plan.getStartTime()));
            request.setType(Notification.NotificationType.STUDENT);
            request.setInstitutionId(plan.getInstitution().getId());
            request.setUserId(userId);
            request.setActionUrl("/calendar");
            try {
                notificationService.create(request);
            } catch (Exception ignored) {
                // Notification failure must not block lecture creation.
            }
        }
    }

    private List<LectureSubtaskDto> parseSubtasksFromAi(String raw) {
        List<LectureSubtaskDto> out = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            addDefaultSubtasks(out);
            return out;
        }
        int order = 0;
        for (String line : raw.split("\\n")) {
            String t = line != null ? line.trim() : "";
            if (t.isEmpty()) {
                continue;
            }
            if (t.startsWith("-") || t.startsWith("•") || t.startsWith("*")) {
                t = t.replaceFirst("^[-•*]\\s*", "").trim();
            }
            if (t.isEmpty() || t.toLowerCase().startsWith("checkpoint")) {
                continue;
            }
            LectureSubtaskDto dto = new LectureSubtaskDto();
            dto.setSortOrder(order++);
            dto.setTitle(t.length() > 500 ? t.substring(0, 500) : t);
            dto.setDescription("");
            dto.setAiGenerated(true);
            out.add(dto);
            if (order >= 12) {
                break;
            }
        }
        if (out.isEmpty()) {
            addDefaultSubtasks(out);
        }
        return out;
    }

    private void addDefaultSubtasks(List<LectureSubtaskDto> out) {
        String[] lines = {
                "State learning outcomes aligned to syllabus",
                "Core concept explanation with examples",
                "Guided practice / in-class activity",
                "Formative check (quick quiz or discussion)",
                "Assign reading or homework tied to syllabus unit",
                "Capture doubts for follow-up"
        };
        int i = 0;
        for (String line : lines) {
            LectureSubtaskDto dto = new LectureSubtaskDto();
            dto.setSortOrder(i++);
            dto.setTitle(line);
            dto.setAiGenerated(true);
            out.add(dto);
        }
    }

    private String fallbackSubtaskSystemPrompt() {
        return """
                You generate day-wise lecture execution subtasks for a university/college class.
                Align items with standard syllabus delivery: outcomes, content, activity, assessment, homework.
                Output ONLY bullet lines starting with "- " (6 to 10 items). No numbering, no JSON, no extra prose.
                """;
    }
}
