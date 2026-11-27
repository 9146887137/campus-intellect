import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener } from '@angular/core';
import { TemplateRouterService } from '../../../services/template-router.service';
import { DepartmentService } from '../../../services/department.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';
import { TeacherGroupService, Teacher } from '../../../services/teacher-group.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { ContentGenerationService } from '../../../services/content-generation.service';

@Component({
  selector: 'app-create-department-modal',
  templateUrl: './create-department-modal.component.html',
  styleUrls: ['./create-department-modal.component.scss']
})
export class CreateDepartmentModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;
  
  activeTab: 'details' | 'teachers' | 'classes' = 'details';
  
  // Department Details
  formData: any = {
    name: '',
    departmentCode: '',
    description: '',
    institutionId: null
  };
  
  // Teachers Section
  availableTeachers: Teacher[] = [];
  selectedTeacherIds: number[] = [];
  selectedHodId: number | null = null;
  isLoadingTeachers = false;
  
  // Classes Section
  classes: ClassInfo[] = [];
  allInstitutionClasses: ClassInfo[] = []; // All classes in the institution to check for duplicate class teachers
  newClass: any = {
    className: '',
    academicYear: new Date().getFullYear(),
    section: 'A',
    classType: 'UNDERGRADUATE',
    description: '',
    maxStudents: 50,
    classTeacherId: null
  };
  availableClassTeachers: Teacher[] = [];
  departmentTeachersForClass: Teacher[] = [];
  isAddingClass = false;
  isGeneratingCode = false;
  isGeneratingDescription = false;

  isLoading = false;
  institutionId: number | null = null;
  departmentId: number | null = null;
  isEditMode = false;

  constructor(
    private templateRouter: TemplateRouterService,
    private departmentService: DepartmentService,
    private toastService: ToastService,
    private authService: AuthService,
    private teacherGroupService: TeacherGroupService,
    private classService: ClassService,
    private contentGenerationService: ContentGenerationService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.institutionId = this.authService.getCurrentInstitutionId() ?? this.bindingData?.institutionId ?? null;
    this.formData.institutionId = this.institutionId;
    
    // Check if editing existing department
    if (this.bindingData?.department) {
      this.isEditMode = true;
      this.departmentId = this.bindingData.department.id;
      this.loadDepartmentData(this.bindingData.department);
    } else {
      this.applyAiBindingPrefill();
      this.loadTeachers();
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData'] && !this.isEditMode && !this.bindingData?.department) {
      this.applyAiBindingPrefill();
    }
  }

  /**
   * Maps AI slot-filling / WebSocket bindingData into the create form (skips metadata keys).
   */
  private applyAiBindingPrefill(): void {
    const d = this.bindingData;
    if (!d || typeof d !== 'object' || d.department) {
      return;
    }
    const s = (v: unknown): string | null => {
      if (v === undefined || v === null) return null;
      const t = String(v).trim();
      return t === '' ? null : t;
    };
    const name = s(d.name);
    const code = s(d.departmentCode);
    const desc = d.description !== undefined && d.description !== null ? String(d.description) : null;
    if (name) {
      this.formData.name = name;
    }
    if (code) {
      this.formData.departmentCode = code;
    }
    if (desc !== null) {
      this.formData.description = desc;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  @HostListener('document:keydown.escape', ['$event'])
  onEscapeKey(event: KeyboardEvent): void {
    this.close();
  }

  loadDepartmentData(department: any): void {
    this.formData = {
      name: department.name || '',
      departmentCode: department.departmentCode || '',
      description: department.description || '',
      institutionId: department.institutionId || this.institutionId
    };
    
    // Load department teachers
    if (this.departmentId) {
      this.loadDepartmentTeachers();
      this.loadDepartmentTeachersForClass();
      this.loadClasses();
      // Load all institution classes to check for duplicate class teachers
      if (this.institutionId) {
        this.loadAllInstitutionClasses();
      }
    }
  }

  loadDepartmentTeachersForClass(): void {
    if (!this.departmentId) return;
    
    this.departmentService.getDepartmentTeachers(this.departmentId).subscribe({
      next: (teachers) => {
        this.departmentTeachersForClass = teachers.map((t: any) => ({
          id: t.id,
          teacherId: t.teacherId || '',
          firstName: t.firstName || t.first_name || '',
          lastName: t.lastName || t.last_name || '',
          email: t.email || ''
        }));
      },
      error: (error) => {
        console.error('Error loading department teachers for class:', error);
      }
    });
  }

  loadTeachers(): void {
    if (!this.institutionId) {
      return;
    }
    // Use available-for-department: excludes teachers already assigned to other departments
    this.isLoadingTeachers = true;
    this.teacherGroupService.getAvailableForDepartmentAssignment(this.institutionId, this.departmentId ?? undefined).subscribe({
      next: (teachers) => {
        this.availableTeachers = teachers;
        this.availableClassTeachers = teachers;
        this.isLoadingTeachers = false;
      },
      error: (error) => {
        console.error('Error loading teachers:', error);
        this.toastService.showError('Failed to load teachers');
        this.isLoadingTeachers = false;
      }
    });
  }

  loadDepartmentTeachers(): void {
    if (!this.departmentId) return;
    
    this.departmentService.getDepartmentTeachers(this.departmentId).subscribe({
      next: (teachers) => {
        this.selectedTeacherIds = teachers.map((t: any) => t.id);
        // Find HOD
        const hod = teachers.find((t: any) => t.type === 'HOD');
        if (hod) {
          this.selectedHodId = hod.id;
        }
      },
      error: (error) => {
        console.error('Error loading department teachers:', error);
      }
    });
  }

  loadClasses(): void {
    if (!this.departmentId) return;
    
    this.classService.getAllByDepartmentId(this.departmentId).subscribe({
      next: (classes) => {
        this.classes = classes;
      },
      error: (error) => {
        console.error('Error loading classes:', error);
      }
    });
  }

  loadAllInstitutionClasses(): void {
    if (!this.institutionId) return;
    
    this.classService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (classes) => {
        this.allInstitutionClasses = classes;
      },
      error: (error) => {
        console.error('Error loading institution classes:', error);
      }
    });
  }

  goToClassesTab(): void {
    this.loadClasses();
    this.loadDepartmentTeachersForClass();
    this.activeTab = 'classes';
  }

  onTabChange(tab: 'details' | 'teachers' | 'classes'): void {
    this.activeTab = tab;
    
    if (tab === 'teachers') {
      this.loadTeachers();
    } else if (tab === 'classes') {
      if (this.departmentId) {
        this.loadClasses();
        this.loadDepartmentTeachersForClass();
      }
      // Load all institution classes to check for duplicate class teachers
      if (this.institutionId) {
        this.loadAllInstitutionClasses();
      }
      // Load teachers for class teacher selection (create mode only)
      if (!this.departmentId && this.availableClassTeachers.length === 0) {
        this.loadTeachers();
      }
    }
  }

  toggleTeacherSelection(teacherId: number): void {
    const index = this.selectedTeacherIds.indexOf(teacherId);
    if (index > -1) {
      this.selectedTeacherIds.splice(index, 1);
      if (this.selectedHodId === teacherId) {
        this.selectedHodId = null;
      }
    } else {
      this.selectedTeacherIds.push(teacherId);
    }
  }

  setHOD(teacherId: number): void {
    if (this.selectedTeacherIds.includes(teacherId)) {
      this.selectedHodId = this.selectedHodId === teacherId ? null : teacherId;
    } else {
      this.toastService.showError('Please select the teacher first before setting as HOD');
    }
  }

  isTeacherSelected(teacherId: number): boolean {
    return this.selectedTeacherIds.includes(teacherId);
  }

  isHOD(teacherId: number): boolean {
    return this.selectedHodId === teacherId;
  }

  addClass(): void {
    if (!this.newClass.className || !this.newClass.section) {
      this.toastService.showError('Please fill in class name and section');
      return;
    }

    // Allow adding classes even before department is created
    // Classes will be saved when department is created
    if (!this.departmentId && !this.formData.name) {
      this.toastService.showError('Please enter department name first');
      return;
    }

    // Check if class teacher is already assigned to another class (both local and from institution)
    if (this.newClass.classTeacherId) {
      // Check in local classes
      const teacherAlreadyAssignedLocally = this.classes.some(
        c => c.classTeacherId === this.newClass.classTeacherId
      );
      
      // Check in all institution classes
      const teacherAlreadyAssignedInInstitution = this.allInstitutionClasses.some(
        c => c.classTeacherId === this.newClass.classTeacherId
      );
      
      if (teacherAlreadyAssignedLocally || teacherAlreadyAssignedInInstitution) {
        this.toastService.showError('This teacher is already assigned as class teacher to another class. A teacher can only be class teacher of one class at a time.');
        return;
      }
    }

    // If department is not created yet, just add to local list
    if (!this.departmentId) {
      // Add to local classes array - will be created when department is saved
      this.classes.push({
        ...this.newClass,
        id: Date.now(), // Temporary ID
        institutionId: this.institutionId,
        departmentId: null
      } as any);
      this.resetNewClassForm();
      this.toastService.showSuccess('Class added (will be saved when department is created)');
      return;
    }

    this.isAddingClass = true;
    const classData = {
      ...this.newClass,
      institutionId: this.institutionId,
      departmentId: this.departmentId
    };

    this.classService.create(classData).subscribe({
      next: (newClass) => {
        this.classes.push(newClass);
        // Update all institution classes list
        this.allInstitutionClasses.push(newClass);
        this.resetNewClassForm();
        this.toastService.showSuccess('Class added successfully');
        this.isAddingClass = false;
      },
      error: (error) => {
        console.error('Error adding class:', error);
        const errorMsg = error.error?.msg || error.message || 'Failed to add class';
        this.toastService.showError(errorMsg);
        this.isAddingClass = false;
      }
    });
  }

  resetNewClassForm(): void {
    this.newClass = {
      className: '',
      academicYear: new Date().getFullYear(),
      section: 'A',
      classType: 'UNDERGRADUATE',
      description: '',
      maxStudents: 50,
      classTeacherId: null
    };
  }

  deleteClass(classId: number): void {
    if (confirm('Are you sure you want to delete this class?')) {
      // Temporary IDs (timestamps) - not yet persisted, just remove locally
      if (classId > 1000000000000) {
        this.classes = this.classes.filter(c => c.id !== classId);
        this.allInstitutionClasses = this.allInstitutionClasses.filter(c => c.id !== classId);
        this.toastService.showSuccess('Class removed');
        return;
      }
      this.classService.delete(classId).subscribe({
        next: () => {
          this.classes = this.classes.filter(c => c.id !== classId);
          this.allInstitutionClasses = this.allInstitutionClasses.filter(c => c.id !== classId);
          this.toastService.showSuccess('Class removed');
        },
        error: (error) => {
          console.error('Error deleting class:', error);
          this.toastService.showError(error.message || 'Failed to delete class');
        }
      });
    }
  }

  getAvailableClassTeachers(): Teacher[] {
    // Get all teacher IDs that are already assigned as class teachers
    // Check both local classes and all institution classes
    const assignedTeacherIds = new Set<number>();
    
    // Add from local classes (being created/edited)
    this.classes.forEach(c => {
      if (c.classTeacherId) {
        assignedTeacherIds.add(c.classTeacherId);
      }
    });
    
    // Add from all institution classes (to prevent duplicates across all classes)
    this.allInstitutionClasses.forEach(c => {
      if (c.classTeacherId) {
        assignedTeacherIds.add(c.classTeacherId);
      }
    });
    
    // In edit mode: use only department teachers (mapped to this department)
    if (this.isEditMode && this.departmentId) {
      return this.departmentTeachersForClass.filter(teacher =>
        !assignedTeacherIds.has(teacher.id)
      );
    }
    
    // Create mode: use teachers selected for the department (from availableTeachers)
    const sourceTeachers = this.availableTeachers.filter(t =>
      this.selectedTeacherIds.includes(t.id)
    );
    return sourceTeachers.filter(teacher =>
      !assignedTeacherIds.has(teacher.id)
    );
  }

  generateDescription(): void {
    const name = this.formData.name?.trim();
    if (!name) {
      this.toastService.showError('Please enter department name first');
      return;
    }
    this.isGeneratingDescription = true;
    this.contentGenerationService.generateDepartmentDescription(name).subscribe({
      next: (text) => {
        this.isGeneratingDescription = false;
        if (text) {
          this.formData.description = text;
          this.toastService.showSuccess('Description generated');
        } else {
          this.toastService.showError('Could not generate description. Please try again.');
        }
      },
      error: () => {
        this.isGeneratingDescription = false;
        this.toastService.showError('Failed to generate description');
      }
    });
  }

  generateDepartmentCode(): void {
    if (!this.formData.name || this.formData.name.trim().length === 0) {
      this.toastService.showError('Please enter department name first');
      return;
    }

    if (!this.institutionId) {
      this.toastService.showError('Institution ID not available');
      return;
    }

    this.isGeneratingCode = true;
    
    // Call backend API to generate department code
    this.departmentService.generateDepartmentCode(this.formData.name.trim(), this.institutionId).subscribe({
      next: (departmentCode) => {
        this.formData.departmentCode = departmentCode;
        this.isGeneratingCode = false;
        this.toastService.showSuccess('Department code generated successfully');
      },
      error: (error) => {
        console.error('Error generating department code:', error);
        this.toastService.showError(error.message || 'Failed to generate department code');
        this.isGeneratingCode = false;
      }
    });
  }

  onSubmit(): void {
    if (!this.formData.name || !this.formData.departmentCode) {
      this.toastService.showError('Please fill in all required fields.');
      return;
    }

    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }

    this.isLoading = true;
    
    // Use create-with-details endpoint - it accepts institutionId and creates department with basic info only
    const createRequest = {
      name: this.formData.name,
      departmentCode: this.formData.departmentCode,
      description: this.formData.description || '',
      institutionId: this.institutionId,
      teacherIds: [],
      classes: []
    };

    this.departmentService.createWithDetails(createRequest).subscribe({
      next: (department) => {
        this.toastService.showSuccess('Department created! Now assign teachers.');
        this.isLoading = false;
        this.departmentId = department.id;
        this.loadDepartmentTeachersForClass();
        this.loadTeachers();
        this.activeTab = 'teachers';
        if (this.bindingData?.onSuccess) {
          this.bindingData.onSuccess(department);
        }
      },
      error: (error) => {
        console.error('Error creating department:', error);
        this.toastService.showError(error.message || 'Failed to create department');
        this.isLoading = false;
      }
    });
  }

  assignTeachers(): void {
    if (!this.departmentId) {
      this.toastService.showError('Department ID not found');
      return;
    }

    if (this.selectedTeacherIds.length === 0) {
      this.toastService.showError('Please select at least one teacher');
      return;
    }

    this.isLoading = true;
    this.departmentService.assignTeachers(
      this.departmentId,
      this.selectedTeacherIds,
      this.selectedHodId || undefined
    ).subscribe({
      next: () => {
        this.toastService.showSuccess('Teachers assigned! Now add classes.');
        this.isLoading = false;
        this.loadDepartmentTeachers();
        this.loadDepartmentTeachersForClass();
        this.loadTeachers();
        this.loadClasses();
        this.activeTab = 'classes';
        if (this.bindingData?.onSuccess) {
          this.bindingData.onSuccess();
        }
      },
      error: (error) => {
        console.error('Error assigning teachers:', error);
        this.toastService.showError(error.message || 'Failed to assign teachers');
        this.isLoading = false;
      }
    });
  }

  close(): void {
    this.templateRouter.close('create-department');
  }

  getInitials(name: string): string {
    if (!name) return '??';
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }
    return name.substring(0, 2).toUpperCase();
  }

  getAvatarColor(teacher: any): string {
    const colors = ['#9564eb', '#3b82f6', '#10b981', '#f59e0b', '#ef4444', '#ec4899'];
    const index = (teacher.id || 0) % colors.length;
    return colors[index];
  }

  getDisplayTeachers(): Teacher[] {
    // In edit mode, show department teachers first, then available teachers
    if (this.isEditMode && this.departmentId) {
      // Return all available teachers (they will be marked as selected if in selectedTeacherIds)
      return this.availableTeachers;
    }
    return this.availableTeachers;
  }

  getTeacherCount(): number {
    return this.selectedTeacherIds.length;
  }

  removeTeacher(teacherId: number): void {
    if (confirm('Are you sure you want to remove this teacher from the department?')) {
      this.toggleTeacherSelection(teacherId);
      if (this.isEditMode && this.departmentId) {
        // Call API to remove teacher from department
        this.assignTeachers();
      }
    }
  }

  openAddTeacherModal(): void {
    this.templateRouter.navigate('add-teacher', {
      onSuccess: () => {
        this.loadTeachers();
      }
    });
  }

  formatClassType(type: string | undefined | null): string {
    if (!type) return 'N/A';
    const typeMap: { [key: string]: string } = {
      'PRIMARY': 'Primary',
      'SECONDARY': 'Secondary',
      'HIGHER_SECONDARY': 'Higher Secondary',
      'UNDERGRADUATE': 'Undergraduate',
      'POSTGRADUATE': 'Postgraduate',
      'DIPLOMA': 'Diploma',
      'CERTIFICATE': 'Certificate',
      'PHD': 'PhD'
    };
    return typeMap[type] || type;
  }
}
