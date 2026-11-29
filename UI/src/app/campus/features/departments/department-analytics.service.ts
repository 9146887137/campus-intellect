import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import {
  AtRiskStudents,
  AttendancePerformance,
  DepartmentDashboard,
  DepartmentInsights,
  ExamPerformance,
  TeachingWorkload,
} from '../../core/models/campus.models';

/**
 * What a department's records add up to: the figures, and what they say.
 *
 * Kept apart from {@link DepartmentService}, as the endpoints are: that one is
 * about the department record, this one about everything counted around it.
 */
@Injectable({ providedIn: 'root' })
export class DepartmentAnalyticsService {

  private static readonly PATH = '/campus/departments';

  private readonly api = inject(CampusApiService);

  /** Staff, programmes, courses and students counted in one call. */
  dashboard(departmentPublicId: string): Observable<DepartmentDashboard> {
    return this.api.get<DepartmentDashboard>(
      `${DepartmentAnalyticsService.PATH}/${departmentPublicId}/dashboard`);
  }

  /** Points worth a second look, derived from those figures. */
  insights(departmentPublicId: string): Observable<DepartmentInsights> {
    return this.api.get<DepartmentInsights>(
      `${DepartmentAnalyticsService.PATH}/${departmentPublicId}/insights`);
  }

  /** Pass rate, mean mark, grade spread and the weakest courses. */
  examPerformance(departmentPublicId: string): Observable<ExamPerformance> {
    return this.api.get<ExamPerformance>(
      `${DepartmentAnalyticsService.PATH}/${departmentPublicId}/exam-performance`);
  }

  /**
   * The students who need someone to look at them, most at risk first.
   *
   * @param limit how many to return; the totals still count every flagged student
   */
  atRiskStudents(departmentPublicId: string, limit = 20): Observable<AtRiskStudents> {
    return this.api.get<AtRiskStudents>(
      `${DepartmentAnalyticsService.PATH}/${departmentPublicId}/at-risk-students`, { limit });
  }

  /** Hours a week each active teacher carries, against what they are contracted for. */
  workload(departmentPublicId: string): Observable<TeachingWorkload> {
    return this.api.get<TeachingWorkload>(
      `${DepartmentAnalyticsService.PATH}/${departmentPublicId}/workload`);
  }

  /**
   * Attendance month by month.
   *
   * @param months how far back to look, 1 to 12; the server clamps it either way
   */
  attendancePerformance(departmentPublicId: string, months = 6): Observable<AttendancePerformance> {
    return this.api.get<AttendancePerformance>(
      `${DepartmentAnalyticsService.PATH}/${departmentPublicId}/attendance-performance`,
      { months });
  }
}
