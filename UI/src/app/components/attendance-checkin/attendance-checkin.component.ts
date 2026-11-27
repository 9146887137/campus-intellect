import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AttendanceService } from '../../services/attendance.service';
import { StudentService, StudentResponse } from '../../services/student.service';
import { AuthService } from '../../services/auth.service';
import { ToastService } from '../../services/toast.service';

type QrType = 'STUDENT' | 'SESSION';

@Component({
  selector: 'app-attendance-checkin',
  templateUrl: './attendance-checkin.component.html',
  styleUrls: ['./attendance-checkin.component.scss']
})
export class AttendanceCheckInComponent implements OnInit {
  payload: string | null = null;
  qrType: QrType | null = null;
  studentId: number | null = null;
  sessionId: number | null = null;
  studentName: string | null = null;
  students: StudentResponse[] = [];
  attendanceDate = '';
  checkInCode = '';
  selectedStudentId: number | null = null;
  otp = '';
  otpSent = false;
  loading = false;
  success = false;
  error: string | null = null;
  institutionId: number | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private attendanceService: AttendanceService,
    private studentService: StudentService,
    private authService: AuthService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.route.queryParams.subscribe(params => {
      const p = params['p'];
      if (!p) {
        this.error = 'Invalid or missing QR data. Please scan a valid attendance QR.';
        return;
      }
      try {
        this.payload = decodeURIComponent(String(p));
      } catch {
        this.payload = String(p);
      }
      this.parsePayload();
      if (this.qrType === 'SESSION') {
        this.loadStudentsForSession();
      }
    });
  }

  private getCheckInCode(obj: { t?: string; s?: number; i?: number; d?: string }): string {
    const type = obj.t === 'STUDENT' ? 'S' : 'L';
    const id = obj.s || 0;
    const date = (obj.d || '').replace(/-/g, '');
    return `${type}-${id}-${date}`;
  }

  private base64Decode(str: string): string {
    let s = str.replace(/-/g, '+').replace(/_/g, '/');
    const pad = s.length % 4;
    if (pad) s += '='.repeat(4 - pad);
    return atob(s);
  }

  private parsePayload(): void {
    if (!this.payload) return;
    try {
      const parts = this.payload.split('.');
      if (parts.length < 1) {
        this.error = 'Invalid QR format';
        return;
      }
      const jsonStr = this.base64Decode(parts[0]);
      const obj = JSON.parse(jsonStr);
      this.qrType = obj.t === 'STUDENT' ? 'STUDENT' : obj.t === 'SESSION' ? 'SESSION' : null;
      if (this.qrType === 'STUDENT' && obj.s) {
        this.studentId = Number(obj.s);
      }
      if (this.qrType === 'SESSION' && obj.s) {
        this.sessionId = Number(obj.s);
      }
      this.attendanceDate = obj.d || '';
      this.checkInCode = this.getCheckInCode(obj);
      if (!this.qrType) {
        this.error = 'Unknown QR type';
      }
    } catch {
      this.error = 'Invalid QR data';
    }
  }

  private loadStudentsForSession(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    if (!this.institutionId) return;
    if (this.sessionId) {
      this.attendanceService.getSession(this.sessionId).subscribe({
        next: (session) => {
          if (session.classId) {
            this.studentService.getAllByClassId(session.classId).subscribe({
              next: (s) => { this.students = s; },
              error: () => { this.students = []; }
            });
          } else {
            this.studentService.getAll(this.institutionId!).subscribe({
              next: (s) => { this.students = s; },
              error: () => { this.students = []; }
            });
          }
        },
        error: () => {
          this.studentService.getAll(this.institutionId!).subscribe({
            next: (s) => { this.students = s; },
            error: () => { this.students = []; }
          });
        }
      });
    } else {
      this.studentService.getAll(this.institutionId).subscribe({
        next: (s) => { this.students = s; },
        error: () => { this.students = []; }
      });
    }
  }

  sendOtp(): void {
    const sid = this.qrType === 'STUDENT' ? this.studentId : this.selectedStudentId;
    if (sid == null) {
      this.toastService.showError('Please select yourself first');
      return;
    }
    this.loading = true;
    this.error = null;
    this.attendanceService.sendOtp(sid).subscribe({
      next: () => {
        this.otpSent = true;
        this.loading = false;
        this.toastService.showSuccess('OTP sent to your registered mobile');
      },
      error: (err) => {
        this.error = err?.error?.msg || 'Failed to send OTP';
        this.loading = false;
      }
    });
  }

  submit(): void {
    if (!this.payload) return;
    const method = this.qrType === 'STUDENT' ? 'STAFF_SCAN' : 'STUDENT_SCAN';
    const sid = this.qrType === 'STUDENT' ? this.studentId : this.selectedStudentId;
    if (sid == null) {
      this.toastService.showError('Please select yourself');
      return;
    }
    if (this.qrType === 'SESSION' && (!this.otp || this.otp.trim().length < 6)) {
      this.toastService.showError('Enter the 6-digit OTP received on your mobile');
      return;
    }
    this.loading = true;
    this.error = null;
    this.attendanceService.checkIn({
      qrPayload: this.payload,
      studentId: sid,
      scanMethod: method,
      deviceInfo: navigator.userAgent,
      otp: this.qrType === 'SESSION' ? this.otp.trim() : undefined
    }).subscribe({
      next: () => {
        this.success = true;
        this.loading = false;
        this.toastService.showSuccess('Attendance recorded!');
      },
      error: (err) => {
        this.error = err?.error?.msg || 'Check-in failed';
        this.loading = false;
      }
    });
  }

  goToDashboard(): void {
    this.router.navigateByUrl('/attendance/dashboard');
  }

  goToLogin(): void {
    this.router.navigateByUrl('/login');
  }
}
