import { Component, OnInit, OnDestroy, Input, HostListener } from '@angular/core';
import { StudentService, StudentResponse } from '../../../services/student.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';

@Component({
  selector: 'app-students-list',
  templateUrl: './students-list.component.html',
  styleUrls: ['./students-list.component.scss']
})
export class StudentsListComponent implements OnInit, OnDestroy {
  students: StudentResponse[] = [];
  filteredStudents: StudentResponse[] = [];
  loading: boolean = true;
  
  // Filters
  searchTerm: string = '';
  statusFilter: string = '';
  departmentFilter: string = '';
  
  // Selection
  selectedStudents: Set<number> = new Set();
  selectAll: boolean = false;
  
  // Actions
  showActionMenu: number | null = null;
  menuPosition: { top: number; left: number } | null = null;

  /** When true, hides the close button (e.g. when opened from side navigation) */
  @Input() hideCloseButton = false;
  
  // For template
  Math = Math;

  constructor(
    private studentService: StudentService,
    private templateRouter: TemplateRouterService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    this.loadStudents();
  }

  ngOnDestroy(): void {
  }

  loadStudents(): void {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      this.loading = false;
      return;
    }

    this.loading = true;
    this.studentService.getAll(institutionId).subscribe({
      next: (students) => {
        this.students = students;
        this.applyFilters();
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading students:', error);
        this.toastService.showError('Failed to load students. Please try again.');
        this.students = [];
        this.applyFilters();
        this.loading = false;
      }
    });
  }

  applyFilters(): void {
    this.filteredStudents = this.students.filter(student => {
      const fullName = `${student.firstName || ''} ${student.lastName || ''}`.trim().toLowerCase();
      const matchesSearch = !this.searchTerm || 
        fullName.includes(this.searchTerm.toLowerCase()) ||
        (student.studentId && student.studentId.toLowerCase().includes(this.searchTerm.toLowerCase())) ||
        (student.email && student.email.toLowerCase().includes(this.searchTerm.toLowerCase()));
      
      const studentStatus = student.status || 'ACTIVE';
      const matchesStatus = !this.statusFilter || 
        studentStatus.toLowerCase() === this.statusFilter.toLowerCase() ||
        (this.statusFilter === 'Active' && studentStatus === 'ACTIVE') ||
        (this.statusFilter === 'Inactive' && studentStatus === 'INACTIVE');
      
      const matchesDepartment = !this.departmentFilter || 
        (student.className && student.className.includes(this.departmentFilter));
      
      return matchesSearch && matchesStatus && matchesDepartment;
    });
  }

  toggleSelectAll(): void {
    if (this.selectAll) {
      this.filteredStudents.forEach(student => this.selectedStudents.add(student.id));
    } else {
      this.filteredStudents.forEach(student => this.selectedStudents.delete(student.id));
    }
  }

  toggleSelect(studentId: number): void {
    if (this.selectedStudents.has(studentId)) {
      this.selectedStudents.delete(studentId);
    } else {
      this.selectedStudents.add(studentId);
    }
    this.selectAll = this.filteredStudents.every(s => this.selectedStudents.has(s.id));
  }

  toggleActionMenu(studentId: number, event?: Event): void {
    if (event) {
      event.stopPropagation();
      event.preventDefault();
    }
    if (this.showActionMenu === studentId) {
      this.showActionMenu = null;
      this.menuPosition = null;
      return;
    }
    if (event?.target) {
      const rect = (event.target as HTMLElement).getBoundingClientRect();
      const menuWidth = 130;
      let left = rect.right - menuWidth;
      if (left < 8) left = 8;
      this.menuPosition = {
        top: rect.bottom + 6,
        left
      };
    } else {
      this.menuPosition = { top: 0, left: 0 };
    }
    this.showActionMenu = studentId;
  }

  closeActionMenu(): void {
    this.showActionMenu = null;
    this.menuPosition = null;
  }

  onContainerClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }

  getSelectedStudent(): StudentResponse | undefined {
    if (this.showActionMenu == null) return undefined;
    return this.filteredStudents.find(s => s.id === this.showActionMenu);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }

  close(): void {
    this.templateRouter.closeAndReturnToChat('students-list');
  }

  editStudent(student: StudentResponse): void {
    this.showActionMenu = null;
    this.templateRouter.navigate('enroll-student', {
      student: student,
      fields: [
        { name: 'firstName', label: 'First Name', type: 'text', required: true, section: 'personal' },
        { name: 'middleName', label: 'Middle Name', type: 'text', required: false, section: 'personal' },
        { name: 'lastName', label: 'Last Name', type: 'text', required: true, section: 'personal' },
        { name: 'dateOfBirth', label: 'Date of Birth', type: 'date', required: true, section: 'personal' },
        { name: 'gender', label: 'Gender', type: 'select', required: true, options: ['MALE', 'FEMALE', 'OTHER'], section: 'personal' },
        { name: 'bloodGroup', label: 'Blood Group', type: 'select', required: true, options: ['A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE'], section: 'personal' },
        { name: 'status', label: 'Status', type: 'select', required: true, options: ['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED', 'SUSPENDED', 'DROPPED_OUT'], section: 'personal' },
        { name: 'email', label: 'Email', type: 'email', required: false, section: 'contact' },
        { name: 'phoneNumber', label: 'Phone Number', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'contact' },
        { name: 'address', label: 'Address', type: 'text', required: true, section: 'address' },
        { name: 'city', label: 'City', type: 'text', required: false, section: 'address' },
        { name: 'state', label: 'State', type: 'text', required: false, section: 'address' },
        { name: 'pincode', label: 'Pincode', type: 'text', required: false, section: 'address' },
        { name: 'fatherName', label: 'Father\'s Name', type: 'text', required: true, section: 'parent' },
        { name: 'motherName', label: 'Mother\'s Name', type: 'text', required: false, section: 'parent' },
        { name: 'fatherPhone', label: 'Father\'s Phone', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'parent' }
      ]
    });
  }

  deleteStudent(student: StudentResponse): void {
    this.showActionMenu = null;
    if (confirm(`Are you sure you want to delete ${student.firstName} ${student.lastName}?`)) {
      this.studentService.delete(student.id).subscribe({
        next: () => {
          this.toastService.showSuccess('Student deleted successfully!');
          this.loadStudents();
        },
        error: (error) => {
          this.toastService.showError(error.message || 'Failed to delete student. Please try again.');
        }
      });
    }
  }

  onSearch(): void {
    this.applyFilters();
  }

  onStatusFilterChange(status: string): void {
    this.statusFilter = status;
    this.applyFilters();
  }

  onDepartmentFilterChange(department: string): void {
    this.departmentFilter = department;
    this.applyFilters();
  }

  addStudent(): void {
    // Open enroll student modal
    this.templateRouter.navigate('enroll-student', {
      fields: [
        // Personal Information Section
        { name: 'firstName', label: 'First Name', type: 'text', required: true, section: 'personal' },
        { name: 'middleName', label: 'Middle Name', type: 'text', required: false, section: 'personal' },
        { name: 'lastName', label: 'Last Name', type: 'text', required: true, section: 'personal' },
        { name: 'dateOfBirth', label: 'Date of Birth', type: 'date', required: true, section: 'personal' },
        { name: 'gender', label: 'Gender', type: 'select', required: true, options: ['MALE', 'FEMALE', 'OTHER'], section: 'personal' },
        { name: 'bloodGroup', label: 'Blood Group', type: 'select', required: true, options: ['A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE'], section: 'personal' },
        { name: 'status', label: 'Status', type: 'select', required: true, options: ['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED', 'SUSPENDED', 'DROPPED_OUT'], section: 'personal' },
        // Contact Information Section
        { name: 'email', label: 'Email', type: 'email', required: false, section: 'contact' },
        { name: 'phoneNumber', label: 'Phone Number', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'contact' },
        // Address Section
        { name: 'address', label: 'Address', type: 'text', required: true, section: 'address' },
        { name: 'city', label: 'City', type: 'text', required: false, section: 'address' },
        { name: 'state', label: 'State', type: 'text', required: false, section: 'address' },
        { name: 'pincode', label: 'Pincode', type: 'text', required: false, section: 'address' },
        // Parent/Guardian Information Section
        { name: 'fatherName', label: 'Father\'s Name', type: 'text', required: true, section: 'parent' },
        { name: 'motherName', label: 'Mother\'s Name', type: 'text', required: false, section: 'parent' },
        { name: 'fatherPhone', label: 'Father\'s Phone', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'parent' },
        // Academic Information Section
        { name: 'classInfo', label: 'Class', type: 'select', required: false, options: ['1st Year', '2nd Year', '3rd Year', '4th Year'], section: 'academic' },
        { name: 'department', label: 'Department', type: 'select', required: false, options: ['CSE', 'ME', 'EE', 'ECE', 'CE'], section: 'academic' }
      ]
    });
  }
}
