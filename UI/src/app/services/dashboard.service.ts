import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError, of } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';
import { DashboardData, Institute, InstituteStats, Topper, PerformanceMetric, Department, ClassFilter, DepartmentPerformance } from '../models/institute.model';

export interface DashboardApiResponse {
  institute: any;
  stats: any;
  departmentStats: any[];
  teacherDistribution: any[];
  performanceData: any[];
  toppers: any[];
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class DashboardService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  getDashboardData(institutionId?: number): Observable<DashboardData> {
    const currentInstitutionId = institutionId || this.authService.getCurrentInstitutionId();
    if (!currentInstitutionId) {
      return of(this.getEmptyDashboardData());
    }
    return this.http.get<ApiResponse<DashboardApiResponse>>(
      `${this.API_BASE_URL}/dashboard/${currentInstitutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => {
        const data = response.response;
        return this.mapToDashboardData(data);
      }),
      catchError(error => {
        console.error('Error loading dashboard data:', error);
        return of(this.getEmptyDashboardData());
      })
    );
  }

  private mapToDashboardData(data: DashboardApiResponse): DashboardData {
    const institute: Institute = {
      id: data.institute?.id || 0,
      uniqueId: data.institute?.uniqueId || '',
      name: data.institute?.name || '',
      institutionCode: data.institute?.institutionCode || '',
      type: data.institute?.type || 'SCHOOL',
      address: data.institute?.address || '',
      city: data.institute?.city || '',
      state: data.institute?.state || '',
      country: data.institute?.country || '',
      pincode: data.institute?.pincode || '',
      email: data.institute?.email || '',
      phoneNumber: data.institute?.phoneNumber || '',
      website: data.institute?.website || '',
      principalName: data.institute?.principalName || '',
      principalEmail: data.institute?.principalEmail || '',
      principalPhone: data.institute?.principalPhone || '',
      status: data.institute?.status || 'ACTIVE',
      description: data.institute?.description || '',
      logoPath: ''
    };

    const stats: InstituteStats = {
      totalTeachers: data.stats?.totalTeachers || 0,
      totalStudents: data.stats?.totalStudents || 0,
      totalDepartments: data.stats?.totalDepartments || 0,
      totalClasses: data.stats?.totalClasses || 0,
      activeStudents: data.stats?.activeStudents || 0,
      activeTeachers: data.stats?.activeTeachers || 0,
      averagePerformance: data.stats?.averagePerformance || 0,
      passPercentage: data.stats?.passPercentage || 0
    };

    const toppers: Topper[] = (data.toppers || []).map((t: any, index: number) => ({
      id: t.studentId || index + 1,
      studentId: t.studentId || '',
      name: t.studentName || '',
      academicYear: new Date().getFullYear(),
      percentage: t.score || 0,
      totalMarks: 500,
      obtainedMarks: Math.round((t.score || 0) * 5),
      class: t.className || '',
      rank: t.rank || index + 1,
      department: t.department || ''
    }));

    return {
      institute,
      stats,
      toppers,
      performanceMetrics: [],
      departments: [],
      classes: []
    };
  }

  getEmptyDashboardData(): DashboardData {
    return {
      institute: {
        id: 0,
        uniqueId: '',
        name: '',
        institutionCode: '',
        type: 'SCHOOL',
        address: '',
        city: '',
        state: '',
        country: '',
        pincode: '',
        email: '',
        phoneNumber: '',
        website: '',
        principalName: '',
        principalEmail: '',
        principalPhone: '',
        status: 'ACTIVE',
        description: '',
        logoPath: ''
      },
      stats: {
        totalTeachers: 0,
        totalStudents: 0,
        totalDepartments: 0,
        totalClasses: 0,
        activeStudents: 0,
        activeTeachers: 0,
        averagePerformance: 0,
        passPercentage: 0
      },
      toppers: [],
      performanceMetrics: [],
      departments: [],
      classes: []
    };
  }

  getAvailableYears(): Observable<number[]> {
    const currentYear = new Date().getFullYear();
    const years: number[] = [];
    for (let i = 0; i < 5; i++) {
      years.push(currentYear - i);
    }
    return of(years);
  }

  getClasses(): Observable<ClassFilter[]> {
    return of([]);
  }

  getDepartments(): Observable<Department[]> {
    return of([]);
  }

  getDepartmentPerformance(): Observable<DepartmentPerformance[]> {
    return of([]);
  }

  getPerformanceMetrics(): Observable<PerformanceMetric[]> {
    return of([]);
  }

  getToppers(): Observable<Topper[]> {
    // Get toppers from dashboard data
    return this.getDashboardData().pipe(
      map(data => data.toppers || []),
      catchError(() => of([]))
    );
  }

  getStudentDistributionByDepartment(): Observable<StudentDistribution[]> {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) {
      return throwError(() => new Error('No institution ID available'));
    }
    
    return this.http.get<ApiResponse<StudentDistribution[]>>(
      `${this.API_BASE_URL}/dashboard/student-distribution/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(error => {
        console.error('Error loading student distribution:', error);
        return of([]);
      })
    );
  }

  getTeacherDistributionByDepartment(): Observable<TeacherDistribution[]> {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) {
      return throwError(() => new Error('No institution ID available'));
    }
    
    return this.http.get<ApiResponse<TeacherDistribution[]>>(
      `${this.API_BASE_URL}/dashboard/teacher-distribution/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(error => {
        console.error('Error loading teacher distribution:', error);
        return of([]);
      })
    );
  }
}

export interface StudentDistribution {
  departmentId: number;
  departmentName: string;
  color: string;
  studentCount: number;
  percentage: number;
}

export interface TeacherDistribution {
  departmentId: number;
  departmentName: string;
  color: string;
  teacherCount: number;
  percentage: number;
}
