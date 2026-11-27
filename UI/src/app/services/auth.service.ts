import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, throwError, BehaviorSubject } from 'rxjs';
import { catchError, map, tap } from 'rxjs/operators';
import { environment } from '../../environments/environment';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  roles: string[];
  userType?: string;
  institutionId?: number;
  departmentId?: number;
  dateOfBirth?: string;
  gender?: string;
  address?: string;
  fatherName?: string;
  bloodGroup?: string;
}

export interface AuthResponse {
  token: string;
  type: string;
  username: string;
  userId?: number;
  needsUpdate?: boolean;
  institutionId?: number;
  institutionName?: string;
  departmentId?: number;
  departmentName?: string;
  firstName?: string;
  lastName?: string;
  roles?: string[];
  studentId?: number;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private API_BASE_URL = environment.apiUrl;
  private tokenKey = 'authToken';
  private institutionKey = 'currentInstitution';
  private currentUserSubject = new BehaviorSubject<string | null>(this.getToken());
  public currentUser$ = this.currentUserSubject.asObservable();

  constructor(private http: HttpClient) {}

  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http.post<ApiResponse<AuthResponse>>(`${this.API_BASE_URL}/auth/login`, credentials)
      .pipe(
        map(response => {
          const authResponse = response.response;
          if (authResponse && authResponse.token) {
            this.setToken(authResponse.token);
            this.currentUserSubject.next(authResponse.token);
            // Store institution and user info
            this.setInstitutionInfo({
              institutionId: authResponse.institutionId,
              institutionName: authResponse.institutionName,
              departmentId: authResponse.departmentId,
              departmentName: authResponse.departmentName,
              userId: authResponse.userId,
              firstName: authResponse.firstName,
              lastName: authResponse.lastName,
              roles: authResponse.roles,
              studentId: authResponse.studentId
            });
          }
          return authResponse;
        }),
        catchError(this.handleError)
      );
  }

  getCurrentInstitutionId(): number | null {
    const info = this.getInstitutionInfo();
    return info?.institutionId || null;
  }

  getCurrentUserId(): number | null {
    const info = this.getInstitutionInfo();
    return info?.userId || null;
  }

  getCurrentDepartmentId(): number | null {
    const info = this.getInstitutionInfo();
    return info?.departmentId || null;
  }

  getCurrentStudentId(): number | null {
    const info = this.getInstitutionInfo();
    return info?.studentId ?? null;
  }

  isStudent(): boolean {
    const info = this.getInstitutionInfo();
    const roles = info?.roles || [];
    return roles.includes('STUDENT');
  }

  /** Teacher, Professor, or HOD - teaching staff with restricted menu */
  isTeacher(): boolean {
    const info = this.getInstitutionInfo();
    const roles = info?.roles || [];
    return roles.includes('TEACHER') || roles.includes('PROFESSOR') || roles.includes('HOD');
  }

  /** HOD - head of department with additional permissions */
  isHod(): boolean {
    const info = this.getInstitutionInfo();
    const roles = info?.roles || [];
    return roles.includes('HOD');
  }

  /** Institute admin or super admin - full access */
  isInstituteAdmin(): boolean {
    const info = this.getInstitutionInfo();
    const roles = info?.roles || [];
    return roles.includes('INSTITUTION_ADMIN') || roles.includes('SUPER_ADMIN') || roles.includes('ADMIN');
  }

  getUserDisplayName(): string {
    const info = this.getInstitutionInfo();
    if (info?.firstName || info?.lastName) {
      return [info.firstName, info.lastName].filter(Boolean).join(' ').trim();
    }
    const token = this.getToken();
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        return payload.username || payload.sub || 'User';
      } catch (e) {}
    }
    return 'User';
  }

  private setInstitutionInfo(info: { institutionId?: number; institutionName?: string; departmentId?: number; departmentName?: string; userId?: number; firstName?: string; lastName?: string; roles?: string[]; studentId?: number }): void {
    if (info) {
      localStorage.setItem(this.institutionKey, JSON.stringify(info));
    }
  }

  getInstitutionInfo(): { institutionId?: number; institutionName?: string; departmentId?: number; departmentName?: string; userId?: number; firstName?: string; lastName?: string; roles?: string[]; studentId?: number } | null {
    const info = localStorage.getItem(this.institutionKey);
    return info ? JSON.parse(info) : null;
  }

  forgotPassword(email: string): Observable<void> {
    return this.http.post<ApiResponse<void>>(`${this.API_BASE_URL}/auth/forgot-password`, { email })
      .pipe(
        map(() => undefined),
        catchError(this.handleError)
      );
  }

  register(userData: RegisterRequest): Observable<any> {
    return this.http.post<ApiResponse<any>>(`${this.API_BASE_URL}/auth/register`, userData)
      .pipe(
        map(response => response.response),
        catchError(this.handleError)
      );
  }

  logout(): void {
    localStorage.removeItem(this.tokenKey);
    localStorage.removeItem(this.institutionKey);
    this.currentUserSubject.next(null);
  }

  getToken(): string | null {
    return localStorage.getItem(this.tokenKey);
  }

  private setToken(token: string): void {
    localStorage.setItem(this.tokenKey, token);
  }

  isAuthenticated(): boolean {
    return !!this.getToken();
  }

  getAuthHeaders(): HttpHeaders {
    const token = this.getToken();
    return new HttpHeaders({
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    });
  }

  private handleError(error: HttpErrorResponse) {
    let errorMessage = 'An unknown error occurred!';
    
    if (error.error instanceof ErrorEvent) {
      errorMessage = `Client Error: ${error.error.message}`;
    } else {
      if (error.status === 0) {
        errorMessage = 'Unable to connect to server. Please ensure the backend is running on http://localhost:8081/campusIntellect';
      } else if (error.status === 403 || error.status === 401) {
        errorMessage = 'Authentication failed. Please check your credentials.';
      } else if (error.error && error.error.msg) {
        errorMessage = error.error.msg;
      } else if (error.error && error.error.errormsg) {
        errorMessage = error.error.errormsg;
      } else if (error.status === 404) {
        errorMessage = 'Endpoint not found. Please check the API URL.';
      } else if (error.status === 500) {
        errorMessage = 'Server error. Please try again later.';
      } else {
        errorMessage = `Error Code: ${error.status}\nMessage: ${error.message}`;
      }
    }
    
    console.error('Auth Service Error:', {
      status: error.status,
      message: error.message,
      error: error.error,
      url: error.url
    });
    
    return throwError(() => new Error(errorMessage));
  }
}
