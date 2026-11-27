import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface TeacherRequest {
  firstName: string;
  lastName: string;
  middleName?: string;
  email: string;
  phoneNumber: number;
  dateOfBirth: string; // ISO date string
  gender: 'MALE' | 'FEMALE' | 'OTHER';
  address: string;
  city?: string;
  state?: string;
  pincode?: string;
  status: 'ACTIVE' | 'INACTIVE' | 'RETIRED' | 'RESIGNED' | 'SUSPENDED';
  type: 'HOD' | 'PROFESSOR' | 'LECTURER' | 'OTHER';
  qualification?: string;
  specialization?: string;
  experience?: string;
  institutionId: number;
  departmentId?: number;
  departmentUniqueId?: string; // Required by backend for department lookup
}

export interface TeacherResponse {
  id: number;
  uniqueId: string;
  teacherId: string;
  firstName: string;
  lastName: string;
  middleName?: string;
  email: string;
  phoneNumber: number;
  dateOfBirth: string;
  gender: string;
  address: string;
  city?: string;
  state?: string;
  pincode?: string;
  status: string;
  type: string;
  qualification?: string;
  specialization?: string;
  experience?: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class TeacherService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  create(teacher: TeacherRequest): Observable<TeacherResponse> {
    // Transform the request to match backend format
    // Backend expects Teacher entity with nested institution and department objects
    const requestBody: any = {
      firstName: teacher.firstName,
      lastName: teacher.lastName,
      middleName: teacher.middleName || null,
      email: teacher.email,
      phoneNumber: teacher.phoneNumber,
      dateOfBirth: teacher.dateOfBirth,
      gender: teacher.gender,
      address: teacher.address,
      city: teacher.city || null,
      state: teacher.state || null,
      pincode: teacher.pincode || null,
      status: teacher.status,
      type: teacher.type,
      qualification: teacher.qualification || null,
      specialization: teacher.specialization || null,
      experience: teacher.experience || null,
      institution: {
        id: teacher.institutionId
      }
    };

    // Department is optional - teachers can be created without department and assigned later
    // Only include department if provided
    if (teacher.departmentId && teacher.departmentUniqueId) {
      requestBody.department = {
        uniqueId: teacher.departmentUniqueId,
        id: teacher.departmentId
      };
    }
    // If no department provided, backend will create teacher without department

    return this.http.post<ApiResponse<TeacherResponse>>(
      `${this.API_BASE_URL}/teacher/create`,
      requestBody,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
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
      } else if (error.error && error.error.message) {
        errorMessage = error.error.message;
      } else {
        errorMessage = `Error Code: ${error.status}\nMessage: ${error.message}`;
      }
    }
    console.error(errorMessage);
    return throwError(() => new Error(errorMessage));
  }
}
