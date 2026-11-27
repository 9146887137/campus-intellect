import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { WorkGroupService, CreateWorkGroupRequest, Member, WorkGroup } from '../../../services/work-group.service';
import { TeacherGroupService, Teacher } from '../../../services/teacher-group.service';
import { StudentService, StudentResponse } from '../../../services/student.service';
import { DepartmentService, Department } from '../../../services/department.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';
import { Subject, Observable } from 'rxjs';
import { debounceTime, distinctUntilChanged } from 'rxjs/operators';

interface MemberDisplay {
  id: number;
  name: string;
  email: string;
  department?: string;
  departmentId?: number;
  classId?: number;
}

@Component({
  selector: 'app-work-group-modal',
  templateUrl: './work-group-modal.component.html',
  styleUrls: ['./work-group-modal.component.scss']
})
export class WorkGroupModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;

  groupType: 'TEACHER' | 'STUDENT' = 'TEACHER';
  groupName: string = '';
  groupDescription: string = '';
  memberSearch: string = '';
  selectedMembers: MemberDisplay[] = [];
  filteredMembers: MemberDisplay[] = [];
  allMembers: MemberDisplay[] = [];
  
  // Department and Class selection
  selectedDepartmentId: number | null = null;
  selectedClassId: number | null = null;
  departments: Department[] = [];
  classes: ClassInfo[] = [];
  isLoadingDepartments: boolean = false;
  isLoadingClasses: boolean = false;
  
  isLoading: boolean = false;
  isLoadingMembers: boolean = false;
  isEditMode: boolean = false;
  groupId: number | null = null;

  institutionId: number | null = null;
  creatorId: number | null = null;
  currentUserId: number | null = null;
  isStudent: boolean = false;

  private searchTerms = new Subject<string>();

  constructor(
    private templateRouter: TemplateRouterService,
    private workGroupService: WorkGroupService,
    private teacherGroupService: TeacherGroupService,
    private studentService: StudentService,
    private departmentService: DepartmentService,
    private classService: ClassService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    
    // Get IDs from auth service
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.creatorId = this.authService.getCurrentUserId();
    this.currentUserId = this.authService.getCurrentUserId();
    
    // Override with bindingData if provided
    if (this.bindingData) {
      this.institutionId = this.bindingData.institutionId || this.institutionId;
      this.creatorId = this.bindingData.creatorId || this.creatorId;
      this.currentUserId = this.bindingData.currentUserId || this.currentUserId;
      this.isStudent = this.bindingData.isStudent || false;
      
      if (this.bindingData.group) {
        this.isEditMode = true;
        this.groupId = this.bindingData.group.id;
        this.groupType = this.bindingData.group.type;
        this.groupName = this.bindingData.group.groupName;
        this.groupDescription = this.bindingData.group.description || '';
        this.loadGroupData(this.bindingData.group);
      } else {
        if (this.bindingData.type) {
          this.groupType = this.bindingData.type;
        }
        this.applyAiBindingPrefill();
      }
    }

    this.loadDepartments();
    // Only load members if not in edit mode (edit mode will load after group data is set)
    if (!this.isEditMode) {
      this.loadMembers();
    }

    this.searchTerms.pipe(
      debounceTime(150),
      distinctUntilChanged()
    ).subscribe(term => {
      this.filterMembers(term);
    });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData'] && !this.isEditMode) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object' || this.isEditMode) return;
    const name = firstAiScalar(b, 'name', 'groupName');
    if (name !== null) this.groupName = String(name);
    const desc = firstAiScalar(b, 'description');
    if (desc !== null) this.groupDescription = String(desc);
    const ty = firstAiScalar(b, 'type');
    if (ty === 'TEACHER' || ty === 'STUDENT') {
      this.groupType = ty;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
    this.searchTerms.unsubscribe();
  }

  loadGroupData(group: WorkGroup): void {
    // Set department and class from group data
    if (group.departmentId) {
      this.selectedDepartmentId = group.departmentId;
    }
    if (group.classId) {
      this.selectedClassId = group.classId;
    }
    
    // Set selected members
    this.selectedMembers = (group.members || []).map(m => ({
      id: m.teacherId || m.studentId || 0,
      name: m.teacherName || m.studentName || '',
      email: m.email || '',
      department: m.department,
      departmentId: group.departmentId,
      classId: group.classId
    }));
    
    // Load classes if department is set and group type is STUDENT
    // loadClasses will call loadMembers after classes are loaded
    if (this.groupType === 'STUDENT' && this.selectedDepartmentId) {
      this.loadClasses();
    } else {
      // For teacher groups or if no department, load members directly
      this.loadMembers();
    }
  }

  loadDepartments(): void {
    if (!this.institutionId) return;
    
    this.isLoadingDepartments = true;
    this.departmentService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (departments) => {
        this.departments = departments;
        this.isLoadingDepartments = false;
      },
      error: (error) => {
        console.error('Error loading departments:', error);
        this.isLoadingDepartments = false;
      }
    });
  }

  onDepartmentChange(): void {
    this.selectedClassId = null;
    this.classes = [];
    
    if (this.groupType === 'STUDENT' && this.selectedDepartmentId) {
      this.loadClasses();
    }
    
    // Reload members with new department filter
    this.loadMembers();
  }

  onClassChange(): void {
    // Reload members with new class filter
    this.loadMembers();
  }

  loadClasses(): void {
    if (!this.selectedDepartmentId) return;
    
    this.isLoadingClasses = true;
    this.classService.getAllByDepartmentId(this.selectedDepartmentId).subscribe({
      next: (classes) => {
        this.classes = classes;
        this.isLoadingClasses = false;
        // After classes are loaded, reload members if in edit mode to ensure correct filtering
        if (this.isEditMode && this.groupType === 'STUDENT') {
          this.loadMembers();
        }
      },
      error: (error) => {
        console.error('Error loading classes:', error);
        this.isLoadingClasses = false;
      }
    });
  }

  loadMembers(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      this.isLoadingMembers = false;
      return;
    }

    this.isLoadingMembers = true;
    
    if (this.groupType === 'TEACHER') {
      // For teacher groups, filter by department if selected
      const departmentId = this.selectedDepartmentId || undefined;
      this.teacherGroupService.getAllTeachers(this.institutionId, departmentId).subscribe({
        next: (teachers: Teacher[]) => {
          this.allMembers = teachers.map(t => ({
            id: t.id,
            name: `${t.firstName} ${t.lastName}`.trim(),
            department: t.departmentName || t.department || 'N/A',
            departmentId: t.departmentId,
            email: t.email
          }));
          if (this.isEditMode && this.bindingData?.group) {
            const existingMemberIds = this.selectedMembers.map(m => m.id);
            this.allMembers = this.allMembers.filter(m => !existingMemberIds.includes(m.id));
          }
          this.isLoadingMembers = false;
        },
        error: (error) => {
          console.error('Error loading teachers:', error);
          this.toastService.showError(error.error?.msg || 'Failed to load teachers. Please try again.');
          this.isLoadingMembers = false;
          this.allMembers = [];
        }
      });
    } else {
      // For student groups, use backend endpoints to filter by department and class
      let studentObservable: Observable<StudentResponse[]>;
      
      // If class is selected, use class endpoint (most specific)
      if (this.selectedClassId) {
        studentObservable = this.studentService.getAllByClassId(this.selectedClassId);
      }
      // If only department is selected, use department endpoint
      else if (this.selectedDepartmentId) {
        studentObservable = this.studentService.getAllByDepartmentId(this.institutionId, this.selectedDepartmentId);
      }
      // Otherwise, get all students from institution
      else {
        studentObservable = this.studentService.getAll(this.institutionId);
      }
      
      studentObservable.subscribe({
        next: (students: StudentResponse[]) => {
          this.allMembers = students.map(s => ({
            id: s.id,
            name: `${s.firstName} ${s.lastName}`.trim(),
            department: s.departmentName || s.className || 'N/A',
            departmentId: s.departmentId,
            classId: s.classId,
            email: s.email || ''
          }));
          if (this.isEditMode && this.bindingData?.group) {
            const existingMemberIds = this.selectedMembers.map(m => m.id);
            this.allMembers = this.allMembers.filter(m => !existingMemberIds.includes(m.id));
          }
          this.isLoadingMembers = false;
        },
        error: (error: any) => {
          console.error('Error loading students:', error);
          this.toastService.showError(error.error?.msg || 'Failed to load students. Please try again.');
          this.isLoadingMembers = false;
          this.allMembers = [];
        }
      });
    }
  }

  onGroupTypeChange(type: 'TEACHER' | 'STUDENT'): void {
    this.groupType = type;
    this.selectedMembers = [];
    this.memberSearch = '';
    this.filteredMembers = [];
    this.selectedDepartmentId = null;
    this.selectedClassId = null;
    this.classes = [];
    this.loadMembers();
  }

  onSearchMembers(): void {
    this.searchTerms.next(this.memberSearch);
  }

  filterMembers(searchTerm: string): void {
    if (!searchTerm || searchTerm.trim() === '') {
      this.filteredMembers = [];
      return;
    }

    const term = searchTerm.toLowerCase().trim();
    this.filteredMembers = this.allMembers.filter(member => {
      const isSelected = this.selectedMembers.some(m => m.id === member.id);
      if (isSelected) return false;

      return (
        member.name.toLowerCase().includes(term) ||
        member.email.toLowerCase().includes(term) ||
        (member.department && member.department.toLowerCase().includes(term))
      );
    });
  }

  addMember(member: MemberDisplay): void {
    if (!this.selectedMembers.some(m => m.id === member.id)) {
      this.selectedMembers.push(member);
      this.memberSearch = '';
      this.filteredMembers = [];
    }
  }

  removeMember(member: MemberDisplay): void {
    this.selectedMembers = this.selectedMembers.filter(m => m.id !== member.id);
  }

  getInitials(name: string): string {
    const parts = name.split(' ');
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return name.substring(0, 2).toUpperCase();
  }

  onSubmit(): void {
    if (!this.groupName || !this.groupDescription || this.selectedMembers.length === 0) {
      this.toastService.showError('Please provide group name, description and select at least one member.');
      return;
    }

    // For student groups, validate department and class are selected
    if (this.groupType === 'STUDENT') {
      if (!this.selectedDepartmentId) {
        this.toastService.showError('Please select a department for the student group.');
        return;
      }
      if (!this.selectedClassId) {
        this.toastService.showError('Please select a class for the student group.');
        return;
      }
    }

    // For teacher groups, validate department is selected
    if (this.groupType === 'TEACHER') {
      if (!this.selectedDepartmentId) {
        this.toastService.showError('Please select a department for the teacher group.');
        return;
      }
    }

    if (!this.institutionId || !this.creatorId) {
      this.toastService.showError('No institution or user ID available. Please login again.');
      return;
    }

    this.isLoading = true;

    const request: CreateWorkGroupRequest = {
      groupName: this.groupName.trim(),
      description: this.groupDescription.trim(),
      institutionId: this.institutionId,
      departmentId: this.selectedDepartmentId || undefined,
      classId: this.groupType === 'STUDENT' ? (this.selectedClassId || undefined) : undefined,
      memberIds: this.selectedMembers.map(m => m.id),
      creatorId: this.creatorId,
      type: this.groupType
    };

    if (this.isEditMode && this.groupId) {
      if (this.groupType === 'TEACHER') {
        this.workGroupService.updateTeacherGroup(this.groupId, request).subscribe({
          next: () => {
            this.toastService.showSuccess('Teacher group updated successfully!');
            this.isLoading = false;
            this.close();
          },
          error: (error) => {
            this.toastService.showError(error.error?.msg || 'Failed to update teacher group. Please try again.');
            this.isLoading = false;
          }
        });
      } else {
        this.workGroupService.updateStudentGroup(this.groupId, request).subscribe({
          next: () => {
            this.toastService.showSuccess('Student group updated successfully!');
            this.isLoading = false;
            this.close();
          },
          error: (error) => {
            this.toastService.showError(error.error?.msg || 'Failed to update student group. Please try again.');
            this.isLoading = false;
          }
        });
      }
    } else {
      if (this.groupType === 'TEACHER') {
        this.workGroupService.createTeacherGroup(request).subscribe({
          next: () => {
            this.toastService.showSuccess('Teacher group created successfully!');
            this.isLoading = false;
            this.close();
          },
          error: (error) => {
            this.toastService.showError(error.error?.msg || 'Failed to create teacher group. Please try again.');
            this.isLoading = false;
          }
        });
      } else {
        this.workGroupService.createStudentGroup(request).subscribe({
          next: () => {
            this.toastService.showSuccess('Student group created successfully!');
            this.isLoading = false;
            this.close();
          },
          error: (error) => {
            this.toastService.showError(error.error?.msg || 'Failed to create student group. Please try again.');
            this.isLoading = false;
          }
        });
      }
    }
  }

  close(): void {
    this.templateRouter.close('work-group-modal');
  }
}
