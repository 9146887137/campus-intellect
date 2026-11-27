package com.smartcampus.campusIntellect.service.impl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.smartcampus.campusIntellect.dto.EventPublishedEmailParams;
import com.smartcampus.campusIntellect.dto.MeetingEventRequestDto;
import com.smartcampus.campusIntellect.dto.MeetingEventResponseDto;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.TeacherGroupSimpleDto;
import com.smartcampus.campusIntellect.enums.MeetingEventStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.MeetingEvent;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.TeacherGroup;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.MeetingEventRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.TeacherGroupRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.MeetingEventService;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;
import com.smartcampus.campusIntellect.service.NotificationService;

import static org.slf4j.LoggerFactory.getLogger;

@Service
public class MeetingEventServiceImpl implements MeetingEventService {

    private static final org.slf4j.Logger log = getLogger(MeetingEventServiceImpl.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    @Autowired
    private MeetingEventRepository meetingEventRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private TeacherGroupRepository teacherGroupRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationIntegrationService notificationIntegrationService;

    @Value("${app.dashboard.url:https://campusintellect.com/login}")
    private String dashboardUrl;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public MeetingEventResponseDto create(MeetingEventRequestDto request) {
        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
            .orElseThrow(() -> new BusinessException("Institution not found with id: " + request.getInstitutionId()));

        MeetingEvent event = new MeetingEvent();
        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setEventDate(request.getEventDate());
        event.setStartTime(request.getStartTime());
        event.setEndTime(request.getEndTime());
        event.setLocation(request.getLocation());
        event.setExpectedAttendees(request.getExpectedAttendees());
        event.setInstitution(institution);
        event.setStatus(request.isPublishNow() ? MeetingEventStatus.PUBLISHED : MeetingEventStatus.DRAFT);

        if (request.getTeacherGroupIds() != null && !request.getTeacherGroupIds().isEmpty()) {
            List<TeacherGroup> groups = new ArrayList<>();
            for (Long groupId : request.getTeacherGroupIds()) {
                TeacherGroup group = teacherGroupRepository.findById(groupId)
                    .orElseThrow(() -> new BusinessException("Teacher group not found with id: " + groupId));
                groups.add(group);
            }
            event.setInvitedTeacherGroups(groups);
        }

        MeetingEvent saved = meetingEventRepository.save(event);
        if (saved.getStatus() == MeetingEventStatus.PUBLISHED) {
            notifyAllStudentsOnEventPublish(saved);
        }
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public MeetingEventResponseDto update(Long id, MeetingEventRequestDto request) {
        String status = meetingEventRepository.findStatusById(id)
            .orElseThrow(() -> new BusinessException("Meeting event not found with id: " + id));
        if (MeetingEventStatus.CANCELLED.name().equals(status)) {
            throw new BusinessException("Cannot update a cancelled event");
        }

        // Update scalar fields via native SQL - NEVER load entity or touch its collection
        var q = entityManager.createNativeQuery(
            "UPDATE MEETING_EVENT SET TITLE=?1, DESCRIPTION=?2, EVENT_DATE=?3, START_TIME=?4, END_TIME=?5, LOCATION=?6, EXPECTED_ATTENDEES=?7, STATUS='UPDATED' WHERE ID=?8");
        q.setParameter(1, request.getTitle());
        q.setParameter(2, request.getDescription());
        q.setParameter(3, request.getEventDate());
        q.setParameter(4, request.getStartTime());
        q.setParameter(5, request.getEndTime());
        q.setParameter(6, request.getLocation());
        q.setParameter(7, request.getExpectedAttendees());
        q.setParameter(8, id);
        q.executeUpdate();
        entityManager.flush();

        // Update join table via native SQL only
        meetingEventRepository.deleteInvitesByEventId(id);
        entityManager.flush();

        if (request.getTeacherGroupIds() != null && !request.getTeacherGroupIds().isEmpty()) {
            for (Long groupId : request.getTeacherGroupIds()) {
                teacherGroupRepository.findById(groupId)
                    .orElseThrow(() -> new BusinessException("Teacher group not found with id: " + groupId));
                meetingEventRepository.insertInvite(id, groupId);
            }
        }
        entityManager.flush();
        entityManager.clear(); // Clear persistence context to avoid any stale entity state

        MeetingEvent saved = meetingEventRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Meeting event not found with id: " + id));
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public MeetingEventResponseDto getById(Long id) {
        MeetingEvent event = meetingEventRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Meeting event not found with id: " + id));
        return mapToResponse(event);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MeetingEventResponseDto> getAllByInstitutionId(Long institutionId) {
        return meetingEventRepository.findAllByInstitutionId(institutionId).stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MeetingEventResponseDto> getByDateRange(Long institutionId, LocalDate startDate, LocalDate endDate) {
        return meetingEventRepository.findAllByInstitutionIdAndDateRange(institutionId, startDate, endDate).stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public MeetingEventResponseDto publish(Long id) {
        if (!meetingEventRepository.existsById(id)) {
            throw new BusinessException("Meeting event not found with id: " + id);
        }
        meetingEventRepository.publishById(id);
        entityManager.flush();
        entityManager.clear();
        MeetingEvent event = meetingEventRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Meeting event not found with id: " + id));
        notifyAllStudentsOnEventPublish(event);
        return mapToResponse(event);
    }

    /**
     * When an event is published, immediately send in-app notification and email to all students of the institution.
     */
    private void notifyAllStudentsOnEventPublish(MeetingEvent event) {
        if (event.getInstitution() == null) return;
        Long institutionId = event.getInstitution().getId();
        List<Student> students = studentRepository.findAllByInstitutionId(institutionId);
        if (students.isEmpty()) {
            log.info("No students found for institution {} - skipping event notifications", institutionId);
            return;
        }
        String eventTitle = event.getTitle();
        String eventDateStr = event.getEventDate() != null ? event.getEventDate().format(DATE_FMT) : "";
        String eventTimeStr = event.getStartTime() != null ? event.getStartTime().format(TIME_FMT) : "";
        if (event.getEndTime() != null) {
            eventTimeStr += " - " + event.getEndTime().format(TIME_FMT);
        }
        String location = event.getLocation() != null ? event.getLocation() : "";
        String institutionName = event.getInstitution().getName() != null ? event.getInstitution().getName() : "Campus Intellect";
        int notified = 0;
        int emailed = 0;
        for (Student student : students) {
            String studentName = trimName(student.getFirstName(), student.getLastName(), student.getStudentId());
            User user = resolveUser(student);
            if (user != null) {
                try {
                    NotificationRequestDto nr = new NotificationRequestDto();
                    nr.setTitle("New Event: " + eventTitle);
                    nr.setMessage(String.format("%s at %s. Location: %s", eventDateStr, eventTimeStr, location));
                    nr.setType(Notification.NotificationType.STUDENT);
                    nr.setInstitutionId(institutionId);
                    nr.setUserId(user.getId());
                    nr.setActionUrl("/events/list");
                    notificationService.create(nr);
                    notified++;
                } catch (Exception e) {
                    log.warn("Failed to notify student {}: {}", student.getStudentId(), e.getMessage());
                }
            }
            String email = student.getEmail();
            if (email != null && !email.isBlank()) {
                try {
                    EventPublishedEmailParams params = EventPublishedEmailParams.builder()
                        .toEmail(email)
                        .studentName(studentName)
                        .eventTitle(eventTitle)
                        .eventDate(eventDateStr)
                        .eventTime(eventTimeStr)
                        .location(location)
                        .institutionName(institutionName)
                        .dashboardLink(dashboardUrl)
                        .build();
                    notificationIntegrationService.sendEventPublishedEmail(params);
                    emailed++;
                } catch (Exception e) {
                    log.warn("Failed to send event email to {}: {}", email, e.getMessage());
                }
            }
        }
        log.info("Event '{}' published: notifications sent to {} students, emails to {}", eventTitle, notified, emailed);
    }

    private User resolveUser(Student student) {
        if (student.getUser() != null) return student.getUser();
        if (student.getEmail() != null && !student.getEmail().isBlank()) {
            return userRepository.findByEmail(student.getEmail()).orElse(null);
        }
        return null;
    }

    private String trimName(String first, String last, String fallback) {
        String n = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
        return n.isEmpty() ? (fallback != null ? fallback : "Student") : n;
    }

    @Override
    @Transactional
    public MeetingEventResponseDto cancel(Long id) {
        if (!meetingEventRepository.existsById(id)) {
            throw new BusinessException("Meeting event not found with id: " + id);
        }
        meetingEventRepository.cancelById(id);
        entityManager.flush();
        entityManager.clear();
        MeetingEvent event = meetingEventRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Meeting event not found with id: " + id));
        return mapToResponse(event);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!meetingEventRepository.existsById(id)) {
            throw new BusinessException("Meeting event not found with id: " + id);
        }
        meetingEventRepository.deleteInvitesByEventId(id);
        meetingEventRepository.deleteByIdNative(id);
    }

    private MeetingEventResponseDto mapToResponse(MeetingEvent event) {
        MeetingEventResponseDto dto = new MeetingEventResponseDto();
        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setEventDate(event.getEventDate());
        dto.setStartTime(event.getStartTime());
        dto.setEndTime(event.getEndTime());
        dto.setLocation(event.getLocation());
        dto.setExpectedAttendees(event.getExpectedAttendees());
        dto.setStatus(event.getStatus().name());
        dto.setInstitutionId(event.getInstitution().getId());
        if (event.getInvitedTeacherGroups() != null) {
            dto.setInvitedTeacherGroups(event.getInvitedTeacherGroups().stream()
                .map(g -> {
                    TeacherGroupSimpleDto sg = new TeacherGroupSimpleDto();
                    sg.setId(g.getId());
                    sg.setGroupName(g.getGroupName());
                    sg.setMemberCount(g.getMemberCount());
                    return sg;
                })
                .collect(Collectors.toList()));
        }
        return dto;
    }
}
