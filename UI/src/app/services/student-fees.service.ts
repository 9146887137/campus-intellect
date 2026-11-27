import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { map, catchError } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

export interface StudentFeeItem {
  id: number;
  studentId: number;
  studentCode: string;
  studentName: string;
  feeType: string;
  feeName: string;
  amount: number;
  paidAmount: number;
  dueAmount: number;
  dueDate?: string;
  paymentStatus: string;
  academicYear?: number;
  semester?: string;
  paymentDate?: string;
  paymentMode?: string;
  transactionId?: string;
  receiptNumber?: string;
}

export interface RecordPaymentRequest {
  paidAmount: number;
  paymentDate: string;
  paymentMode?: string;
  transactionId?: string;
  receiptNumber?: string;
  remarks?: string;
  nextDueDate?: string;
}

export interface CreateFeeRequest {
  institutionId: number;
  departmentId: number;
  classId?: number | null;
  feeType: string;
  feeName: string;
  amount: number;
  dueDate?: string | null;
  academicYear?: number | null;
  semester?: string | null;
  sendReminder?: boolean;
}

export interface PaymentOrderResponse {
  razorpayOrderId: string;
  amountInPaise: number;
  currency: string;
  keyId: string;
  feeId: number;
  feeName: string;
  studentName: string;
  institutionName: string;
  institutionUpiId?: string;
}

export interface PaymentVerifyRequest {
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface CreateFeeResponse {
  feesCreated: number;
  studentsNotified: number;
  departmentName?: string;
  className?: string;
  feeName?: string;
}

interface ApiResponse<T> {
  response: T;
  status: number;
  msg: string;
}

@Injectable({ providedIn: 'root' })
export class StudentFeesService {
  private baseUrl = `${environment.apiUrl}/student-fees`;

  constructor(
    private http: HttpClient,
    private authService: AuthService
  ) {}

  getMyFees(): Observable<StudentFeeItem[]> {
    const headers = this.authService.getAuthHeaders();
    return this.http
      .get<ApiResponse<StudentFeeItem[]>>(`${this.baseUrl}/me`, {
        headers
      })
      .pipe(
        map(res => (res?.response) ?? []),
        catchError(() => of([]))
      );
  }

  getPayableFees(institutionId: number): Observable<StudentFeeItem[]> {
    return this.http
      .get<ApiResponse<StudentFeeItem[]>>(`${this.baseUrl}/institution/${institutionId}/payable`)
      .pipe(
        map(res => (res?.response) ?? []),
        catchError(() => of([]))
      );
  }

  recordPayment(feeId: number, request: RecordPaymentRequest): Observable<StudentFeeItem> {
    return this.http
      .post<ApiResponse<StudentFeeItem>>(`${this.baseUrl}/${feeId}/record-payment`, request)
      .pipe(
        map(res => res.response),
        catchError(err => {
          throw new Error(err?.error?.msg || err?.message || 'Failed to record payment');
        })
      );
  }

  createPaymentOrder(feeId: number): Observable<PaymentOrderResponse> {
    const headers = this.authService.getAuthHeaders();
    return this.http
      .post<ApiResponse<PaymentOrderResponse>>(`${this.baseUrl}/${feeId}/create-payment-order`, {}, { headers })
      .pipe(
        map(res => res.response),
        catchError(err => { throw new Error(err?.error?.msg || 'Failed to create payment order'); })
      );
  }

  verifyPayment(feeId: number, request: PaymentVerifyRequest): Observable<StudentFeeItem> {
    const headers = this.authService.getAuthHeaders();
    return this.http
      .post<ApiResponse<StudentFeeItem>>(`${this.baseUrl}/${feeId}/verify-payment`, request, { headers })
      .pipe(
        map(res => res.response),
        catchError(err => { throw new Error(err?.error?.msg || 'Payment verification failed'); })
      );
  }

  createFeeForDeptAndClass(request: CreateFeeRequest): Observable<CreateFeeResponse> {
    const headers = this.authService.getAuthHeaders();
    const body = {
      ...request,
      classId: request.classId || null,
      dueDate: request.dueDate || null,
      academicYear: request.academicYear ?? new Date().getFullYear(),
      semester: request.semester || null,
      sendReminder: request.sendReminder !== false
    };
    return this.http
      .post<ApiResponse<CreateFeeResponse>>(`${this.baseUrl}/create-bulk`, body, { headers })
      .pipe(
        map(res => res.response!),
        catchError(err => {
          throw new Error(err?.error?.msg || err?.message || 'Failed to create fees');
        })
      );
  }
}
