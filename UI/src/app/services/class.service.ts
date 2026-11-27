import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface ClassInfo {
  id: number;
  uniqueId: string;
  className: string;
  academicYear?: number;
  section?: string;
  classType?: string;
  description?: string;
  maxStudents?: number;
  institutionId: number;
  institutionName?: string;
  departmentId?: number;
  departmentName?: string;
  classTeacherId?: number;
  classTeacherName?: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class ClassService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  getAllByInstitutionId(institutionId: number): Observable<ClassInfo[]> {
    return this.http.get<ApiResponse<ClassInfo[]>>(
      `${this.API_BASE_URL}/class/institution/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  getAllByDepartmentId(departmentId: number): Observable<ClassInfo[]> {
    return this.http.get<ApiResponse<ClassInfo[]>>(
      `${this.API_BASE_URL}/class/department/${departmentId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  create(classData: any): Observable<ClassInfo> {
    return this.http.post<ApiResponse<ClassInfo>>(
      `${this.API_BASE_URL}/class/create`,
      classData,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  update(classId: number, classData: any): Observable<ClassInfo> {
    return this.http.put<ApiResponse<ClassInfo>>(
      `${this.API_BASE_URL}/class/update/${classId}`,
      classData,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getById(classId: number): Observable<ClassInfo> {
    return this.http.get<ApiResponse<ClassInfo>>(
      `${this.API_BASE_URL}/class/${classId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  delete(classId: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/class/${classId}`,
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
