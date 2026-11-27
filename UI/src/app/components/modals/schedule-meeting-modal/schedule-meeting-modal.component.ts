import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { AuthService } from '../../../services/auth.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { SubjectService, Subject } from '../../../services/subject.service';
import { TeacherGroupService, Teacher } from '../../../services/teacher-group.service';
import { MeetingEventService } from '../../../services/meeting-event.service';
import { AiChatService, LectureAssistantResponse } from '../../../services/ai-chat.service';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

@Component({
  selector: 'app-schedule-meeting-modal',
  templateUrl: './schedule-meeting-modal.component.html',
  styleUrls: ['./schedule-meeting-modal.component.scss']
})
export class ScheduleMeetingModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;
  
  isSubmitting = false;
  isGeneratingPlan = false;
  institutionId: number | null = null;
  userId: number | null = null;
  classes: ClassInfo[] = [];
  subjects: Subject[] = [];
  teachers: Teacher[] = [];

  formData: any = {
    title: 'Schedule Lecture',
    description: '',
    location: 'Classroom',
    date: '',
    startTime: '',
    endTime: '',
    participants: '',
    classId: null,
    subjectId: null,
    teacherId: null,
    expectedAttendees: null,
    subtasksText: '',
    weekStartDate: '',
    weeklyMode: false,
    applyToAllClassesInDepartment: false,
    selectedWeekdays: [1, 2, 3, 4, 5]
  };
  fields: any[] = [];
  readonly weekdayOptions = [
    { value: 1, label: 'Mon' },
    { value: 2, label: 'Tue' },
    { value: 3, label: 'Wed' },
    { value: 4, label: 'Thu' },
    { value: 5, label: 'Fri' },
    { value: 6, label: 'Sat' }
  ];

  constructor(
    private templateRouter: TemplateRouterService,
    private authService: AuthService,
    private classService: ClassService,
    private subjectService: SubjectService,
    private teacherGroupService: TeacherGroupService,
    private meetingEventService: MeetingEventService,
    private aiChatService: AiChatService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden'; // Prevent body scroll
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.userId = this.authService.getCurrentUserId();
    if (this.bindingData && this.bindingData.fields) {
      this.fields = this.bindingData.fields;
    }
    // Set default date to today
    this.formData.date = new Date().toISOString().split('T')[0];
    this.formData.weekStartDate = this.getStartOfWeekIso(new Date());
    if (this.bindingData) {
      if (this.bindingData.initialDate) this.formData.date = this.bindingData.initialDate;
      if (this.bindingData.initialTime) this.formData.startTime = this.bindingData.initialTime;
      if (this.bindingData.initialEndTime) this.formData.endTime = this.bindingData.initialEndTime;
      if (this.bindingData.weeklyMode) this.formData.weeklyMode = true;
    }
    this.applyAiBindingPrefill();
    this.loadInitialData();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const title = firstAiScalar(b, 'title');
    if (title !== null) this.formData.title = String(title);
    const dateVal = firstAiScalar(b, 'date', 'startDate', 'eventDate');
    if (dateVal !== null) {
      const s = String(dateVal);
      if (/^\d{4}-\d{2}-\d{2}$/.test(s)) this.formData.date = s;
    }
    const st = firstAiScalar(b, 'startTime');
    if (st !== null) this.formData.startTime = this.normalizeTimeForInput(st);
    const et = firstAiScalar(b, 'endTime');
    if (et !== null) this.formData.endTime = this.normalizeTimeForInput(et);
    const loc = firstAiScalar(b, 'location', 'venue');
    if (loc !== null) this.formData.location = String(loc);
    const part = firstAiScalar(b, 'participants');
    if (part !== null) this.formData.participants = String(part);
    const desc = firstAiScalar(b, 'agenda', 'description');
    if (desc !== null) this.formData.description = String(desc);
    const cid = firstAiScalar(b, 'classId');
    if (cid !== null && !Number.isNaN(Number(cid))) this.formData.classId = Number(cid);
    const sid = firstAiScalar(b, 'subjectId');
    if (sid !== null && !Number.isNaN(Number(sid))) this.formData.subjectId = Number(sid);
    const tid = firstAiScalar(b, 'teacherId');
    if (tid !== null && !Number.isNaN(Number(tid))) this.formData.teacherId = Number(tid);
  }

  private normalizeTimeForInput(v: string | number | boolean): string {
    const s = String(v);
    if (/^\d{1,2}:\d{2}(:\d{2})?$/.test(s)) return s.length === 5 ? s : s.slice(0, 5);
    const h = parseInt(s, 10);
    if (!Number.isNaN(h)) return `${String(h).padStart(2, '0')}:00`;
    return s;
  }

  ngOnDestroy(): void {
    document.body.style.overflow = ''; // Restore body scroll
  }

  close(): void {
    this.templateRouter.close('schedule-meeting');
  }

  onSubmit(): void {
    if (!this.institutionId) {
      alert('Institution details not found. Please login again.');
      return;
    }
    if (!this.formData.title || !this.formData.date || !this.formData.startTime || !this.formData.location) {
      alert('Please fill all required fields.');
      return;
    }
    this.isSubmitting = true;
    if (this.formData.weeklyMode) {
      this.submitWeeklyLecturePlan();
      return;
    }
    this.submitSingleLecture();
  }

  onClassChange(): void {
    this.formData.subjectId = null;
    this.subjects = [];
    const classId = this.formData.classId ? Number(this.formData.classId) : null;
    if (!classId) return;
    this.subjectService.getAllByClassId(classId).subscribe({
      next: (subjects) => this.subjects = subjects || [],
      error: () => this.subjects = []
    });
  }

  onSubjectChange(): void {
    const selected = this.subjects.find(s => s.id === Number(this.formData.subjectId));
    if (!selected) return;
    this.formData.title = `Lecture: ${selected.subjectName}`;
    if (selected.subjectTeacherId) {
      this.formData.teacherId = selected.subjectTeacherId;
      return;
    }
    const normalized = (selected.subjectName || '').toLowerCase();
    const matched = this.teachers.find(t =>
      (t.specialization || '').toLowerCase().includes(normalized)
    );
    if (matched) {
      this.formData.teacherId = matched.id;
    }
  }

  generateLecturePlan(): void {
    if (this.isGeneratingPlan) return;
    this.isGeneratingPlan = true;
    const selectedSubject = this.subjects.find(s => s.id === Number(this.formData.subjectId));
    const payload = {
      topic: selectedSubject?.subjectName || this.formData.title,
      objective: this.formData.description || '',
      subjectId: this.formData.subjectId ? Number(this.formData.subjectId) : null,
      classId: this.formData.classId ? Number(this.formData.classId) : null
    };
    this.aiChatService.generateLectureAssistant(payload).subscribe({
      next: (resp: LectureAssistantResponse) => {
        if (resp.titleSuggestion) this.formData.title = resp.titleSuggestion;
        if (resp.description) this.formData.description = resp.description;
        if (Array.isArray(resp.subtasks) && resp.subtasks.length > 0) {
          this.formData.subtasksText = resp.subtasks.join('\n');
        }
        if (resp.suggestedTeacherId) {
          this.formData.teacherId = Number(resp.suggestedTeacherId);
        }
        this.isGeneratingPlan = false;
      },
      error: () => {
        this.isGeneratingPlan = false;
        alert('Unable to generate AI lecture plan right now.');
      }
    });
  }

  toggleWeekday(dayValue: number): void {
    const values: number[] = this.formData.selectedWeekdays || [];
    if (values.includes(dayValue)) {
      this.formData.selectedWeekdays = values.filter(v => v !== dayValue);
    } else {
      this.formData.selectedWeekdays = [...values, dayValue].sort();
    }
  }

  isWeekdaySelected(dayValue: number): boolean {
    return (this.formData.selectedWeekdays || []).includes(dayValue);
  }

  getTeacherNameById(id: number | null): string {
    if (!id) return '';
    const teacher = this.teachers.find(t => t.id === Number(id));
    return teacher ? `${teacher.firstName} ${teacher.lastName}`.trim() : '';
  }

  private loadInitialData(): void {
    if (!this.institutionId) return;
    this.classService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (classes) => this.classes = classes || [],
      error: () => this.classes = []
    });
    this.teacherGroupService.getAllTeachers(this.institutionId).subscribe({
      next: (teachers) => this.teachers = teachers || [],
      error: () => this.teachers = []
    });
  }

  private submitSingleLecture(): void {
    const request = {
      title: this.formData.title,
      description: this.composeFinalDescription(),
      eventDate: this.formData.date,
      startTime: this.formData.startTime,
      endTime: this.formData.endTime || null,
      location: this.formData.location,
      expectedAttendees: this.formData.expectedAttendees ? Number(this.formData.expectedAttendees) : null,
      institutionId: this.institutionId,
      teacherGroupIds: [],
      publishNow: true
    };
    this.meetingEventService.create(request as any).subscribe({
      next: () => this.assignTeacherToSubjectIfNeeded(),
      error: (err) => {
        this.isSubmitting = false;
        alert(err?.message || 'Failed to schedule lecture.');
      }
    });
  }

  private submitWeeklyLecturePlan(): void {
    const selectedClass = this.classes.find(c => c.id === Number(this.formData.classId));
    const weekdays: number[] = this.formData.selectedWeekdays || [];
    if (!this.formData.weekStartDate || weekdays.length === 0) {
      this.isSubmitting = false;
      alert('Please choose week start date and at least one weekday.');
      return;
    }

    const targetClassIds = this.getTargetClassIds(selectedClass);
    if (!targetClassIds.length) {
      this.isSubmitting = false;
      alert('Please select class or enable apply to all classes in department.');
      return;
    }

    const baseDate = new Date(`${this.formData.weekStartDate}T00:00:00`);
    const requests: any[] = [];
    for (const classId of targetClassIds) {
      const className = this.classes.find(c => c.id === classId)?.className || `Class ${classId}`;
      for (const day of weekdays) {
        const d = new Date(baseDate);
        d.setDate(baseDate.getDate() + (day - 1));
        const eventDate = d.toISOString().split('T')[0];
        requests.push({
          title: `${this.formData.title} (${className})`,
          description: this.composeFinalDescription(),
          eventDate,
          startTime: this.formData.startTime,
          endTime: this.formData.endTime || null,
          location: this.formData.location,
          expectedAttendees: this.formData.expectedAttendees ? Number(this.formData.expectedAttendees) : null,
          institutionId: this.institutionId,
          teacherGroupIds: [],
          publishNow: true
        });
      }
    }

    const calls = requests.map(req =>
      this.meetingEventService.create(req as any).pipe(catchError(() => of(null)))
    );
    forkJoin(calls).subscribe({
      next: (results) => {
        const successCount = results.filter(r => !!r).length;
        this.assignTeacherToSubjectIfNeeded(() => {
          this.isSubmitting = false;
          alert(`Weekly lecture plan created: ${successCount}/${requests.length} lectures saved.`);
          this.finishSuccess(false);
        });
      },
      error: () => {
        this.isSubmitting = false;
        alert('Failed to create weekly lecture plan.');
      }
    });
  }

  private getTargetClassIds(selectedClass?: ClassInfo): number[] {
    if (!selectedClass) return [];
    if (!this.formData.applyToAllClassesInDepartment || !selectedClass.departmentId) {
      return [selectedClass.id];
    }
    return this.classes
      .filter(c => c.departmentId === selectedClass.departmentId)
      .map(c => c.id);
  }

  private getStartOfWeekIso(date: Date): string {
    const d = new Date(date);
    const day = d.getDay();
    const diff = day === 0 ? -6 : 1 - day;
    d.setDate(d.getDate() + diff);
    return d.toISOString().split('T')[0];
  }

  private composeFinalDescription(): string {
    const parts: string[] = [];
    if (this.formData.description) parts.push(this.formData.description);
    const subject = this.subjects.find(s => s.id === Number(this.formData.subjectId));
    if (subject) parts.push(`Subject: ${subject.subjectName}`);
    const teacherName = this.getTeacherNameById(this.formData.teacherId ? Number(this.formData.teacherId) : null);
    if (teacherName) parts.push(`Assigned Teacher: ${teacherName}`);
    if (this.formData.subtasksText) {
      parts.push('Subtasks:\n' + this.formData.subtasksText);
    }
    return parts.join('\n\n');
  }

  private assignTeacherToSubjectIfNeeded(done?: () => void): void {
    const subject = this.subjects.find(s => s.id === Number(this.formData.subjectId));
    const teacherId = this.formData.teacherId ? Number(this.formData.teacherId) : null;
    if (!subject || !teacherId) {
      if (done) done(); else this.finishSuccess();
      return;
    }
    const request = {
      classId: subject.classId,
      subjectName: subject.subjectName,
      subjectCode: subject.subjectCode,
      academicType: subject.academicType,
      description: subject.description,
      credits: subject.credits,
      maxMarks: subject.maxMarks,
      subjectTeacherId: teacherId
    };
    this.subjectService.update(subject.id, request as any).subscribe({
      next: () => done ? done() : this.finishSuccess(),
      error: () => done ? done() : this.finishSuccess()
    });
  }

  private finishSuccess(showAlert: boolean = true): void {
    this.isSubmitting = false;
    if (showAlert) {
      alert('Lecture scheduled and teacher assigned to subject successfully.');
    }
    if (this.bindingData?.onSuccess && typeof this.bindingData.onSuccess === 'function') {
      this.bindingData.onSuccess();
    }
    this.close();
  }
}

