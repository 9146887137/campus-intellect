import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { WorkGroupService, WorkGroup } from '../../../services/work-group.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';
import { StudentService } from '../../../services/student.service';

@Component({
  selector: 'app-groups-list',
  templateUrl: './groups-list.component.html',
  styleUrls: ['./groups-list.component.scss']
})
export class GroupsListComponent implements OnInit, OnChanges {
  @Input() bindingData: any;

  groups: WorkGroup[] = [];
  filteredGroups: WorkGroup[] = [];
  loading: boolean = true;
  searchTerm: string = '';
  
  groupType: 'TEACHER' | 'STUDENT' = 'TEACHER';
  institutionId: number | null = null;
  currentUserId: number | null = null;
  currentStudentId: number | null = null;
  isStudent: boolean = false;
  
  // Action menu
  showActionMenu: number | null = null;
  menuPosition: { top: number; left: number } | null = null;

  constructor(
    private templateRouter: TemplateRouterService,
    private workGroupService: WorkGroupService,
    private toastService: ToastService,
    private authService: AuthService,
    private studentService: StudentService
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.currentUserId = this.authService.getCurrentUserId();
    
    if (this.bindingData) {
      this.groupType = this.bindingData.type || 'TEACHER';
      this.institutionId = this.bindingData.institutionId || this.institutionId;
      this.currentUserId = this.bindingData.currentUserId || this.currentUserId;
      this.currentStudentId = this.bindingData.currentStudentId;
      this.isStudent = this.bindingData.isStudent || (this.groupType === 'STUDENT' && this.authService.isStudent());
    }
    if (this.groupType === 'STUDENT' && this.authService.isStudent()) {
      this.isStudent = true;
      if (!this.currentStudentId) {
        this.studentService.getCurrentProfile().subscribe({
          next: (profile: { id: number; institutionId?: number }) => {
            this.currentStudentId = profile.id;
            this.institutionId = this.institutionId ?? profile.institutionId ?? null;
            this.loadGroups();
          },
          error: () => this.loadGroups()
        });
        return;
      }
    }

    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }
    this.loadGroups();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      const q = firstAiScalar(this.bindingData, 'searchTerm', 'query', 'name');
      if (q !== null) this.searchTerm = String(q);
      const ty = firstAiScalar(this.bindingData, 'type');
      if (ty === 'TEACHER' || ty === 'STUDENT') {
        if (this.groupType !== ty) {
          this.groupType = ty;
          this.loadGroups();
        } else {
          this.applyFilters();
        }
      } else {
        this.applyFilters();
      }
    }
  }
  
  toggleActionMenu(groupId: number, event?: Event): void {
    if (event) {
      event.stopPropagation();
      event.preventDefault();
    }
    if (this.showActionMenu === groupId) {
      this.showActionMenu = null;
      this.menuPosition = null;
      return;
    }
    if (event?.target) {
      const rect = (event.target as HTMLElement).getBoundingClientRect();
      const menuWidth = 150;
      let left = rect.right - menuWidth;
      if (left < 8) left = 8;
      this.menuPosition = {
        top: rect.bottom + 6,
        left
      };
    } else {
      this.menuPosition = { top: 0, left: 0 };
    }
    this.showActionMenu = groupId;
  }

  closeActionMenu(): void {
    this.showActionMenu = null;
    this.menuPosition = null;
  }

  getSelectedGroup(): WorkGroup | undefined {
    if (this.showActionMenu == null) return undefined;
    return this.filteredGroups.find(g => g.id === this.showActionMenu);
  }

  onContainerClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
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
    this.templateRouter.closeAndReturnToChat('groups-list');
  }

  switchGroupType(type: 'TEACHER' | 'STUDENT'): void {
    if (this.groupType === type) return;
    this.groupType = type;
    this.searchTerm = '';
    this.loadGroups();
  }

  loadGroups(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      this.loading = false;
      return;
    }

    this.loading = true;
    
    if (this.groupType === 'TEACHER') {
      this.workGroupService.getAllTeacherGroups(this.institutionId).subscribe({
        next: (groups) => {
          this.groups = groups;
          this.applyFilters();
          this.loading = false;
        },
        error: (error) => {
          console.error('Error loading teacher groups:', error);
          this.toastService.showError('Failed to load teacher groups.');
          this.groups = [];
          this.applyFilters();
          this.loading = false;
        }
      });
    } else {
      if (this.isStudent && this.currentStudentId) {
        this.workGroupService.getStudentGroupsByStudentId(this.currentStudentId).subscribe({
          next: (groups) => {
            this.groups = groups;
            this.applyFilters();
            this.loading = false;
          },
          error: (error) => {
            console.error('Error loading student groups:', error);
            this.toastService.showError('Failed to load your groups.');
            this.groups = [];
            this.applyFilters();
            this.loading = false;
          }
        });
      } else {
        if (!this.institutionId) {
          this.toastService.showError('No institution ID available. Please login again.');
          this.loading = false;
          return;
        }
        this.workGroupService.getAllStudentGroups(this.institutionId).subscribe({
          next: (groups) => {
            this.groups = groups;
            this.applyFilters();
            this.loading = false;
          },
          error: (error) => {
            console.error('Error loading student groups:', error);
            this.toastService.showError('Failed to load student groups.');
            this.groups = [];
            this.applyFilters();
            this.loading = false;
          }
        });
      }
    }
  }

  applyFilters(): void {
    if (!this.searchTerm || this.searchTerm.trim() === '') {
      this.filteredGroups = this.groups;
      return;
    }

    const term = this.searchTerm.toLowerCase().trim();
    this.filteredGroups = this.groups.filter(group => {
      const groupNameMatch = group.groupName?.toLowerCase().includes(term);
      const descriptionMatch = group.description?.toLowerCase().includes(term);
      const typeMatch = group.type?.toLowerCase().includes(term);
      const creatorMatch = this.getCreatorName(group).toLowerCase().includes(term);
      
      // Search in member names
      const memberMatch = group.members?.some(member => {
        const memberName = (member.teacherName || member.studentName || '').toLowerCase();
        return memberName.includes(term);
      });

      return groupNameMatch || descriptionMatch || typeMatch || creatorMatch || memberMatch;
    });
  }

  onSearch(): void {
    this.applyFilters();
  }

  createGroup(): void {
    this.templateRouter.navigate('work-group-modal', {
      type: this.groupType,
      institutionId: this.institutionId,
      creatorId: this.currentUserId,
      isStudent: this.isStudent
    });
  }

  editGroup(group: WorkGroup): void {
    this.closeActionMenu();
    this.templateRouter.navigate('work-group-modal', {
      group: group,
      type: group.type,
      institutionId: this.institutionId,
      creatorId: this.currentUserId,
      isStudent: this.isStudent
    });
  }

  deleteGroup(group: WorkGroup): void {
    this.closeActionMenu();
    if (confirm(`Are you sure you want to delete "${group.groupName}"?`)) {
      if (group.type === 'TEACHER') {
        this.workGroupService.deleteTeacherGroup(group.id).subscribe({
          next: () => {
            this.toastService.showSuccess('Teacher group deleted successfully!');
            this.loadGroups();
          },
          error: (error) => {
            this.toastService.showError(error.error?.msg || 'Failed to delete teacher group.');
          }
        });
      } else {
        this.workGroupService.deleteStudentGroup(group.id).subscribe({
          next: () => {
            this.toastService.showSuccess('Student group deleted successfully!');
            this.loadGroups();
          },
          error: (error) => {
            this.toastService.showError(error.error?.msg || 'Failed to delete student group.');
          }
        });
      }
    }
  }

  leaveGroup(group: WorkGroup): void {
    this.closeActionMenu();
    if (!this.currentStudentId) {
      this.toastService.showError('Student ID not found.');
      return;
    }

    if (confirm(`Are you sure you want to leave "${group.groupName}"?`)) {
      this.workGroupService.leaveStudentGroup(group.id, this.currentStudentId).subscribe({
        next: () => {
          this.toastService.showSuccess('Left group successfully!');
          this.loadGroups();
        },
        error: (error) => {
          this.toastService.showError(error.error?.msg || 'Failed to leave group.');
        }
      });
    }
  }

  canEditOrDelete(group: WorkGroup): boolean {
    if (this.isStudent) {
      return false;
    }
    // Creator can always edit/delete
    if (group.creatorId === this.currentUserId) {
      return true;
    }
    // Check if current user is owner in the group
    const currentUserMember = group.members?.find(m => 
      (m.teacherId && m.teacherId === this.currentUserId) || 
      (m.studentId && m.studentId === this.currentStudentId)
    );
    return currentUserMember?.isOwner === true;
  }

  getInitials(name: string): string {
    const parts = name.split(' ');
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return name.substring(0, 2).toUpperCase();
  }

  formatDate(dateString?: string): string {
    if (!dateString) return '';
    const date = new Date(dateString);
    return date.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
  }

  getCreatorName(group: WorkGroup): string {
    const owner = group.members?.find(m => m.isOwner);
    if (owner) {
      return owner.teacherName || owner.studentName || 'Unknown';
    }
    return 'Admin User';
  }
}
