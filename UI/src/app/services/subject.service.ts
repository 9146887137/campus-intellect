import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface Subject {
  id: number;
  uniqueId: string;
  subjectName: string;
  subjectCode: string;
  academicType: 'ANNUAL' | 'SEMESTER_WISE';
  description?: string;
  credits?: number;
  maxMarks?: number;
  classId: number;
  className?: string;
  subjectTeacherId?: number;
  subjectTeacherName?: string;
}

export interface SubjectRequest {
  classId: number;
  subjectName: string;
  subjectCode: string;
  academicType: 'ANNUAL' | 'SEMESTER_WISE';
  description?: string;
  credits?: number;
  maxMarks?: number;
  subjectTeacherId?: number;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class SubjectService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  create(subject: SubjectRequest): Observable<Subject> {
    return this.http.post<ApiResponse<Subject>>(
      `${this.API_BASE_URL}/subject/create`,
      subject,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  update(subjectId: number, subject: SubjectRequest): Observable<Subject> {
    return this.http.put<ApiResponse<Subject>>(
      `${this.API_BASE_URL}/subject/update/${subjectId}`,
      subject,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getById(subjectId: number): Observable<Subject> {
    return this.http.get<ApiResponse<Subject>>(
      `${this.API_BASE_URL}/subject/${subjectId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getAllByClassId(classId: number): Observable<Subject[]> {
    return this.http.get<ApiResponse<Subject[]>>(
      `${this.API_BASE_URL}/subject/class/${classId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
      catchError(this.handleError)
    );
  }

  delete(subjectId: number): Observable<void> {
    return this.http.delete<ApiResponse<void>>(
      `${this.API_BASE_URL}/subject/${subjectId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(() => void 0),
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
