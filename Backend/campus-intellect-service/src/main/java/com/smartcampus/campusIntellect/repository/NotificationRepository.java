package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId ORDER BY n.createdTime DESC")
    List<Notification> findAllByUserId(@Param("userId") Long userId);
    
    @Query("SELECT n FROM Notification n WHERE n.institution.id = :institutionId AND n.type = :type ORDER BY n.createdTime DESC")
    List<Notification> findAllByInstitutionIdAndType(@Param("institutionId") Long institutionId, @Param("type") Notification.NotificationType type);
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId AND n.status = :status ORDER BY n.createdTime DESC")
    List<Notification> findAllByUserIdAndStatus(@Param("userId") Long userId, @Param("status") Notification.NotificationStatus status);
    
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.user.id = :userId AND n.status = 'UNREAD'")
    Long countUnreadByUserId(@Param("userId") Long userId);
}
