import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface Teacher {
  id: number;
  teacherId: string;
  firstName: string;
  lastName: string;
  middleName?: string;
  email: string;
  department?: string;
  departmentName?: string;
  departmentId?: number;
  specialization?: string;
  status?: string;
  phoneNumber?: string | number;
  qualification?: string;
}

export interface CreateTeacherGroupRequest {
  groupName: string;
  description?: string;
  institutionId: number;
  departmentId?: number;
  memberIds: number[];
  creatorId: number;
}

export interface TeacherGroupResponse {
  id: number;
  groupName: string;
  description?: string;
  status: string;
  memberCount: number;
  creatorId: number;
  members: TeacherMember[];
}

export interface TeacherMember {
  id: number;
  teacherId: number;
  teacherName: string;
  email: string;
  department?: string;
  isOwner: boolean;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class TeacherGroupService {
  private apiUrl = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders() {
    return this.authService.getAuthHeaders();
  }

  /**
   * Get teachers available for department assignment.
   * Excludes teachers already assigned to other departments.
   * @param institutionId institution id
   * @param departmentId when null, returns only unassigned teachers; when set, returns unassigned + teachers in this department
   */
  getAvailableForDepartmentAssignment(institutionId: number, departmentId?: number): Observable<Teacher[]> {
    const currentInstitutionId = institutionId || this.authService.getCurrentInstitutionId();
    if (!currentInstitutionId) {
      return throwError(() => new Error('No institution ID available. Please login again.'));
    }
    let url = `${this.apiUrl}/teacher/available-for-department?institutionId=${currentInstitutionId}`;
    if (departmentId != null) {
      url += `&departmentId=${departmentId}`;
    }
    return this.http.get<any>(url, { headers: this.getAuthHeaders() }).pipe(
      map((response: any) => {
        if (response && typeof response === 'object' && response.response) {
          return response.response || [];
        }
        return Array.isArray(response) ? response : [];
      }),
      catchError(error => {
        console.error('Error fetching available teachers:', error);
        return throwError(() => error);
      })
    );
  }

  /**
   * Get all teachers for a given institutionId and optionally by department.
   * If no institutionId is provided, uses current user's institution ID.
   */
  getAllTeachers(institutionId?: number, departmentId?: number): Observable<Teacher[]> {
    const url = `${this.apiUrl}/teacher/search`;
    const currentInstitutionId = institutionId || this.authService.getCurrentInstitutionId();
    if (!currentInstitutionId) {
      return throwError(() => new Error('No institution ID available. Please login again.'));
    }
    
    const filter: any = { institutionId: currentInstitutionId };
    if (departmentId) {
      filter.departmentId = departmentId;
    }
    
    const params = {
      orderBy: 'id',
      orderType: 'asc',
      offset: 0,
      limit: 1000
    };

    return this.http.post<any>(
      url,
      filter,
      { 
        params,
        headers: this.getAuthHeaders()
      }
    ).pipe(
      map((response: any) => {
        // If the backend wraps this with {response: T, ...}, extract response.response, else just use response
        if (response && typeof response === 'object' && response.response) {
          return response.response || [];
        }
        return Array.isArray(response) ? response : [];
      }),
      catchError(error => {
        console.error('Error fetching teachers:', error);
        if (error.status === 403) {
          console.error('Authentication failed. Please login first.');
        }
        return throwError(() => error);
      })
    );
  }

  /**
   * Create a new teacher group
   */
  createGroup(request: CreateTeacherGroupRequest): Observable<TeacherGroupResponse> {
    const url = `${this.apiUrl}/teacher-group/create`;
    const currentInstitutionId = request.institutionId || this.authService.getCurrentInstitutionId();
    const currentUserId = request.creatorId || this.authService.getCurrentUserId();
    if (!currentInstitutionId) {
      return throwError(() => new Error('No institution ID available. Please login again.'));
    }
    if (!currentUserId) {
      return throwError(() => new Error('No user ID available. Please login again.'));
    }
    const updatedRequest = { 
      ...request, 
      institutionId: currentInstitutionId,
      creatorId: currentUserId
    };
    
    return this.http.post<ApiResponse<TeacherGroupResponse>>(url, updatedRequest, {
      headers: this.getAuthHeaders()
    }).pipe(
      map(response => response.response),
      catchError(error => {
        console.error('Error creating teacher group:', error);
        if (error.status === 403 || error.status === 401) {
          console.error('Authentication failed. Please login first.');
        }
        return throwError(() => error);
      })
    );
  }
}

