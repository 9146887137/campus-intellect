import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpErrorResponse } from '@angular/common/http';
import { Observable, of, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';
import { Institute } from '../models/institute.model';

export interface InstitutionRegistrationRequest {
  // Institution details
  institutionName: string;
  institutionType: 'SCHOOL' | 'COLLEGE' | 'UNIVERSITY';
  address: string;
  city?: string;
  division?: string;
  region?: string;
  postOffice?: string;
  state?: string;
  country?: string;
  pincode?: string;
  institutionEmail: string;
  phoneNumber: string;
  website?: string;
  principalName?: string;
  principalEmail?: string;
  principalPhone?: string;
  description?: string;
  status: 'ACTIVE' | 'INACTIVE';
  
  // Super Admin details
  superAdminUsername: string;
  superAdminEmail: string;
  superAdminPassword: string;
  superAdminFirstName: string;
  superAdminLastName: string;
}

export interface InstitutionRegistrationResponse {
  institution: Institute;
  superAdmin: any;
  message: string;
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class InstitutionService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  listForRegistration(): Observable<{ id: number; name: string }[]> {
    return this.http.get<ApiResponse<{ id: number; name: string }[]>>(
      `${this.API_BASE_URL}/institution/list`
    ).pipe(
      map(res => res.response || []),
      catchError(() => of([]))
    );
  }

  registerInstitutionWithSuperAdmin(request: InstitutionRegistrationRequest): Observable<InstitutionRegistrationResponse> {
    return this.http.post<ApiResponse<InstitutionRegistrationResponse>>(
      `${this.API_BASE_URL}/institution/register`,
      request
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  getInstitutionById(institutionId: number): Observable<Institute> {
    // Note: The API uses uniqueId, but we have institutionId
    // We'll try to use institutionId as uniqueId (if they match) or get from dashboard
    // For now, we'll use the dashboard endpoint which returns institution data
    return this.http.get<ApiResponse<any>>(
      `${this.API_BASE_URL}/dashboard/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => {
        // Extract institution from dashboard response
        const dashboardData = response.response;
        return dashboardData.institute || dashboardData;
      }),
      catchError(this.handleError)
    );
  }

  updateInstitution(uniqueId: string, institutionData: Partial<Institute>): Observable<Institute> {
    // Backend expects uniqueId, not id
    const updatePayload = {
      uniqueId: uniqueId,
      name: institutionData.name,
      type: institutionData.type,
      address: institutionData.address,
      city: institutionData.city,
      state: institutionData.state,
      country: institutionData.country,
      pincode: institutionData.pincode,
      website: institutionData.website,
      principalName: institutionData.principalName,
      principalEmail: institutionData.principalEmail,
      principalPhone: institutionData.principalPhone,
      status: institutionData.status,
      description: institutionData.description
    };
    
    return this.http.post<ApiResponse<Institute>>(
      `${this.API_BASE_URL}/institution/update`,
      updatePayload,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  private handleError(error: HttpErrorResponse) {
    let errorMessage = 'An unknown error occurred!';
    
    if (error.error instanceof ErrorEvent) {
      errorMessage = `Client Error: ${error.error.message}`;
    } else {
      if (error.status === 0) {
        errorMessage = 'Unable to connect to server. Please ensure the backend is running.';
      } else if (error.status === 403 || error.status === 401) {
        errorMessage = 'Authentication failed.';
      } else if (error.error && error.error.msg) {
        errorMessage = error.error.msg;
      } else if (error.status === 400) {
        errorMessage = 'Invalid registration data. Please check all fields.';
      } else if (error.status === 500) {
        errorMessage = 'Server error. Please try again later.';
      } else {
        errorMessage = `Error Code: ${error.status}\nMessage: ${error.message}`;
      }
    }
    
    return throwError(() => new Error(errorMessage));
  }
}
