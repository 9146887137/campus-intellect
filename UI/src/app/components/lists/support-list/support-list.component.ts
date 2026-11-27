import { Component, OnInit, Input } from '@angular/core';
import { EmergencySupportService, EmergencySupport } from '../../../services/emergency-support.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';

type TabCategory = 'RISK' | 'ISSUE' | 'SUPPORT_NEEDED';

@Component({
  selector: 'app-support-list',
  templateUrl: './support-list.component.html',
  styleUrls: ['./support-list.component.scss']
})
export class SupportListComponent implements OnInit {
  @Input() hideCloseButton = false;

  activeTab: TabCategory = 'SUPPORT_NEEDED';
  items: EmergencySupport[] = [];
  loading = false;
  institutionId: number | null = null;
  studentId: number | null = null;
  isStudent = false;
  searchTerm = '';
  statusFilter = '';
  typeFilter = '';

  constructor(
    private supportService: EmergencySupportService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.studentId = this.authService.getCurrentStudentId();
    this.isStudent = this.authService.isStudent();
    if (this.institutionId || (this.isStudent && this.studentId)) {
      this.loadItems();
    }
  }

  loadItems(): void {
    if (this.isStudent && this.studentId) {
      this.loading = true;
      this.supportService.getAllByStudent(this.studentId).subscribe({
        next: (data) => {
          this.items = data || [];
          this.loading = false;
        },
        error: () => {
          this.loading = false;
          this.items = [];
        }
      });
    } else if (this.institutionId) {
      this.loading = true;
      this.supportService.getAllByInstitution(this.institutionId).subscribe({
        next: (data) => {
          this.items = data || [];
          this.loading = false;
        },
        error: () => {
          this.loading = false;
          this.items = [];
        }
      });
    }
  }

  setTab(tab: TabCategory): void {
    this.activeTab = tab;
    this.loadItems();
  }

  openDetail(item: EmergencySupport): void {
    this.templateRouter.navigate('support-detail-modal', {
      item,
      onSuccess: () => this.loadItems()
    });
  }

  getFilteredItems(): EmergencySupport[] {
    let list = (this.items || []).filter(i => (i.category || 'SUPPORT_NEEDED').toUpperCase() === this.activeTab);
    if (this.searchTerm) {
      const term = this.searchTerm.toLowerCase();
      list = list.filter(
        i =>
          (i.title || '').toLowerCase().includes(term) ||
          (i.studentName || '').toLowerCase().includes(term) ||
          (i.description || '').toLowerCase().includes(term)
      );
    }
    if (this.statusFilter) {
      list = list.filter(i => i.status === this.statusFilter);
    }
    if (this.typeFilter) {
      list = list.filter(i => i.emergencyType === this.typeFilter);
    }
    return list;
  }

  getTabCount(tab: TabCategory): number {
    return (this.items || []).filter(i => (i.category || '').toUpperCase() === tab).length;
  }

  openAddModal(): void {
    this.templateRouter.navigate('add-support', { onSuccess: () => this.loadItems() });
  }

  close(): void {
    this.templateRouter.close('support-list');
  }

  getPriorityClass(priority: string): string {
    const p = (priority || '').toUpperCase();
    if (p === 'CRITICAL') return 'badge-critical';
    if (p === 'HIGH') return 'badge-high';
    if (p === 'MEDIUM') return 'badge-medium';
    return 'badge-low';
  }

  getStatusClass(status: string): string {
    const s = (status || '').toUpperCase();
    if (s === 'OPEN') return 'status-open';
    if (s === 'IN_PROGRESS') return 'status-progress';
    if (s === 'RESOLVED' || s === 'CLOSED') return 'status-resolved';
    if (s === 'WITHDRAWN') return 'status-withdrawn';
    return '';
  }

  getEmergencyTypeLabel(type: string): string {
    const labels: Record<string, string> = {
      MEDICAL: 'Medical',
      SAFETY: 'Safety',
      TRANSPORT: 'Transport',
      OTHER: 'Other'
    };
    return labels[(type || '').toUpperCase()] || type || 'Other';
  }

  formatDate(d: string | undefined): string {
    if (!d) return '—';
    try {
      const date = new Date(d);
      return date.toLocaleDateString('en-IN', { day: '2-digit', month: '2-digit', year: 'numeric' });
    } catch {
      return d;
    }
  }
}
