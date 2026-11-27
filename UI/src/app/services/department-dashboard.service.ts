import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, of, throwError } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { AuthService } from './auth.service';

export interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

// Admission Dashboard Interfaces
export interface AdmissionStatusChart {
  pending: number;
  inProgress: number;
  completed: number;
  rejected: number;
  pendingPercentage: number;
  inProgressPercentage: number;
  completedPercentage: number;
  rejectedPercentage: number;
}

export interface StudentProgress {
  studentId: number;
  studentCode: string;
  studentName: string;
  email: string;
  phoneNumber: string;
  registrationDate: string;
  personalDetailsComplete: boolean;
  educationDetailsComplete: boolean;
  documentDetailsComplete: boolean;
  feesDetailsComplete: boolean;
  completedSteps: number;
  totalSteps: number;
  progressPercentage: number;
  currentStage: string;
  departmentName: string;
  className: string;
  daysSinceRegistration: number;
}

export interface AdmissionDashboard {
  totalRegistrations: number;
  pendingAdmissions: number;
  inProgressAdmissions: number;
  completedAdmissions: number;
  rejectedAdmissions: number;
  statusChart: AdmissionStatusChart;
  inProgressStudents: StudentProgress[];
  recentActivities: any[];
  departmentStats: any[];
  weeklyTrends: any[];
  monthlyTrends: any[];
}

// Recent Activity (generic across admission, fees, document dashboards)
export type ActivityDashboardType = 'ADMISSION' | 'FEES' | 'DOCUMENT';
export interface RecentActivity {
  id: number;
  activityType: string;
  dashboardType: ActivityDashboardType;
  title: string;
  description: string;
  entityId?: number;
  entityType?: string;
  referenceId?: string;
  actorName?: string;
  actorInitials?: string;
  createdTime: string;
  createdTimeFormatted?: string;
}

// Accounting Dashboard Interfaces
export interface PaymentModeStats {
  paymentMode: string;
  count: number;
  totalAmount: number;
  percentage: number;
}

export interface FeeTypeStats {
  feeType: string;
  count: number;
  totalAmount: number;
  collectedAmount: number;
  pendingAmount: number;
  collectionPercentage: number;
}

export interface AccountingDashboard {
  totalFeesAmount: number;
  collectedFeesAmount: number;
  pendingFeesAmount: number;
  partialFeesAmount: number;
  refundedFeesAmount: number;
  totalFeeRecords: number;
  paidFeeRecords: number;
  pendingFeeRecords: number;
  partialFeeRecords: number;
  collectionPercentage: number;
  pendingPercentage: number;
  paymentModeStats: PaymentModeStats[];
  feeTypeStats: FeeTypeStats[];
  departmentFeesStats: any[];
  recentTransactions: any[];
  monthlyCollectionTrends: any[];
  weeklyCollectionTrends: any[];
  overdueFees: any[];
  totalOverdueAmount: number;
  overdueCount: number;
}

// Document Verification Dashboard Interfaces
export interface DocumentStatusChart {
  verified: number;
  pending: number;
  rejected: number;
  expired: number;
  verifiedPercentage: number;
  pendingPercentage: number;
  rejectedPercentage: number;
  expiredPercentage: number;
}

export interface DocumentVerificationDashboard {
  totalDocuments: number;
  verifiedDocuments: number;
  pendingVerification: number;
  rejectedDocuments: number;
  expiredDocuments: number;
  statusChart: DocumentStatusChart;
  documentTypeStats: any[];
  pendingDocuments: any[];
  departmentStats: any[];
  recentVerifications: any[];
  weeklyTrends: any[];
  monthlyTrends: any[];
  expiringSoon: any[];
  expiringSoonCount: number;
}

@Injectable({
  providedIn: 'root'
})
export class DepartmentDashboardService {
  private API_BASE_URL = 'http://localhost:8081/campusIntellect';

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  private getAuthHeaders(): HttpHeaders {
    const token = this.authService.getToken();
    return new HttpHeaders({
      'Authorization': `Bearer ${token}`,
      'Content-Type': 'application/json'
    });
  }

  private handleError(error: any): Observable<never> {
    console.error('API Error:', error);
    return throwError(() => error);
  }

  // Admission Dashboard
  getAdmissionDashboard(institutionId: number): Observable<AdmissionDashboard> {
    const url = `${this.API_BASE_URL}/admission-dashboard/${institutionId}`;
    console.log('Fetching admission dashboard from:', url);
    
    return this.http.get<ApiResponse<AdmissionDashboard>>(
      url,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => {
        console.log('Raw API response:', response);
        // Handle both wrapped and direct responses
        if (response && response.response) {
          return response.response;
        } else if (response && (response as any).totalRegistrations !== undefined) {
          // Direct response without wrapper
          return response as any;
        }
        throw new Error('Invalid response format');
      }),
      catchError(error => {
        console.error('Error in getAdmissionDashboard:', error);
        if (error.error) {
          console.error('Error details:', error.error);
        }
        return this.handleError(error);
      })
    );
  }

  // Accounting Dashboard
  getAccountingDashboard(institutionId: number): Observable<AccountingDashboard> {
    const url = `${this.API_BASE_URL}/accounting-dashboard/${institutionId}`;
    console.log('Fetching accounting dashboard from:', url);
    
    return this.http.get<ApiResponse<AccountingDashboard>>(
      url,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => {
        console.log('Raw API response:', response);
        // Handle both wrapped and direct responses
        if (response && response.response) {
          return response.response;
        } else if (response && (response as any).totalFeesAmount !== undefined) {
          // Direct response without wrapper
          return response as any;
        }
        throw new Error('Invalid response format');
      }),
      catchError(error => {
        console.error('Error in getAccountingDashboard:', error);
        if (error.error) {
          console.error('Error details:', error.error);
        }
        return this.handleError(error);
      })
    );
  }

  // Recent Activities (last 7 days, optional dashboard filter)
  getRecentActivities(institutionId: number, dashboardType?: ActivityDashboardType): Observable<RecentActivity[]> {
    let url = `${this.API_BASE_URL}/recent-activity/${institutionId}`;
    if (dashboardType) {
      url += `?dashboardType=${dashboardType}`;
    }
    return this.http.get<ApiResponse<RecentActivity[]>>(url, { headers: this.getAuthHeaders() }).pipe(
      map(response => (response?.response ?? []) as RecentActivity[]),
      catchError(() => of([]))
    );
  }

  // Document Verification Dashboard
  getDocumentVerificationDashboard(institutionId: number): Observable<DocumentVerificationDashboard> {
    const url = `${this.API_BASE_URL}/document-verification-dashboard/${institutionId}`;
    console.log('Fetching document verification dashboard from:', url);
    
    return this.http.get<ApiResponse<DocumentVerificationDashboard>>(
      url,
      { headers: this.getAuthHeaders() }
    ).pipe(
      map(response => {
        console.log('Raw API response:', response);
        // Handle both wrapped and direct responses
        if (response && response.response) {
          return response.response;
        } else if (response && (response as any).totalDocuments !== undefined) {
          // Direct response without wrapper
          return response as any;
        }
        throw new Error('Invalid response format');
      }),
      catchError(error => {
        console.error('Error in getDocumentVerificationDashboard:', error);
        if (error.error) {
          console.error('Error details:', error.error);
        }
        return this.handleError(error);
      })
    );
  }
}
