import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { TeacherGroupService, Teacher, CreateTeacherGroupRequest } from '../../../services/teacher-group.service';
import { DepartmentService, Department } from '../../../services/department.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';

interface TeacherDisplay {
  id: number;
  name: string;
  department: string;
  email: string;
}

@Component({
  selector: 'app-create-teacher-group-modal',
  templateUrl: './create-teacher-group-modal.component.html',
  styleUrls: ['./create-teacher-group-modal.component.scss']
})
export class CreateTeacherGroupModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;

  groupName: string = '';
  groupDescription: string = '';
  memberSearch: string = '';
  selectedMembers: TeacherDisplay[] = [];
  filteredMembers: TeacherDisplay[] = [];
  allTeachers: TeacherDisplay[] = [];
  
  // Department selection
  selectedDepartmentId: number | null = null;
  departments: Department[] = [];
  isLoadingDepartments: boolean = false;
  
  // UI State
  isLoading: boolean = false;
  isLoadingTeachers: boolean = false;

  institutionId: number | null = null;
  creatorId: number | null = null;

  constructor(
    private templateRouter: TemplateRouterService,
    private teacherGroupService: TeacherGroupService,
    private departmentService: DepartmentService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    // Prevent body scroll when modal is open
    document.body.style.overflow = 'hidden';
    
    // Get institution ID and creator ID from auth service
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.creatorId = this.authService.getCurrentUserId();
    
    // Override with bindingData if provided
    if (this.bindingData) {
      this.institutionId = this.bindingData.institutionId || this.institutionId;
      this.creatorId = this.bindingData.creatorId || this.creatorId;
    }
    
    if (!this.institutionId || !this.creatorId) {
      this.toastService.showError('No institution or user ID available. Please login again.');
      return;
    }
    
    // Load departments and teachers
    this.applyAiBindingPrefill();
    this.loadDepartments();
    this.loadTeachers();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const name = firstAiScalar(b, 'name', 'groupName');
    if (name !== null) this.groupName = String(name);
    const desc = firstAiScalar(b, 'description');
    if (desc !== null) this.groupDescription = String(desc);
  }

  ngOnDestroy(): void {
    // Restore body scroll when modal is closed
    document.body.style.overflow = '';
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
    // Reload teachers filtered by department
    this.loadTeachers();
  }

  loadTeachers(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      this.isLoadingTeachers = false;
      return;
    }

    this.isLoadingTeachers = true;
    
    // Filter teachers by department if selected
    const departmentId = this.selectedDepartmentId || undefined;
    this.teacherGroupService.getAllTeachers(this.institutionId, departmentId).subscribe({
      next: (teachers: Teacher[]) => {
        // Convert Teacher API model to TeacherDisplay for UI
        this.allTeachers = teachers.map(t => ({
          id: t.id,
          name: `${t.firstName} ${t.lastName}`.trim(),
          department: t.departmentName || t.department || 'N/A',
          email: t.email
        }));
        this.isLoadingTeachers = false;
      },
      error: (error) => {
        console.error('Error loading teachers:', error);
        const errorMessage = error.error?.msg || 'Failed to load teachers. Please try again.';
        this.toastService.showError(errorMessage);
        this.isLoadingTeachers = false;
        // Fallback to empty array
        this.allTeachers = [];
      }
    });
  }

  onSearchMembers(): void {
    if (!this.memberSearch || this.memberSearch.trim() === '') {
      this.filteredMembers = [];
      return;
    }

    const searchTerm = this.memberSearch.toLowerCase().trim();
    this.filteredMembers = this.allTeachers.filter(teacher => {
      const isSelected = this.selectedMembers.some(m => m.id === teacher.id);
      if (isSelected) return false;

      return (
        teacher.name.toLowerCase().includes(searchTerm) ||
        teacher.department.toLowerCase().includes(searchTerm) ||
        teacher.email.toLowerCase().includes(searchTerm)
      );
    });
  }

  addMember(member: TeacherDisplay): void {
    // Check if member is already selected
    if (!this.selectedMembers.some(m => m.id === member.id)) {
      this.selectedMembers.push(member);
      this.memberSearch = '';
      this.filteredMembers = [];
    }
  }

  removeMember(member: TeacherDisplay): void {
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
    if (!this.groupName || this.selectedMembers.length === 0) {
      this.toastService.showError('Please provide a group name and select at least one member.');
      return;
    }

    if (!this.selectedDepartmentId) {
      this.toastService.showError('Please select a department for the teacher group.');
      return;
    }

    if (!this.institutionId || !this.creatorId) {
      this.toastService.showError('No institution or user ID available. Please login again.');
      return;
    }

    this.isLoading = true;

    const request: CreateTeacherGroupRequest = {
      groupName: this.groupName.trim(),
      description: this.groupDescription?.trim() || '',
      institutionId: this.institutionId,
      departmentId: this.selectedDepartmentId,
      memberIds: this.selectedMembers.map(m => m.id),
      creatorId: this.creatorId
    };

    this.teacherGroupService.createGroup(request).subscribe({
      next: (response) => {
        console.log('Teacher group created successfully:', response);
        this.isLoading = false;
        this.toastService.showSuccess('Teacher group created successfully!');
        this.close();
      },
      error: (error) => {
        console.error('Error creating teacher group:', error);
        const errorMessage = error.error?.msg || error.message || 'Failed to create teacher group. Please try again.';
        this.toastService.showError(errorMessage);
        this.isLoading = false;
      }
    });
  }

  close(): void {
    this.templateRouter.close('create-teacher-group');
  }
}
