import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface EducationDetailsDto {
  id?: number;
  educationType: string;
  boardUniversity: string;
  institutionName: string;
  passingYear?: number;
  percentage?: number;
  cgpa?: number;
  marksObtained?: number;
  totalMarks?: number;
  rollNumber?: string;
  certificateNumber?: string;
  subjects?: string;
  remarks?: string;
}

export interface DocumentDetailsDto {
  id?: number;
  documentType: string;
  documentName: string;
  filePath?: string;
  fileSize?: number;
  mimeType?: string;
  originalFileName?: string;
  remarks?: string;
  expiryDate?: string;
}

export interface FeesDetailsDto {
  id?: number;
  feeType: string;
  feeName: string;
  amount: number;
  discountAmount?: number;
  discountPercentage?: number;
  finalAmount: number;
  paymentStatus?: string;
  paidAmount?: number;
  dueAmount?: number;
  dueDate?: string;
  paymentDate?: string;
  paymentMode?: string; // CASH, CHEQUE, ONLINE, UPI, CARD, BANK_TRANSFER
  transactionId?: string;
  receiptNumber?: string;
  academicYear?: number;
  semester?: string;
  remarks?: string;
  isRefundable?: boolean;
}

export interface StudentEnrollmentResponse {
  studentId: number;
  studentUniqueId: string;
  studentCode: string;
  registrationStatus: string;
  registrationDate?: string;
  registrationExpiryDate?: string;
  personalDetailsComplete: boolean;
  educationDetailsComplete: boolean;
  documentDetailsComplete: boolean;
  feesDetailsComplete: boolean;
  completedSteps: number;
  totalSteps: number;
  message?: string;
  personalDetails?: any;
  educationDetails?: EducationDetailsDto[];
  documentDetails?: DocumentDetailsDto[];
  feesDetails?: FeesDetailsDto[];
}

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({
  providedIn: 'root'
})
export class StudentEnrollmentService {
  private API_BASE_URL = environment.apiUrl;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) { }

  private getAuthHeaders(): HttpHeaders {
    return this.authService.getAuthHeaders();
  }

  saveAcademicDetails(studentId: number, educationDetails: EducationDetailsDto[]): Observable<StudentEnrollmentResponse> {
    return this.http.post<ApiResponse<StudentEnrollmentResponse>>(
      `${this.API_BASE_URL}/student-enrollment/academic-details/${studentId}`,
      educationDetails,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  saveDocumentDetails(studentId: number, documentDetails: DocumentDetailsDto[]): Observable<StudentEnrollmentResponse> {
    return this.http.post<ApiResponse<StudentEnrollmentResponse>>(
      `${this.API_BASE_URL}/student-enrollment/document-details/${studentId}`,
      documentDetails,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  saveFeesDetails(studentId: number, feesDetails: FeesDetailsDto[]): Observable<StudentEnrollmentResponse> {
    return this.http.post<ApiResponse<StudentEnrollmentResponse>>(
      `${this.API_BASE_URL}/student-enrollment/fees-details/${studentId}`,
      feesDetails,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getEnrollmentProgress(studentId: number): Observable<StudentEnrollmentResponse> {
    return this.http.get<ApiResponse<StudentEnrollmentResponse>>(
      `${this.API_BASE_URL}/student-enrollment/progress/${studentId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getNextIncompleteStage(studentId: number): Observable<string> {
    return this.http.get<ApiResponse<string>>(
      `${this.API_BASE_URL}/student-enrollment/next-stage/${studentId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  completeEnrollment(studentId: number): Observable<StudentEnrollmentResponse> {
    return this.http.put<ApiResponse<StudentEnrollmentResponse>>(
      `${this.API_BASE_URL}/student-enrollment/complete/${studentId}`,
      null,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response),
      catchError(this.handleError)
    );
  }

  getInProgressEnrollments(institutionId: number): Observable<StudentEnrollmentResponse[]> {
    return this.http.get<ApiResponse<StudentEnrollmentResponse[]>>(
      `${this.API_BASE_URL}/student-enrollment/in-progress/${institutionId}`,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => response.response || []),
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
