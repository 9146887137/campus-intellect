import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface Department {
  id: number;
  uniqueId: string;
  name: string;
  departmentCode: string;
  description?: string;
  institutionId: number;
  institutionName?: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class DepartmentService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  getAllByInstitutionId(institutionId: number): Observable<Department[]> {
    return this.http.get<ApiResponse<Department[]>>(
      `${this.API_BASE_URL}/department/institution/id/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  create(department: any): Observable<Department> {
    return this.http.post<ApiResponse<Department>>(
      `${this.API_BASE_URL}/department/create`,
      department,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  assignTeachers(departmentId: number, teacherIds: number[], hodId?: number): Observable<Department> {
    return this.http.post<ApiResponse<Department>>(
      `${this.API_BASE_URL}/department/assign-teachers`,
      { departmentId, teacherIds, hodId },
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getDepartmentTeachers(departmentId: number): Observable<any[]> {
    return this.http.get<ApiResponse<any[]>>(
      `${this.API_BASE_URL}/department/${departmentId}/teachers`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  generateDepartmentCode(departmentName: string, institutionId: number): Observable<string> {
    return this.http.post<ApiResponse<string>>(
      `${this.API_BASE_URL}/department/generateDepartmentCode`,
      { departmentName, institutionId },
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || ''),
      catchError(this.handleError)
    );
  }

  createWithDetails(request: {
    name: string;
    departmentCode: string;
    description?: string;
    institutionId: number;
    hodId?: number;
    teacherIds?: number[];
    classes?: Array<{
      className: string;
      academicYear: number;
      section: string;
      classType: string;
      description?: string;
      maxStudents?: number;
      classTeacherId?: number;
    }>;
  }): Observable<Department> {
    return this.http.post<ApiResponse<Department>>(
      `${this.API_BASE_URL}/department/create-with-details`,
      request,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  deleteDepartmentByUniqueId(uniqueId: string): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/department/${uniqueId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => undefined),
      catchError(this.handleError)
    );
  }

  private handleError(error: HttpErrorResponse) {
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
