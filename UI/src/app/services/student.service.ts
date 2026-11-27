import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface StudentRequest {
  id?: number;
  uniqueId?: string;
  institutionId: number;
  departmentId?: number;
  classId?: number;
  studentId: string;
  firstName: string;
  lastName: string;
  middleName?: string;
  email?: string;
  phoneNumber?: string;
  dateOfBirth: string;
  gender: string;
  address: string;
  city?: string;
  state?: string;
  pincode?: string;
  fatherName: string;
  motherName?: string;
  fatherPhone?: string;
  bloodGroup: string;
  status: string;
  aadharNumber?: string;
  aadharName?: string;
  aadharDateOfBirth?: string;
  aadharAddress?: string;
}

export interface StudentResponse {
  id: number;
  uniqueId: string;
  institutionId: number;
  institutionName?: string;
  departmentId?: number;
  departmentName?: string;
  classId?: number;
  className?: string;
  studentId: string;
  firstName: string;
  lastName: string;
  middleName?: string;
  email?: string;
  phoneNumber?: string;
  dateOfBirth: string;
  gender: string;
  address: string;
  city?: string;
  state?: string;
  pincode?: string;
  fatherName: string;
  motherName?: string;
  fatherPhone?: string;
  bloodGroup: string;
  status: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class StudentService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) { }

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  create(student: StudentRequest): Observable<StudentResponse> {
    return this.http.post<ApiResponse<StudentResponse>>(
      `${this.API_BASE_URL}/student/create`,
      student,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  update(id: number, student: StudentRequest): Observable<StudentResponse> {
    return this.http.put<ApiResponse<StudentResponse>>(
      `${this.API_BASE_URL}/student/update/${id}`,
      student,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getCurrentProfile(): Observable<StudentResponse> {
    return this.http.get<ApiResponse<StudentResponse>>(
      `${this.API_BASE_URL}/student/me`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getById(id: number): Observable<StudentResponse> {
    return this.http.get<ApiResponse<StudentResponse>>(
      `${this.API_BASE_URL}/student/${id}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getAll(institutionId?: number): Observable<StudentResponse[]> {
    // Use dynamic institution ID from auth service if not provided
    const currentInstitutionId = institutionId || this.authService.getCurrentInstitutionId();
    if (!currentInstitutionId) {
      return throwError(() => new Error('No institution ID available. Please login again.'));
    }

    const url = `${this.API_BASE_URL}/student/institution/${currentInstitutionId}`;
    return this.http.get<ApiResponse<StudentResponse[]>>(
      url,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  getAllByClassId(classId: number): Observable<StudentResponse[]> {
    return this.http.get<ApiResponse<StudentResponse[]>>(
      `${this.API_BASE_URL}/student/class/${classId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  getAllByDepartmentId(institutionId: number, departmentId: number): Observable<StudentResponse[]> {
    return this.http.get<ApiResponse<StudentResponse[]>>(
      `${this.API_BASE_URL}/student/institution/${institutionId}/department/${departmentId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  search(filter: any, orderBy?: string, offset: number = 0, limit: number = 100): Observable<StudentResponse[]> {
    const params: any = { offset, limit };
    if (orderBy) params.orderBy = orderBy;

    return this.http.post<ApiResponse<StudentResponse[]>>(
      `${this.API_BASE_URL}/student/search`,
      filter,
      { headers: this.getAuthHeaders(), params }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  delete(id: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/student/${id}`,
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
