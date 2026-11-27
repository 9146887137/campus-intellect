package com.smartcampus.campusIntellect.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.enums.MeetingEventStatus;
import com.smartcampus.campusIntellect.model.MeetingEvent;

public interface MeetingEventRepository extends JpaRepository<MeetingEvent, Long> {

    @Modifying
    @Query(value = "DELETE FROM MEETING_EVENT_INVITE WHERE EVENT_FK = :eventId", nativeQuery = true)
    void deleteInvitesByEventId(@Param("eventId") Long eventId);

    @Modifying
    @Query(value = "INSERT INTO MEETING_EVENT_INVITE (EVENT_FK, TEACHER_GROUP_FK) VALUES (:eventId, :groupId)", nativeQuery = true)
    void insertInvite(@Param("eventId") Long eventId, @Param("groupId") Long groupId);

    @Modifying
    @Query(value = "UPDATE MEETING_EVENT SET STATUS = 'CANCELLED' WHERE ID = :id", nativeQuery = true)
    void cancelById(@Param("id") Long id);

    @Modifying
    @Query(value = "UPDATE MEETING_EVENT SET STATUS = 'PUBLISHED' WHERE ID = :id", nativeQuery = true)
    void publishById(@Param("id") Long id);

    @Modifying
    @Query(value = "DELETE FROM MEETING_EVENT WHERE ID = :id", nativeQuery = true)
    void deleteByIdNative(@Param("id") Long id);

    @Query(value = "SELECT STATUS FROM MEETING_EVENT WHERE ID = :id", nativeQuery = true)
    Optional<String> findStatusById(@Param("id") Long id);

    @Query("SELECT e FROM MeetingEvent e WHERE e.institution.id = :institutionId ORDER BY e.eventDate ASC, e.startTime ASC")
    List<MeetingEvent> findAllByInstitutionId(@Param("institutionId") Long institutionId);

    @Query("SELECT e FROM MeetingEvent e WHERE e.institution.id = :institutionId AND e.status = :status ORDER BY e.eventDate ASC, e.startTime ASC")
    List<MeetingEvent> findAllByInstitutionIdAndStatus(@Param("institutionId") Long institutionId, @Param("status") MeetingEventStatus status);

    @Query("SELECT e FROM MeetingEvent e WHERE e.institution.id = :institutionId AND e.eventDate BETWEEN :startDate AND :endDate ORDER BY e.eventDate ASC, e.startTime ASC")
    List<MeetingEvent> findAllByInstitutionIdAndDateRange(@Param("institutionId") Long institutionId,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT e FROM MeetingEvent e JOIN e.invitedTeacherGroups tg WHERE tg.id = :teacherGroupId ORDER BY e.eventDate ASC, e.startTime ASC")
    List<MeetingEvent> findAllByTeacherGroupId(@Param("teacherGroupId") Long teacherGroupId);
}
