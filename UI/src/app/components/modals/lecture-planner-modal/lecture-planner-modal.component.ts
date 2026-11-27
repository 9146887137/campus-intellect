import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { AuthService } from '../../../services/auth.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { SubjectService, Subject } from '../../../services/subject.service';
import { TeacherGroupService, Teacher } from '../../../services/teacher-group.service';
import {
  LecturePlanService,
  LectureSubtask,
  CreateLecturePlanRequest
} from '../../../services/lecture-plan.service';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

@Component({
  selector: 'app-lecture-planner-modal',
  templateUrl: './lecture-planner-modal.component.html',
  styleUrls: ['./lecture-planner-modal.component.scss']
})
export class LecturePlannerModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  @Input() hideCloseButton = false;

  isSubmitting = false;
  isGeneratingPlan = false;
  institutionId: number | null = null;
  /** Shown in header next to logo (from login / institution context) */
  institutionDisplayName = 'Campus Intellect';
  classes: ClassInfo[] = [];
  subjects: Subject[] = [];
  /** Teachers in the selected class’s department (for subjects without a fixed subject teacher). */
  departmentTeachers: Teacher[] = [];
  currentDepartmentId: number | null = null;
  /** When the selected subject has SUBJECT_TEACHER_FK, lecture assignee is fixed to that teacher. */
  subjectTeacherLocked = false;
  subjectAssigneeName: string | null = null;

  formData: any = {
    title: 'Lecture plan',
    description: '',
    syllabusUnit: '',
    location: 'Classroom',
    date: '',
    startTime: '',
    endTime: '',
    classId: null,
    subjectId: null,
    teacherId: null,
    subtasksText: '',
    weekStartDate: '',
    weeklyMode: false,
    applyToAllClassesInDepartment: false,
    selectedWeekdays: [1, 2, 3, 4, 5]
  };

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
    private lecturePlanService: LecturePlanService
  ) {}

  get isTeacherReadOnly(): boolean {
    return (
      this.authService.isTeacher() &&
      !this.authService.isInstituteAdmin() &&
      !this.authService.isHod()
    );
  }

  ngOnInit(): void {
    if (!this.hideCloseButton) {
      document.body.style.overflow = 'hidden';
    }
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.currentDepartmentId = this.authService.getCurrentDepartmentId();
    if (this.isTeacherReadOnly) {
      // Keep panel open for AI flow visibility; actual creation is blocked in onSubmit().
      alert('Teachers can review details here, but lecture plan creation is restricted.');
    }
    const info = this.authService.getInstitutionInfo();
    if (info?.institutionName?.trim()) {
      this.institutionDisplayName = info.institutionName.trim();
    }
    this.formData.date = new Date().toISOString().split('T')[0];
    this.formData.weekStartDate = this.getStartOfWeekIso(new Date());
    this.formData.startTime = '09:00';
    this.formData.endTime = '10:00';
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
    const title = firstAiScalar(b, 'title', 'subjectName');
    if (title !== null) this.formData.title = String(title);
    const dateVal = firstAiScalar(b, 'lectureDate', 'date', 'startDate');
    if (dateVal !== null) {
      const s = String(dateVal);
      if (/^\d{4}-\d{2}-\d{2}$/.test(s)) this.formData.date = s;
    }
    const ft = firstAiScalar(b, 'fromTime', 'startTime');
    if (ft !== null) this.formData.startTime = this.normalizeTimeForInput(ft);
    const tt = firstAiScalar(b, 'toTime', 'endTime');
    if (tt !== null) this.formData.endTime = this.normalizeTimeForInput(tt);
    const loc = firstAiScalar(b, 'location', 'venue');
    if (loc !== null) this.formData.location = String(loc);
    const obj = firstAiScalar(b, 'objective');
    const agendaOnly = firstAiScalar(b, 'agenda');
    if (obj !== null || agendaOnly !== null) {
      const parts = [obj != null ? String(obj) : '', agendaOnly != null ? String(agendaOnly) : ''].filter((p) => p.length > 0);
      if (parts.length) this.formData.description = parts.join('\n\n');
    }
    if (agendaOnly !== null && String(agendaOnly).includes('\n')) {
      this.formData.subtasksText = String(agendaOnly);
    }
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
    if (!this.hideCloseButton) {
      document.body.style.overflow = '';
    }
  }

  close(): void {
    this.templateRouter.close('lecture-planner');
  }

  onSubmit(): void {
    if (this.isTeacherReadOnly) {
      alert('Teachers cannot create lecture plans. You can view assignments and respond from the listing.');
      return;
    }
    if (!this.institutionId) {
      alert('Institution details not found. Please login again.');
      return;
    }
    if (!this.formData.classId || !this.formData.subjectId) {
      alert('Please select class and subject.');
      return;
    }
    if (!this.formData.teacherId) {
      alert(
        'Choose an assignee: either set a subject teacher in Department → Academics, or pick a department teacher for this session.'
      );
      return;
    }
    if (!this.formData.title || !this.formData.date || !this.formData.startTime || !this.formData.location) {
      alert('Please fill title, date, start time, and location.');
      return;
    }
    this.isSubmitting = true;
    if (this.formData.weeklyMode) {
      this.submitWeeklyPlan();
      return;
    }
    this.submitSingle();
  }

  onClassChange(): void {
    this.formData.subjectId = null;
    this.formData.teacherId = null;
    this.subjects = [];
    this.subjectTeacherLocked = false;
    this.subjectAssigneeName = null;
    const classId = this.formData.classId ? Number(this.formData.classId) : null;
    if (!classId) {
      this.departmentTeachers = [];
      return;
    }
    const cls = this.classes.find((c) => c.id === classId);
    this.loadDepartmentTeachers(cls?.departmentId ?? null);
    this.subjectService.getAllByClassId(classId).subscribe({
      next: (subjects) => (this.subjects = subjects || []),
      error: () => (this.subjects = [])
    });
  }

  onSubjectChange(): void {
    const selected = this.subjects.find((s) => s.id === Number(this.formData.subjectId));
    if (!selected) {
      this.subjectTeacherLocked = false;
      this.subjectAssigneeName = null;
      this.formData.teacherId = null;
      return;
    }
    this.formData.title = `Lecture: ${selected.subjectName}`;
    if (selected.subjectTeacherId) {
      this.subjectTeacherLocked = true;
      this.subjectAssigneeName =
        selected.subjectTeacherName?.trim() ||
        this.resolveTeacherName(selected.subjectTeacherId) ||
        'Subject teacher';
      this.formData.teacherId = selected.subjectTeacherId;
      return;
    }
    this.subjectTeacherLocked = false;
    this.subjectAssigneeName = null;
    this.formData.teacherId = null;
  }

  private resolveTeacherName(teacherId: number): string | null {
    const t = this.departmentTeachers.find((x) => x.id === teacherId);
    if (!t) return null;
    return `${t.firstName} ${t.lastName}`.trim();
  }

  private loadDepartmentTeachers(departmentId: number | null): void {
    if (!this.institutionId) {
      this.departmentTeachers = [];
      return;
    }
    this.teacherGroupService.getAllTeachers(this.institutionId, departmentId ?? undefined).subscribe({
      next: (list) => (this.departmentTeachers = list || []),
      error: () => (this.departmentTeachers = [])
    });
  }

  generateSubtasksWithAi(): void {
    if (this.isGeneratingPlan) return;
    this.isGeneratingPlan = true;
    const selectedSubject = this.subjects.find((s) => s.id === Number(this.formData.subjectId));
    this.lecturePlanService
      .generateSubtasks({
        topic: this.formData.title,
        syllabusUnit: this.formData.syllabusUnit,
        subjectName: selectedSubject?.subjectName || '',
        objective: this.formData.description || ''
      })
      .subscribe({
        next: (subs: LectureSubtask[]) => {
          if (subs?.length) {
            this.formData.subtasksText = subs.map((s) => `- ${s.title}`).join('\n');
          }
          this.isGeneratingPlan = false;
        },
        error: () => {
          this.isGeneratingPlan = false;
          alert('Unable to generate subtasks right now.');
        }
      });
  }

  toggleWeekday(dayValue: number): void {
    const values: number[] = this.formData.selectedWeekdays || [];
    if (values.includes(dayValue)) {
      this.formData.selectedWeekdays = values.filter((v) => v !== dayValue);
    } else {
      this.formData.selectedWeekdays = [...values, dayValue].sort();
    }
  }

  isWeekdaySelected(dayValue: number): boolean {
    return (this.formData.selectedWeekdays || []).includes(dayValue);
  }

  private loadInitialData(): void {
    if (!this.institutionId) return;
    this.classService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (classes) => {
        const allClasses = classes || [];
        if (this.authService.isHod() && !this.authService.isInstituteAdmin() && this.currentDepartmentId) {
          this.classes = allClasses.filter((c) => c.departmentId === this.currentDepartmentId);
          return;
        }
        this.classes = allClasses;
      },
      error: () => (this.classes = [])
    });
  }

  private buildSubtasks(): LectureSubtask[] {
    const text = (this.formData.subtasksText || '').trim();
    if (!text) return [];
    const out: LectureSubtask[] = [];
    let order = 0;
    for (const line of text.split('\n')) {
      let t = (line || '').trim();
      if (!t) continue;
      if (t.toLowerCase().startsWith('checkpoint')) continue;
      if (t.startsWith('-') || t.startsWith('•') || t.startsWith('*')) {
        t = t.replace(/^[-•*]\s*/, '').trim();
      }
      if (!t) continue;
      out.push({
        sortOrder: order++,
        title: t.length > 500 ? t.substring(0, 500) : t,
        description: '',
        aiGenerated: false
      });
    }
    return out;
  }

  private submitSingle(): void {
    const req: CreateLecturePlanRequest = {
      title: this.formData.title,
      description: this.formData.description,
      syllabusUnit: this.formData.syllabusUnit,
      lectureDate: this.formData.date,
      startTime: this.formData.startTime,
      endTime: this.formData.endTime || undefined,
      location: this.formData.location,
      institutionId: this.institutionId!,
      classInfoId: Number(this.formData.classId),
      subjectId: Number(this.formData.subjectId),
      assignedTeacherId: Number(this.formData.teacherId),
      publishNow: true,
      subtasks: this.buildSubtasks()
    };
    this.lecturePlanService.create(req).subscribe({
      next: () => this.finishSuccess('Lecture plan saved.'),
      error: (err) => {
        this.isSubmitting = false;
        alert(err?.message || 'Failed to save lecture plan.');
      }
    });
  }

  private submitWeeklyPlan(): void {
    const selectedClass = this.classes.find((c) => c.id === Number(this.formData.classId));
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
    const subtasks = this.buildSubtasks();
    const requests: CreateLecturePlanRequest[] = [];
    for (const classId of targetClassIds) {
      const cls = this.classes.find((c) => c.id === classId);
      const className = cls?.className || `Class ${classId}`;
      for (const day of weekdays) {
        const d = new Date(baseDate);
        d.setDate(baseDate.getDate() + (day - 1));
        const lectureDate = d.toISOString().split('T')[0];
        requests.push({
          title: `${this.formData.title} (${className})`,
          description: this.formData.description,
          syllabusUnit: this.formData.syllabusUnit,
          lectureDate,
          startTime: this.formData.startTime,
          endTime: this.formData.endTime || undefined,
          location: this.formData.location,
          institutionId: this.institutionId!,
          classInfoId: classId,
          subjectId: Number(this.formData.subjectId),
          assignedTeacherId: Number(this.formData.teacherId),
          publishNow: true,
          subtasks
        });
      }
    }
    const calls = requests.map((req) =>
      this.lecturePlanService.create(req).pipe(catchError(() => of(null)))
    );
    forkJoin(calls).subscribe({
      next: (results) => {
        const successCount = results.filter((r) => !!r).length;
        this.isSubmitting = false;
        alert(`Weekly lecture plans saved: ${successCount}/${requests.length}.`);
        this.finishSuccess(null);
      },
      error: () => {
        this.isSubmitting = false;
        alert('Failed to create weekly lecture plans.');
      }
    });
  }

  private getTargetClassIds(selectedClass?: ClassInfo): number[] {
    if (!selectedClass) return [];
    if (!this.formData.applyToAllClassesInDepartment || !selectedClass.departmentId) {
      return [selectedClass.id];
    }
    return this.classes.filter((c) => c.departmentId === selectedClass.departmentId).map((c) => c.id);
  }

  private getStartOfWeekIso(date: Date): string {
    const d = new Date(date);
    const day = d.getDay();
    const diff = day === 0 ? -6 : 1 - day;
    d.setDate(d.getDate() + diff);
    return d.toISOString().split('T')[0];
  }

  private finishSuccess(msg: string | null): void {
    this.isSubmitting = false;
    if (msg) {
      alert(msg);
    }
    if (this.bindingData?.onSuccess && typeof this.bindingData.onSuccess === 'function') {
      this.bindingData.onSuccess();
    }
    this.close();
  }
}
