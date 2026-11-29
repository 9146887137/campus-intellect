package com.smartcampus.campusIntellect.campus.controller.impl;

import com.smartcampus.campusIntellect.campus.controller.DepartmentAnalyticsController;
import com.smartcampus.campusIntellect.campus.dto.AiSuggestionResponse;
import com.smartcampus.campusIntellect.campus.dto.AtRiskStudentsResponse;
import com.smartcampus.campusIntellect.campus.dto.AttendancePerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentDashboardResponse;
import com.smartcampus.campusIntellect.campus.dto.DepartmentInsightResponse;
import com.smartcampus.campusIntellect.campus.dto.ExamPerformanceResponse;
import com.smartcampus.campusIntellect.campus.dto.TeachingWorkloadResponse;
import com.smartcampus.campusIntellect.campus.service.AtRiskStudentService;
import com.smartcampus.campusIntellect.campus.service.DepartmentAiService;
import com.smartcampus.campusIntellect.campus.service.AttendancePerformanceService;
import com.smartcampus.campusIntellect.campus.service.DepartmentDashboardService;
import com.smartcampus.campusIntellect.campus.service.DepartmentInsightService;
import com.smartcampus.campusIntellect.campus.service.ExamPerformanceService;
import com.smartcampus.campusIntellect.campus.service.TeachingWorkloadService;
import com.smartcampus.campusIntellect.campus.util.APIConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation of {@link DepartmentAnalyticsController}.
 *
 * <p>Two services, because the figures and the findings are two decisions: one counts, the other
 * judges. A screen can ask for either.
 */
@RestController("campusDepartmentAnalyticsController")
@RequestMapping(path = APIConstants.PATH_DEPARTMENT_ANALYTICS, produces = MediaType.APPLICATION_JSON_VALUE)
public class DepartmentAnalyticsControllerImpl implements DepartmentAnalyticsController {

  private static final Logger LOG = LogManager.getLogger(DepartmentAnalyticsControllerImpl.class);

  private final DepartmentDashboardService dashboardService;
  private final DepartmentInsightService insightService;
  private final ExamPerformanceService examPerformanceService;
  private final AttendancePerformanceService attendancePerformanceService;
  private final TeachingWorkloadService workloadService;
  private final AtRiskStudentService atRiskStudentService;
  private final DepartmentAiService departmentAiService;

  public DepartmentAnalyticsControllerImpl(DepartmentDashboardService dashboardService,
                                           DepartmentInsightService insightService,
                                           ExamPerformanceService examPerformanceService,
                                           AttendancePerformanceService attendancePerformanceService,
                                           TeachingWorkloadService workloadService,
                                           AtRiskStudentService atRiskStudentService,
                                           DepartmentAiService departmentAiService) {
    this.dashboardService = dashboardService;
    this.insightService = insightService;
    this.examPerformanceService = examPerformanceService;
    this.attendancePerformanceService = attendancePerformanceService;
    this.workloadService = workloadService;
    this.atRiskStudentService = atRiskStudentService;
    this.departmentAiService = departmentAiService;
  }

  @Override
  public DepartmentDashboardResponse dashboard(String publicId) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method dashboard for department {}", publicId);
    return dashboardService.forDepartment(publicId);
  }

  @Override
  public DepartmentInsightResponse insights(String publicId) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method insights for department {}", publicId);
    return insightService.forDepartment(publicId);
  }

  @Override
  public ExamPerformanceResponse examPerformance(String publicId) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method examPerformance for department {}", publicId);
    return examPerformanceService.forDepartment(publicId);
  }

  @Override
  public AttendancePerformanceResponse attendancePerformance(String publicId, int months) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method attendancePerformance for department {} over {} month(s)",
        publicId, months);
    return attendancePerformanceService.forDepartment(publicId, months);
  }

  @Override
  public TeachingWorkloadResponse workload(String publicId) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method workload for department {}", publicId);
    return workloadService.forDepartment(publicId);
  }

  @Override
  public AtRiskStudentsResponse atRiskStudents(String publicId, int limit) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method atRiskStudents for department {}", publicId);
    AtRiskStudentsResponse students = atRiskStudentService.forDepartment(publicId, limit);
    LOG.debug("Inside DepartmentAnalyticsControllerImpl method atRiskStudents flagged {} of {}",
        students.getStudentsAtRisk(), students.getStudentsConsidered());
    return students;
  }

  @Override
  public AiSuggestionResponse brief(String publicId) {
    LOG.info("Inside DepartmentAnalyticsControllerImpl method brief for department {}", publicId);
    return departmentAiService.briefOnDepartment(publicId);
  }
}
