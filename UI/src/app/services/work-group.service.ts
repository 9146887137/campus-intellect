import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface Member {
  id: number;
  name: string;
  email: string;
  department?: string;
}

export interface GroupMember {
  id: number;
  teacherId?: number;
  studentId?: number;
  teacherName?: string;
  studentName?: string;
  email: string;
  department?: string;
  isOwner: boolean;
}

export interface WorkGroup {
  id: number;
  groupName: string;
  description?: string;
  status: string;
  memberCount: number;
  creatorId: number;
  creatorName?: string;
  createdTime?: string;
  type: 'TEACHER' | 'STUDENT';
  members: GroupMember[];
  departmentId?: number;
  departmentName?: string;
  classId?: number;
  className?: string;
  activeStudentCount?: number;
  inactiveStudentCount?: number;
  activeTeacherCount?: number;
  inactiveTeacherCount?: number;
}

export interface CreateWorkGroupRequest {
  groupName: string;
  description?: string;
  institutionId: number;
  departmentId?: number;
  classId?: number;
  memberIds: number[];
  creatorId: number;
  type: 'TEACHER' | 'STUDENT';
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class WorkGroupService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  // Teacher Group Methods
  getAllTeacherGroups(institutionId: number): Observable<WorkGroup[]> {
    return this.http.get<ApiResponse<any[]>>(
      `${this.API_BASE_URL}/teacher-group/all/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => (response.response || []).map(g => this.mapTeacherGroupToWorkGroup(g))),
      catchError(this.handleError)
    );
  }

  getTeacherGroupById(id: number): Observable<WorkGroup> {
    return this.http.get<ApiResponse<any>>(
      `${this.API_BASE_URL}/teacher-group/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => this.mapTeacherGroupToWorkGroup(response.response)),
      catchError(this.handleError)
    );
  }

  createTeacherGroup(request: CreateWorkGroupRequest): Observable<WorkGroup> {
    return this.http.post<ApiResponse<any>>(
      `${this.API_BASE_URL}/teacher-group/create`,
      {
        groupName: request.groupName,
        description: request.description,
        institutionId: request.institutionId,
        departmentId: request.departmentId,
        memberIds: request.memberIds,
        creatorId: request.creatorId
      },
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => this.mapTeacherGroupToWorkGroup(response.response)),
      catchError(this.handleError)
    );
  }

  updateTeacherGroup(id: number, request: CreateWorkGroupRequest): Observable<WorkGroup> {
    return this.http.put<ApiResponse<any>>(
      `${this.API_BASE_URL}/teacher-group/update/${id}`,
      {
        groupName: request.groupName,
        description: request.description,
        institutionId: request.institutionId,
        departmentId: request.departmentId,
        memberIds: request.memberIds,
        creatorId: request.creatorId
      },
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => this.mapTeacherGroupToWorkGroup(response.response)),
      catchError(this.handleError)
    );
  }

  deleteTeacherGroup(id: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/teacher-group/delete/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(this.handleError)
    );
  }

  // Student Group Methods
  getAllStudentGroups(institutionId: number): Observable<WorkGroup[]> {
    return this.http.get<ApiResponse<any[]>>(
      `${this.API_BASE_URL}/student-group/all/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => (response.response || []).map(g => this.mapStudentGroupToWorkGroup(g))),
      catchError(this.handleError)
    );
  }

  getStudentGroupsByStudentId(studentId: number): Observable<WorkGroup[]> {
    return this.http.get<ApiResponse<any[]>>(
      `${this.API_BASE_URL}/student-group/student/${studentId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => (response.response || []).map(g => this.mapStudentGroupToWorkGroup(g))),
      catchError(this.handleError)
    );
  }

  getStudentGroupById(id: number): Observable<WorkGroup> {
    return this.http.get<ApiResponse<any>>(
      `${this.API_BASE_URL}/student-group/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => this.mapStudentGroupToWorkGroup(response.response)),
      catchError(this.handleError)
    );
  }

  createStudentGroup(request: CreateWorkGroupRequest): Observable<WorkGroup> {
    return this.http.post<ApiResponse<any>>(
      `${this.API_BASE_URL}/student-group/create`,
      {
        groupName: request.groupName,
        description: request.description,
        institutionId: request.institutionId,
        departmentId: request.departmentId,
        classId: request.classId,
        memberIds: request.memberIds,
        creatorId: request.creatorId
      },
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => this.mapStudentGroupToWorkGroup(response.response)),
      catchError(this.handleError)
    );
  }

  updateStudentGroup(id: number, request: CreateWorkGroupRequest): Observable<WorkGroup> {
    return this.http.put<ApiResponse<any>>(
      `${this.API_BASE_URL}/student-group/update/${id}`,
      {
        groupName: request.groupName,
        description: request.description,
        institutionId: request.institutionId,
        departmentId: request.departmentId,
        classId: request.classId,
        memberIds: request.memberIds,
        creatorId: request.creatorId
      },
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => this.mapStudentGroupToWorkGroup(response.response)),
      catchError(this.handleError)
    );
  }

  deleteStudentGroup(id: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/student-group/delete/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(this.handleError)
    );
  }

  leaveStudentGroup(groupId: number, studentId: number): Observable<void> {
    return this.http.post<ApiResponse<void>>(
      `${this.API_BASE_URL}/student-group/leave/${groupId}/student/${studentId}`,
      {},
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(this.handleError)
    );
  }

  private mapTeacherGroupToWorkGroup(group: any): WorkGroup {
    return {
      id: group.id,
      groupName: group.groupName,
      description: group.description,
      status: group.status,
      memberCount: group.memberCount,
      creatorId: group.creatorId,
      createdTime: group.createdTime ? new Date(group.createdTime).toISOString() : undefined,
      type: 'TEACHER',
      departmentId: group.departmentId,
      departmentName: group.departmentName,
      activeTeacherCount: group.activeTeacherCount || 0,
      inactiveTeacherCount: group.inactiveTeacherCount || 0,
      members: (group.members || []).map((m: any) => ({
        id: m.id,
        teacherId: m.teacherId,
        teacherName: m.teacherName,
        email: m.email,
        department: m.department,
        isOwner: m.isOwner
      }))
    };
  }

  private mapStudentGroupToWorkGroup(group: any): WorkGroup {
    return {
      id: group.id,
      groupName: group.groupName,
      description: group.description,
      status: group.status,
      memberCount: group.memberCount,
      creatorId: group.creatorId,
      createdTime: group.createdTime ? new Date(group.createdTime).toISOString() : undefined,
      type: 'STUDENT',
      departmentId: group.departmentId,
      departmentName: group.departmentName,
      classId: group.classId,
      className: group.className,
      activeStudentCount: group.activeStudentCount || 0,
      inactiveStudentCount: group.inactiveStudentCount || 0,
      members: (group.members || []).map((m: any) => ({
        id: m.id,
        studentId: m.studentId,
        studentName: m.studentName,
        email: m.email,
        department: m.department,
        isOwner: m.isOwner
      }))
    };
  }

  private handleError(error: any) {
    let errorMessage = 'An unknown error occurred!';
    if (error.error instanceof ErrorEvent) {
      errorMessage = `Error: ${error.error.message}`;
    } else {
      if (error.status === 403 || error.status === 401) {
        errorMessage = 'Authentication failed. Please log in again.';
      } else if (error.error && error.error.msg) {
        errorMessage = error.error.msg;
      } else {
        errorMessage = `Error Code: ${error.status}\nMessage: ${error.message}`;
      }
    }
    console.error(errorMessage);
    return throwError(() => new Error(errorMessage));
  }
}
