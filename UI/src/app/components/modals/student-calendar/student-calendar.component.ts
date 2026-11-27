import { Component, OnInit, OnDestroy, Input } from '@angular/core';
import { TemplateRouterService } from '../../../services/template-router.service';
import { LecturePlan, LecturePlanService } from '../../../services/lecture-plan.service';
import { AuthService } from '../../../services/auth.service';
import { StudentService } from '../../../services/student.service';

@Component({
  selector: 'app-student-calendar',
  templateUrl: './student-calendar.component.html',
  styleUrls: ['./student-calendar.component.scss']
})
export class StudentCalendarComponent implements OnInit, OnDestroy {
  @Input() hideCloseButton = false;
  currentDate: Date = new Date();
  selectedDate: Date = new Date();
  lectures: Map<string, LecturePlan[]> = new Map();
  loading = false;
  calendarScope: 'ASSIGNED' | 'DEPARTMENT' = 'DEPARTMENT';
  institutionId: number | null = null;
  studentClassId: number | null = null;
  daysOfWeek: string[] = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  monthNames: string[] = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  constructor(
    private templateRouter: TemplateRouterService,
    private lecturePlanService: LecturePlanService,
    private authService: AuthService,
    private studentService: StudentService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden'; // Prevent body scroll
    this.institutionId = this.authService.getCurrentInstitutionId();
    if (this.authService.isStudent()) {
      this.loadStudentProfileAndLectures();
      return;
    }
    if (this.canUseAssignedScope) {
      this.calendarScope = 'ASSIGNED';
    }
    this.loadLectures();
  }

  ngOnDestroy(): void {
    document.body.style.overflow = ''; // Restore body scroll
  }

  get canUseAssignedScope(): boolean {
    return (
      this.authService.isTeacher() &&
      !this.authService.isInstituteAdmin() &&
      !this.authService.isHod()
    );
  }

  onScopeChange(scope: 'ASSIGNED' | 'DEPARTMENT'): void {
    if (!this.canUseAssignedScope) {
      return;
    }
    this.calendarScope = scope;
    this.loadLectures();
  }

  private loadStudentProfileAndLectures(): void {
    this.studentService.getCurrentProfile().subscribe({
      next: (profile) => {
        this.studentClassId = profile?.classId ?? null;
        this.loadLectures();
      },
      error: () => {
        this.studentClassId = null;
        this.loadLectures();
      }
    });
  }

  loadLectures(): void {
    if (!this.institutionId) {
      this.lectures.clear();
      return;
    }
    this.loading = true;

    const year = this.currentDate.getFullYear();
    const month = this.currentDate.getMonth();
    const startDate = `${year}-${String(month + 1).padStart(2, '0')}-01`;
    const endDate = `${year}-${String(month + 1).padStart(2, '0')}-${String(
      new Date(year, month + 1, 0).getDate()
    ).padStart(2, '0')}`;

    const request$ =
      this.authService.isStudent()
        ? this.lecturePlanService.getCalendar(this.institutionId, startDate, endDate, this.studentClassId)
        : this.calendarScope === 'ASSIGNED' && this.canUseAssignedScope
          ? this.lecturePlanService.getMyAssignments(startDate, endDate)
          : this.lecturePlanService.getCalendar(this.institutionId, startDate, endDate, null);

    request$.subscribe({
      next: (plans) => {
        this.lectures.clear();
        for (const plan of plans || []) {
          if (!plan?.lectureDate) {
            continue;
          }
          if (!this.lectures.has(plan.lectureDate)) {
            this.lectures.set(plan.lectureDate, []);
          }
          this.lectures.get(plan.lectureDate)!.push(plan);
        }
        this.loading = false;
      },
      error: (err) => {
        console.error('Error loading calendar lectures:', err);
        this.lectures.clear();
        this.loading = false;
      }
    });
  }

  formatDateKey(date: Date): string {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  getDaysInMonth(): Date[] {
    const year = this.currentDate.getFullYear();
    const month = this.currentDate.getMonth();
    const firstDay = new Date(year, month, 1);
    const lastDay = new Date(year, month + 1, 0);
    const daysInMonth = lastDay.getDate();
    const startingDayOfWeek = firstDay.getDay();

    const days: Date[] = [];

    // Add empty cells for days before the first day of the month
    for (let i = 0; i < startingDayOfWeek; i++) {
      days.push(new Date(year, month, 0 - i));
    }

    // Add all days of the month
    for (let day = 1; day <= daysInMonth; day++) {
      days.push(new Date(year, month, day));
    }

    // Fill remaining cells to make a complete week
    const remainingDays = 42 - days.length; // 6 weeks * 7 days
    for (let day = 1; day <= remainingDays; day++) {
      days.push(new Date(year, month + 1, day));
    }

    return days;
  }

  getLecturesForDate(date: Date): LecturePlan[] {
    const dateKey = this.formatDateKey(date);
    return this.lectures.get(dateKey) || [];
  }

  isToday(date: Date): boolean {
    const today = new Date();
    return date.getDate() === today.getDate() &&
           date.getMonth() === today.getMonth() &&
           date.getFullYear() === today.getFullYear();
  }

  isCurrentMonth(date: Date): boolean {
    return date.getMonth() === this.currentDate.getMonth() &&
           date.getFullYear() === this.currentDate.getFullYear();
  }

  selectDate(date: Date): void {
    if (this.isCurrentMonth(date)) {
      this.selectedDate = new Date(date);
    }
  }

  previousMonth(): void {
    this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() - 1, 1);
    this.loadLectures();
  }

  nextMonth(): void {
    this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() + 1, 1);
    this.loadLectures();
  }

  goToToday(): void {
    this.currentDate = new Date();
    this.selectedDate = new Date();
    this.loadLectures();
  }

  getSelectedDateLectures(): LecturePlan[] {
    return this.getLecturesForDate(this.selectedDate);
  }

  getSelectedDateFormatted(): string {
    const options: Intl.DateTimeFormatOptions = { 
      weekday: 'long', 
      year: 'numeric', 
      month: 'long', 
      day: 'numeric' 
    };
    return this.selectedDate.toLocaleDateString('en-US', options);
  }

  close(): void {
    this.templateRouter.close('student-calendar');
  }

  openSubjectDetails(lecture: LecturePlan): void {
    this.templateRouter.navigate('subject-details', {
      subject: lecture.subjectName || lecture.title,
      teacher: lecture.assignedTeacherName || 'N/A',
      room: lecture.location || 'N/A',
      type: 'Lecture',
      department: this.authService.getInstitutionInfo()?.departmentName || 'N/A',
      className: lecture.classDisplayName || 'N/A'
    });
  }

  getLectureTypeColor(_type: string): string {
    return '#9564eb';
  }

  formatTime(time: string): string {
    if (!time) return '';
    const parts = String(time).split(':');
    const hour = parseInt(parts[0] || '0', 10);
    const minute = parts[1] || '00';
    const ampm = hour >= 12 ? 'PM' : 'AM';
    const h12 = hour % 12 || 12;
    return `${h12.toString().padStart(2, '0')}:${minute} ${ampm}`;
  }
}

