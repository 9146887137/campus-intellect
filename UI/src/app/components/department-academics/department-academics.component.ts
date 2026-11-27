import { Component, OnInit, OnChanges, SimpleChanges, Input } from '@angular/core';
import { SubjectService, Subject, SubjectRequest } from '../../services/subject.service';
import { ClassService, ClassInfo } from '../../services/class.service';
import { TeacherGroupService, Teacher } from '../../services/teacher-group.service';
import { ToastService } from '../../services/toast.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-department-academics',
  templateUrl: './department-academics.component.html',
  styleUrls: ['./department-academics.component.scss']
})
export class DepartmentAcademicsComponent implements OnInit, OnChanges {
  @Input() bindingData: any;
  /** When true, component runs inside AI chat right panel (modal overlay is panel-scoped). */
  @Input() hideCloseButton = false;

  departmentId: number | null = null;
  institutionId: number | null = null;
  institutionDisplayName = 'Campus Intellect';
  departmentDisplayName: string | null = null;

  classes: ClassInfo[] = [];
  subjects: { [classId: number]: Subject[] } = {};
  selectedClassId: number | null = null;
  availableTeachers: Teacher[] = [];
  
  showAddSubjectForm = false;
  newSubject: SubjectRequest = {
    classId: 0,
    subjectName: '',
    subjectCode: '',
    academicType: 'ANNUAL',
    description: '',
    credits: 0,
    maxMarks: 100,
    subjectTeacherId: undefined
  };
  
  editingSubject: Subject | null = null;
  isLoading = false;
  isLoadingClasses = false;
  isLoadingSubjects = false;

  constructor(
    private subjectService: SubjectService,
    private classService: ClassService,
    private teacherGroupService: TeacherGroupService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    const info = this.authService.getInstitutionInfo();
    if (info?.institutionName?.trim()) {
      this.institutionDisplayName = info.institutionName.trim();
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyBindingData();
    }
  }

  /** Normalize IDs (API/chat may send strings) and load classes/teachers when department is known */
  private applyBindingData(): void {
    if (this.bindingData) {
      const rawDept = this.bindingData.departmentId;
      const rawInst = this.bindingData.institutionId;
      const dNum = Number(rawDept);
      const iNum = Number(rawInst);
      this.departmentId = rawDept != null && rawDept !== '' && !Number.isNaN(dNum) ? dNum : null;
      this.institutionId = rawInst != null && rawInst !== '' && !Number.isNaN(iNum) ? iNum : null;
      const dn = this.bindingData.departmentName;
      if (typeof dn === 'string' && dn.trim()) {
        this.departmentDisplayName = dn.trim();
      }
    }

    if (!this.institutionId) {
      this.institutionId = this.authService.getCurrentInstitutionId();
    }

    if (this.departmentId) {
      this.classes = [];
      this.subjects = {};
      this.selectedClassId = null;
      this.loadClasses();
      this.loadTeachers();
    }
  }

  loadClasses(): void {
    if (!this.departmentId) return;
    
    this.isLoadingClasses = true;
    this.classService.getAllByDepartmentId(this.departmentId).subscribe({
      next: (classes) => {
        this.classes = classes;
        this.isLoadingClasses = false;
        
        // Load subjects for all classes
        classes.forEach(classItem => {
          this.loadSubjectsForClass(classItem.id);
        });
      },
      error: (error) => {
        console.error('Error loading classes:', error);
        this.toastService.showError('Failed to load classes');
        this.isLoadingClasses = false;
      }
    });
  }

  loadSubjectsForClass(classId: number): void {
    this.isLoadingSubjects = true;
    this.subjectService.getAllByClassId(classId).subscribe({
      next: (subjects) => {
        this.subjects[classId] = subjects;
        this.isLoadingSubjects = false;
      },
      error: (error) => {
        console.error('Error loading subjects:', error);
        this.isLoadingSubjects = false;
      }
    });
  }

  loadTeachers(): void {
    if (!this.institutionId || !this.departmentId) return;
    
    this.teacherGroupService.getAllTeachers(this.institutionId, this.departmentId).subscribe({
      next: (teachers) => {
        this.availableTeachers = teachers;
      },
      error: (error) => {
        console.error('Error loading teachers:', error);
      }
    });
  }

  selectClass(classId: number): void {
    this.selectedClassId = classId;
    this.newSubject.classId = classId;
    
    if (!this.subjects[classId]) {
      this.loadSubjectsForClass(classId);
    }
  }

  openAddSubjectForm(classId: number): void {
    this.selectedClassId = classId;
    this.newSubject = {
      classId: classId,
      subjectName: '',
      subjectCode: '',
      academicType: 'ANNUAL',
      description: '',
      credits: 0,
      maxMarks: 100,
      subjectTeacherId: undefined
    };
    this.editingSubject = null;
    if (this.availableTeachers.length === 0 && this.institutionId && this.departmentId) {
      this.loadTeachers();
    }
    this.showAddSubjectForm = true;
  }

  editSubject(subject: Subject): void {
    this.editingSubject = subject;
    this.selectedClassId = subject.classId;
    this.newSubject = {
      classId: subject.classId,
      subjectName: subject.subjectName,
      subjectCode: subject.subjectCode,
      academicType: subject.academicType,
      description: subject.description || '',
      credits: subject.credits || 0,
      maxMarks: subject.maxMarks || 100,
      subjectTeacherId: subject.subjectTeacherId
    };
    if (this.availableTeachers.length === 0 && this.institutionId && this.departmentId) {
      this.loadTeachers();
    }
    this.showAddSubjectForm = true;
  }

  saveSubject(): void {
    if (!this.newSubject.subjectName || !this.newSubject.subjectCode) {
      this.toastService.showError('Please fill in subject name and code');
      return;
    }

    if (this.newSubject.subjectTeacherId == null) {
      this.toastService.showError('Choose a subject teacher from this department. Only teachers assigned to this department can be selected.');
      return;
    }

    if (this.availableTeachers.length === 0) {
      this.toastService.showError('No teachers in this department. Add teachers to the department first, then assign the subject.');
      return;
    }

    this.isLoading = true;
    
    if (this.editingSubject) {
      // Update existing subject
      this.subjectService.update(this.editingSubject.id, this.newSubject).subscribe({
        next: (updatedSubject) => {
          const classId = updatedSubject.classId;
          const index = this.subjects[classId]?.findIndex(s => s.id === updatedSubject.id);
          if (index !== undefined && index > -1 && this.subjects[classId]) {
            this.subjects[classId][index] = updatedSubject;
          }
          this.toastService.showSuccess('Subject updated successfully');
          this.cancelSubjectForm();
          this.isLoading = false;
        },
        error: (error) => {
          console.error('Error updating subject:', error);
          this.toastService.showError(error.message || 'Failed to update subject');
          this.isLoading = false;
        }
      });
    } else {
      // Create new subject
      this.subjectService.create(this.newSubject).subscribe({
        next: (newSubject) => {
          if (!this.subjects[newSubject.classId]) {
            this.subjects[newSubject.classId] = [];
          }
          this.subjects[newSubject.classId].push(newSubject);
          this.toastService.showSuccess('Subject added successfully');
          this.cancelSubjectForm();
          this.isLoading = false;
        },
        error: (error) => {
          console.error('Error creating subject:', error);
          this.toastService.showError(error.message || 'Failed to add subject');
          this.isLoading = false;
        }
      });
    }
  }

  deleteSubject(subject: Subject): void {
    if (!confirm(`Are you sure you want to delete "${subject.subjectName}"?`)) {
      return;
    }

    this.subjectService.delete(subject.id).subscribe({
      next: () => {
        const classId = subject.classId;
        if (this.subjects[classId]) {
          this.subjects[classId] = this.subjects[classId].filter(s => s.id !== subject.id);
        }
        this.toastService.showSuccess('Subject deleted successfully');
      },
      error: (error) => {
        console.error('Error deleting subject:', error);
        this.toastService.showError(error.message || 'Failed to delete subject');
      }
    });
  }

  cancelSubjectForm(): void {
    this.showAddSubjectForm = false;
    this.editingSubject = null;
    this.newSubject = {
      classId: 0,
      subjectName: '',
      subjectCode: '',
      academicType: 'ANNUAL',
      description: '',
      credits: 0,
      maxMarks: 100,
      subjectTeacherId: undefined
    };
  }

  getSubjectsForClass(classId: number): Subject[] {
    return this.subjects[classId] || [];
  }

  getClassById(classId: number): ClassInfo | undefined {
    return this.classes.find(c => c.id === classId);
  }
}
