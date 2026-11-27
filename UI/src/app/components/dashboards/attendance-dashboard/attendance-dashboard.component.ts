import { Component, OnInit, OnDestroy } from '@angular/core';
import { environment } from '../../../../environments/environment';
import { AttendanceService, StudentQrResponse, SessionQrResponse, AttendanceSession, AttendanceReport, DailyAttendanceCount } from '../../../services/attendance.service';
import { StudentService, StudentResponse } from '../../../services/student.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { AiChatService } from '../../../services/ai-chat.service';
import { Html5Qrcode } from 'html5-qrcode';
// @ts-ignore - qrcode module resolution
import * as QRCode from 'qrcode';
import { ChartConfiguration, ChartData, ChartType } from 'chart.js';

type TabId = 'overview' | 'student-qr' | 'session-qr' | 'scan' | 'reports';

@Component({
  selector: 'app-attendance-dashboard',
  templateUrl: './attendance-dashboard.component.html',
  styleUrls: ['./attendance-dashboard.component.scss']
})
export class AttendanceDashboardComponent implements OnInit, OnDestroy {
  activeTab: TabId = 'overview';
  loading = false;
  error: string | null = null;

  // Overview
  sessions: AttendanceSession[] = [];
  students: StudentResponse[] = [];
  /** Per-session: class students + attended today */
  sessionStats: Map<number, { total: number; present: number; attended: AttendanceReport[]; classStudents: StudentResponse[] }> = new Map();
  expandedSessionId: number | null = null;

  // Student QR
  selectedStudentId: number | null = null;
  studentQr: StudentQrResponse | null = null;
  studentQrDataUrl: string | null = null;

  // Session QR
  selectedSessionId: number | null = null;
  sessionQr: SessionQrResponse | null = null;
  sessionQrDataUrl: string | null = null;

  // Scan
  scanner: Html5Qrcode | null = null;
  isScanning = false;
  scanResult: string | null = null;
  manualPayload = '';
  manualStudentId: number | null = null;
  scanMethod: 'STUDENT_SCAN' | 'STAFF_SCAN' = 'STUDENT_SCAN';

  // Reports
  reportType: 'student' | 'session' = 'student';
  reportStudentId: number | null = null;
  reportSessionId: number | null = null;
  reportStartDate = '';
  reportEndDate = '';
  reportDate = '';
  reportData: AttendanceReport | AttendanceReport[] | null = null;
  /** Student report returns list; session report returns list */
  studentReportRecords: AttendanceReport[] = [];
  reportLoaded = false;

  institutionId: number | null = null;

  /** For mobile scanning: when on localhost, set your machine IP (e.g. http://192.168.29.150:4200) */
  mobileBaseUrl = '';

  // Quick QR modal (from Overview)
  showQrModal = false;
  qrModalSession: AttendanceSession | null = null;
  qrModalSessionId: number | null = null;
  qrModalDataUrl: string | null = null;
  qrModalAttended: AttendanceReport[] = [];

  // Create Session
  showCreateSession = false;
  createSessionName = '';
  createSessionDesc = '';
  createSessionLocation = '';
  createSessionClassId: number | null = null;
  classes: ClassInfo[] = [];

  // Analytics
  analyticsClassFilter: number | null = null;

  // Pie Chart
  pieChartType: ChartType = 'pie';
  pieChartData: ChartData<'pie'> = {
    labels: ['Present', 'Absent'],
    datasets: [{
      data: [0, 0],
      backgroundColor: ['#10b981', '#e5e7eb'],
      hoverBackgroundColor: ['#059669', '#d1d5db']
    }]
  };
  pieChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { position: 'bottom' }
    }
  };

  // Column chart (monthly attendance)
  monthlyChartMonth = '';
  monthlyChartYear = '';
  monthlyAttendanceData: DailyAttendanceCount[] = [];
  barChartType: ChartType = 'bar';
  barChartData: ChartData<'bar'> = {
    labels: [],
    datasets: [{ label: 'Attendance', data: [], backgroundColor: '#4F46E5' }]
  };
  barChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    scales: {
      y: { beginAtZero: true }
    },
    plugins: { legend: { display: false } }
  };

  private refreshInterval: any;
  aiReportText = '';
  aiReportLoading = false;

  constructor(
    private attendanceService: AttendanceService,
    private studentService: StudentService,
    private classService: ClassService,
    private authService: AuthService,
    private toastService: ToastService,
    private aiChatService: AiChatService
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.mobileBaseUrl = localStorage.getItem('attendanceMobileBaseUrl') || environment.mobileBaseUrl || '';
    this.initDates();
    this.initMonthlyChart();
    this.loadSessions();
    this.loadStudents();
    this.loadClasses();
    this.startAutoRefresh();
  }

  ngOnDestroy(): void {
    this.stopScanner();
    this.stopAutoRefresh();
  }

  private startAutoRefresh(): void {
    this.refreshInterval = setInterval(() => {
      if (this.activeTab === 'overview' && this.sessions.length) {
        this.loadSessionStats();
      }
    }, 30000);
  }

  private stopAutoRefresh(): void {
    if (this.refreshInterval) {
      clearInterval(this.refreshInterval);
      this.refreshInterval = null;
    }
  }

  private initMonthlyChart(): void {
    const d = new Date();
    this.monthlyChartYear = String(d.getFullYear());
    this.monthlyChartMonth = String(d.getMonth() + 1).padStart(2, '0');
    this.loadMonthlyAttendance();
  }

  loadMonthlyAttendance(): void {
    if (!this.institutionId || !this.monthlyChartYear || !this.monthlyChartMonth) return;
    const year = parseInt(this.monthlyChartYear, 10);
    const month = parseInt(this.monthlyChartMonth, 10);
    const start = `${year}-${this.monthlyChartMonth}-01`;
    const lastDay = new Date(year, month, 0).getDate();
    const end = `${year}-${this.monthlyChartMonth}-${String(lastDay).padStart(2, '0')}`;
    this.attendanceService.getMonthlyAttendance(this.institutionId, start, end).subscribe({
      next: (data) => {
        this.monthlyAttendanceData = data;
        this.updateBarChart();
      },
      error: () => { this.monthlyAttendanceData = []; this.updateBarChart(); }
    });
  }

  private updateBarChart(): void {
    const map = new Map<string, number>();
    this.monthlyAttendanceData.forEach(d => map.set(d.date, d.count));
    const year = parseInt(this.monthlyChartYear, 10);
    const month = parseInt(this.monthlyChartMonth, 10);
    const days = new Date(year, month, 0).getDate();
    const labels: string[] = [];
    const data: number[] = [];
    for (let d = 1; d <= days; d++) {
      const dateStr = `${year}-${this.monthlyChartMonth}-${String(d).padStart(2, '0')}`;
      labels.push(String(d));
      data.push(map.get(dateStr) || 0);
    }
    this.barChartData = {
      labels,
      datasets: [{ label: 'Attendance', data, backgroundColor: '#4F46E5' }]
    };
  }

  get monthOptions(): { value: string; label: string }[] {
    return [
      { value: '01', label: 'January' }, { value: '02', label: 'February' }, { value: '03', label: 'March' },
      { value: '04', label: 'April' }, { value: '05', label: 'May' }, { value: '06', label: 'June' },
      { value: '07', label: 'July' }, { value: '08', label: 'August' }, { value: '09', label: 'September' },
      { value: '10', label: 'October' }, { value: '11', label: 'November' }, { value: '12', label: 'December' }
    ];
  }

  get yearOptions(): number[] {
    const y = new Date().getFullYear();
    return [y, y - 1, y - 2];
  }

  loadSessionStats(): void {
    this.sessionStats.clear();
    const today = this.todayDateStr;
    this.sessions.forEach(s => {
      this.attendanceService.getSessionReport(s.id, today).subscribe({
        next: (attended) => {
          const present = attended?.length || 0;
          if (s.classId) {
            this.studentService.getAllByClassId(s.classId).subscribe({
              next: (stu) => {
                const classStudents = stu || [];
                const total = classStudents.length;
                this.sessionStats.set(s.id, { total, present, attended: attended || [], classStudents });
                this.updatePieChart();
              },
              error: () => {
                this.sessionStats.set(s.id, { total: present, present, attended: attended || [], classStudents: [] });
                this.updatePieChart();
              }
            });
          } else {
            const total = this.students.length;
            this.sessionStats.set(s.id, { total, present, attended: attended || [], classStudents: this.students });
            this.updatePieChart();
          }
        },
        error: () => {
          this.sessionStats.set(s.id, { total: 0, present: 0, attended: [], classStudents: [] });
          this.updatePieChart();
        }
      });
    });
  }

  private updatePieChart(): void {
    let totalPresent = 0;
    let totalAbsent = 0;
    this.sessionStats.forEach(stat => {
      const present = Math.min(stat.present, stat.total);
      totalPresent += present;
      totalAbsent += Math.max(0, stat.total - present);
    });
    this.pieChartData = {
      labels: ['Present', 'Absent'],
      datasets: [{
        data: [totalPresent, totalAbsent],
        backgroundColor: ['#10b981', '#e5e7eb'],
        hoverBackgroundColor: ['#059669', '#d1d5db']
      }]
    };
  }

  /** Class-level attendance stats for analytics */
  get classAttendanceStats(): Array<{ session: AttendanceSession; present: number; total: number; percent: number; isAboveAverage: boolean }> {
    const stats: Array<{ session: AttendanceSession; present: number; total: number; percent: number; isAboveAverage: boolean }> = [];
    let sumPresent = 0;
    let sumTotal = 0;
    this.sessions.forEach(s => {
      const stat = this.sessionStats.get(s.id);
      if (!stat || stat.total === 0) return;
      if (this.analyticsClassFilter != null && s.classId !== this.analyticsClassFilter) return;
      const present = Math.min(stat.present, stat.total);
      const percent = (present / stat.total) * 100;
      sumPresent += present;
      sumTotal += stat.total;
      stats.push({
        session: s,
        present,
        total: stat.total,
        percent,
        isAboveAverage: false
      });
    });
    const overallAvg = sumTotal > 0 ? (sumPresent / sumTotal) * 100 : 0;
    stats.forEach(s => { s.isAboveAverage = s.total > 0 && s.percent >= overallAvg; });
    return stats.sort((a, b) => b.percent - a.percent);
  }

  get overallAveragePercent(): number {
    let sumPresent = 0;
    let sumTotal = 0;
    this.sessions.forEach(s => {
      if (this.analyticsClassFilter != null && s.classId !== this.analyticsClassFilter) return;
      const stat = this.sessionStats.get(s.id);
      if (!stat || stat.total === 0) return;
      sumPresent += Math.min(stat.present, stat.total);
      sumTotal += stat.total;
    });
    return sumTotal > 0 ? Math.round((sumPresent / sumTotal) * 100) : 0;
  }

  get aboveAverageCount(): number {
    return this.classAttendanceStats.filter(s => s.isAboveAverage).length;
  }

  getSessionStat(sessionId: number): { total: number; present: number } {
    const s = this.sessionStats.get(sessionId);
    if (!s) return { total: 0, present: 0 };
    // Cap present at total to avoid "6/3" when session has no class or mixed data
    const present = s.total > 0 ? Math.min(s.present, s.total) : s.present;
    return { total: s.total, present };
  }

  isStudentPresent(sessionId: number, studentId: number): boolean {
    const s = this.sessionStats.get(sessionId);
    return s?.attended.some(a => a.studentId === studentId) ?? false;
  }

  toggleSessionExpand(sessionId: number): void {
    this.expandedSessionId = this.expandedSessionId === sessionId ? null : sessionId;
  }

  closeSessionView(session: AttendanceSession): void {
    this.expandedSessionId = null;
    if (this.qrModalSession?.id === session.id) {
      this.closeQrModal();
    }
    this.toastService.showSuccess(`Session "${session.name}" closed`);
  }

  saveMobileBaseUrl(): void {
    localStorage.setItem('attendanceMobileBaseUrl', this.mobileBaseUrl.trim());
    this.studentQrDataUrl = null;
    this.sessionQrDataUrl = null;
    if (this.studentQr) this.renderQr(this.studentQr.qrPayload).then(url => { this.studentQrDataUrl = url; });
    if (this.sessionQr) this.renderQr(this.sessionQr.qrPayload).then(url => { this.sessionQrDataUrl = url; });
  }

  get todayDate(): Date {
    return new Date();
  }

  /** Local date YYYY-MM-DD (matches backend LocalDate) */
  get todayDateStr(): string {
    return this.getLocalDateStr(new Date());
  }

  private getLocalDateStr(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  private initDates(): void {
    const today = this.getLocalDateStr(new Date());
    this.reportDate = today;
    this.reportStartDate = today;
    this.reportEndDate = today;
  }

  openSessionQr(session: AttendanceSession): void {
    this.qrModalSession = session;
    this.qrModalSessionId = session.id;
    this.qrModalDataUrl = null;
    this.qrModalAttended = [];
    this.showQrModal = true;
    this.loading = true;
    this.attendanceService.getSessionDailyQr(session.id).subscribe({
      next: (res) => {
        this.renderQr(res.qrPayload).then(url => {
          this.qrModalDataUrl = url;
          this.loading = false;
        });
      },
      error: (err) => {
        this.toastService.showError(err?.error?.msg || 'Failed to load QR');
        this.loading = false;
        this.closeQrModal();
      }
    });
    this.loadQrModalAttended();
  }

  switchQrModalSession(): void {
    const session = this.sessions.find(s => s.id === this.qrModalSessionId);
    if (session) {
      this.openSessionQr(session);
    }
  }

  loadQrModalAttended(): void {
    if (!this.qrModalSessionId) return;
    const today = this.todayDateStr;
    this.attendanceService.getSessionReport(this.qrModalSessionId, today).subscribe({
      next: (list) => { this.qrModalAttended = list || []; },
      error: () => { this.qrModalAttended = []; }
    });
  }

  formatCheckInTime(t: string | undefined): string {
    if (!t) return '–';
    const s = String(t);
    const m = s.match(/T(\d{2}:\d{2})/);
    return m ? m[1] : s;
  }

  closeQrModal(): void {
    this.showQrModal = false;
    this.qrModalSession = null;
    this.qrModalSessionId = null;
    this.qrModalDataUrl = null;
    this.qrModalAttended = [];
    this.loadSessionStats();
  }

  setTab(tab: TabId): void {
    if (tab !== 'scan') this.stopScanner();
    this.activeTab = tab;
    this.error = null;
    if (tab === 'student-qr') {
      this.studentQr = null;
      this.studentQrDataUrl = null;
    } else if (tab === 'session-qr') {
      this.sessionQr = null;
      this.sessionQrDataUrl = null;
    } else if (tab === 'scan') {
      this.scanResult = null;
      this.manualPayload = '';
    } else if (tab === 'reports') {
      this.reportData = null;
      this.reportLoaded = false;
      this.loadMonthlyAttendance();
    }
  }

  loadSessions(): void {
    if (!this.institutionId) return;
    this.attendanceService.getSessions(this.institutionId).subscribe({
      next: (s) => {
        this.sessions = s || [];
        this.loadSessionStats();
        if (!this.sessions.length) this.updatePieChart();
      },
      error: () => { this.sessions = []; this.updatePieChart(); }
    });
  }

  loadClasses(): void {
    if (!this.institutionId) return;
    this.classService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (c) => { this.classes = c; },
      error: () => { this.classes = []; }
    });
  }

  openCreateSession(): void {
    this.showCreateSession = true;
    this.createSessionName = '';
    this.createSessionDesc = '';
    this.createSessionLocation = '';
    this.createSessionClassId = null;
    this.loadClasses();
  }

  closeCreateSession(): void {
    this.showCreateSession = false;
  }

  submitCreateSession(): void {
    if (!this.institutionId || !this.createSessionName.trim()) {
      this.toastService.showError('Session name is required');
      return;
    }
    this.loading = true;
    this.attendanceService.createSession({
      name: this.createSessionName.trim(),
      description: this.createSessionDesc.trim() || undefined,
      locationCode: this.createSessionLocation.trim() || undefined,
      institutionId: this.institutionId,
      classId: this.createSessionClassId ?? undefined
    }).subscribe({
      next: () => {
        this.toastService.showSuccess('Session created');
        this.closeCreateSession();
        this.loadSessions();
        this.loading = false;
      },
      error: (err) => {
        this.toastService.showError(err?.error?.msg || 'Failed to create session');
        this.loading = false;
      }
    });
  }

  loadStudents(): void {
    if (!this.institutionId) return;
    this.studentService.getAll(this.institutionId).subscribe({
      next: (s) => { this.students = s; },
      error: () => { this.students = []; }
    });
  }

  loadStudentQr(): void {
    if (!this.selectedStudentId) {
      this.toastService.showError('Please select a student');
      return;
    }
    this.loading = true;
    this.studentQr = null;
    this.studentQrDataUrl = null;
    this.attendanceService.getStudentDailyQr(this.selectedStudentId).subscribe({
      next: (res) => {
        this.studentQr = res;
        this.renderQr(res.qrPayload).then(url => { this.studentQrDataUrl = url; });
        this.loading = false;
      },
      error: (err) => {
        this.toastService.showError(err?.error?.msg || 'Failed to load student QR');
        this.loading = false;
      }
    });
  }

  loadSessionQr(): void {
    if (!this.selectedSessionId) {
      this.toastService.showError('Please select a session');
      return;
    }
    this.loading = true;
    this.sessionQr = null;
    this.sessionQrDataUrl = null;
    this.attendanceService.getSessionDailyQr(this.selectedSessionId).subscribe({
      next: (res) => {
        this.sessionQr = res;
        this.renderQr(res.qrPayload).then(url => { this.sessionQrDataUrl = url; });
        this.loading = false;
      },
      error: (err) => {
        this.toastService.showError(err?.error?.msg || 'Failed to load session QR');
        this.loading = false;
      }
    });
  }

  private getCheckInUrl(payload: string): string {
    let base = this.mobileBaseUrl?.trim() || '';
    if (!base && typeof window !== 'undefined') base = window.location.origin;
    base = base.replace(/\/$/, '');
    return `${base}/attendance/checkin?p=${encodeURIComponent(payload)}`;
  }

  get isOnLocalhost(): boolean {
    return typeof window !== 'undefined' && (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1');
  }

  private renderQr(payload: string): Promise<string> {
    const url = this.getCheckInUrl(payload);
    return QRCode.toDataURL(url, { width: 280, margin: 2 });
  }

  startScanner(): void {
    this.stopScanner();
    const el = document.getElementById('qr-reader');
    if (!el) return;
    el.innerHTML = '';
    this.scanner = new Html5Qrcode('qr-reader');
    this.scanner.start(
      { facingMode: 'environment' },
      { fps: 10, qrbox: { width: 250, height: 250 } },
      (decoded) => {
        this.onScanSuccess(decoded);
      },
      () => {}
    ).then(() => {
      this.isScanning = true;
    }).catch((err) => {
      this.toastService.showError('Could not start camera: ' + (err?.message || 'Permission denied'));
    });
  }

  stopScanner(): void {
    if (this.scanner && this.isScanning) {
      this.scanner.stop().catch(() => {}).finally(() => {
        this.scanner = null;
        this.isScanning = false;
      });
    }
  }

  onScanSuccess(decodedText: string): void {
    const payload = this.extractPayloadFromScanned(decodedText);
    this.scanResult = payload;
    this.manualPayload = payload;
    this.stopScanner();
    this.tryParsePayloadForStudentId(payload);
  }

  /** If scanned content is a check-in URL, extract the p param */
  private extractPayloadFromScanned(text: string): string {
    const match = text.match(/[?&]p=([^&]+)/);
    if (match) {
      try {
        return decodeURIComponent(match[1]);
      } catch {}
    }
    return text;
  }

  private tryParsePayloadForStudentId(payload: string): void {
    try {
      const parts = payload.split('.');
      if (parts.length >= 1) {
        const jsonStr = atob(parts[0]);
        const obj = JSON.parse(jsonStr);
        if (obj.t === 'STUDENT' && obj.s) {
          this.manualStudentId = Number(obj.s);
          this.scanMethod = 'STAFF_SCAN';
        } else if (obj.t === 'SESSION') {
          this.scanMethod = 'STUDENT_SCAN';
        }
      }
    } catch {
      // ignore
    }
  }

  submitCheckIn(): void {
    let raw = this.manualPayload?.trim() || this.scanResult?.trim();
    const payload = raw ? this.extractPayloadFromScanned(raw) : '';
    if (!payload) {
      this.toastService.showError('Enter or scan a QR payload');
      return;
    }
    let studentId: number | null = this.manualStudentId;
    const method: 'STUDENT_SCAN' | 'STAFF_SCAN' = this.scanMethod;
    if (method === 'STAFF_SCAN' && studentId == null) {
      this.tryParsePayloadForStudentId(payload);
      studentId = this.manualStudentId;
    }
    if (studentId == null) {
      this.toastService.showError('Student ID required. Scan a student QR or select student for session scan.');
      return;
    }
    this.loading = true;
    this.attendanceService.checkIn({
      qrPayload: payload,
      studentId,
      scanMethod: method,
      deviceInfo: navigator.userAgent
    }).subscribe({
      next: () => {
        this.toastService.showSuccess('Attendance recorded successfully');
        this.manualPayload = '';
        this.scanResult = null;
        this.manualStudentId = null;
        this.loading = false;
        this.refreshDashboardData();
      },
      error: (err) => {
        this.toastService.showError(err?.error?.msg || 'Check-in failed');
        this.loading = false;
      }
    });
  }

  /** Refresh all dashboard data after attendance is recorded (any method: Scan, Student QR, Session QR) */
  refreshDashboardData(): void {
    this.loadSessionStats();
    this.loadMonthlyAttendance();
    if (this.showQrModal && this.qrModalSessionId) {
      this.loadQrModalAttended();
    }
  }

  loadReport(): void {
    if (this.reportType === 'student') {
      if (!this.reportStudentId) {
        this.toastService.showError('Select a student');
        return;
      }
      this.loading = true;
      this.attendanceService.getStudentReport(this.reportStudentId, this.reportStartDate, this.reportEndDate).subscribe({
        next: (r) => {
          this.studentReportRecords = Array.isArray(r) ? r : [];
          this.reportData = this.studentReportRecords.length ? this.studentReportRecords[0] : null;
          this.reportLoaded = true;
          this.loading = false;
        },
        error: () => { this.toastService.showError('Failed to load report'); this.loading = false; }
      });
    } else {
      if (!this.reportSessionId) {
        this.toastService.showError('Select a session');
        return;
      }
      this.loading = true;
      this.attendanceService.getSessionReport(this.reportSessionId, this.reportDate).subscribe({
        next: (r) => {
          this.reportData = r;
          this.reportLoaded = true;
          this.loading = false;
        },
        error: () => { this.toastService.showError('Failed to load report'); this.loading = false; }
      });
    }
  }

  get reportAsStudent(): AttendanceReport | null {
    return this.reportType === 'student' && this.reportData && !Array.isArray(this.reportData)
      ? (this.reportData as AttendanceReport) : null;
  }

  get reportAsSession(): AttendanceReport[] {
    return this.reportType === 'session' && Array.isArray(this.reportData)
      ? (this.reportData as AttendanceReport[]) : [];
  }

  get studentAttendanceCount(): number {
    return this.studentReportRecords.length;
  }

  get selectedReportStudentName(): string {
    if (!this.reportStudentId) return '';
    const s = this.students.find(x => x.id === this.reportStudentId);
    return s ? `${s.firstName} ${s.lastName}` : '';
  }

  get selectedReportStudentRoll(): string {
    if (!this.reportStudentId) return '';
    const s = this.students.find(x => x.id === this.reportStudentId);
    return s?.studentId || '';
  }

  get reportStudentDisplayName(): string {
    const name = this.reportAsStudent?.studentName || this.selectedReportStudentName;
    const roll = this.reportAsStudent?.studentRollNo || this.selectedReportStudentRoll;
    return roll ? `${name} (${roll})` : (name || 'Student');
  }

  /** Generate AI-powered attendance report summary */
  generateAiReport(): void {
    const totalPresent = this.monthlyAttendanceData.reduce((s, d) => s + d.count, 0);
    const todayStat = this.sessionStats;
    let todayPresent = 0;
    let todayTotal = 0;
    todayStat.forEach(s => {
      todayPresent += Math.min(s.present, s.total);
      todayTotal += s.total;
    });
    const prompt = `Generate a brief attendance report summary for Campus Intellect. Today: ${todayPresent} present, ${todayTotal - todayPresent} absent out of ${todayTotal} students across ${this.sessions.length} sessions. Monthly total check-ins this month: ${totalPresent}. Include: 1) Key insights, 2) Day-wise trend if notable, 3) One recommendation. Keep it under 150 words.`;
    this.aiReportLoading = true;
    this.aiReportText = '';
    this.aiChatService.sendPrompt(prompt).subscribe({
      next: (res) => {
        const msg = (res && (res as any).message) ?? (res && (res as any).data?.message) ?? (typeof res === 'string' ? res : '');
        this.aiReportText = (msg && String(msg).trim()) ? String(msg).trim() : 'No response generated.';
        this.aiReportLoading = false;
      },
      error: (err) => {
        this.aiReportText = err?.error?.message || err?.message || 'AI report generation failed. Please try again.';
        this.aiReportLoading = false;
      }
    });
  }

  /** Day-wise attendance summary for selected month */
  get dailySummary(): Array<{ date: string; day: number; count: number }> {
    const map = new Map<string, number>();
    this.monthlyAttendanceData.forEach(d => map.set(d.date, d.count));
    const year = parseInt(this.monthlyChartYear, 10);
    const month = parseInt(this.monthlyChartMonth, 10);
    const days = new Date(year, month, 0).getDate();
    const result: Array<{ date: string; day: number; count: number }> = [];
    for (let d = 1; d <= days; d++) {
      const dateStr = `${year}-${this.monthlyChartMonth}-${String(d).padStart(2, '0')}`;
      result.push({ date: dateStr, day: d, count: map.get(dateStr) || 0 });
    }
    return result;
  }
}
