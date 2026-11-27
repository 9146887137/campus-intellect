package com.smartcampus.campusIntellect.repository;

import java.util.Date;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.smartcampus.campusIntellect.enums.ActivityDashboardType;
import com.smartcampus.campusIntellect.model.RecentActivity;

@Repository
@Transactional(readOnly = true)
public interface RecentActivityRepository extends JpaRepository<RecentActivity, Long> {

    @Query("SELECT ra FROM RecentActivity ra WHERE ra.institution.id = :institutionId " +
           "AND ra.createdTime >= :since ORDER BY ra.createdTime DESC")
    List<RecentActivity> findByInstitutionAndSince(@Param("institutionId") Long institutionId, @Param("since") Date since);

    @Query("SELECT ra FROM RecentActivity ra WHERE ra.institution.id = :institutionId " +
           "AND ra.dashboardType = :dashboardType AND ra.createdTime >= :since ORDER BY ra.createdTime DESC")
    List<RecentActivity> findByInstitutionAndDashboardAndSince(
            @Param("institutionId") Long institutionId,
            @Param("dashboardType") ActivityDashboardType dashboardType,
            @Param("since") Date since);
}
