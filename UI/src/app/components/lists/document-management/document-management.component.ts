import { Component, OnInit, Input } from '@angular/core';
import { DocumentService, DocumentResponse, DocumentApprovalRequest } from '../../../services/document.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';

type TabType = 'pending' | 'to-publish' | 'all';

@Component({
  selector: 'app-document-management',
  templateUrl: './document-management.component.html',
  styleUrls: ['./document-management.component.scss']
})
export class DocumentManagementComponent implements OnInit {
  @Input() hideCloseButton = false;
  activeTab: TabType = 'pending';
  pendingItems: DocumentResponse[] = [];
  toPublishItems: DocumentResponse[] = [];
  allItems: DocumentResponse[] = [];
  loading = false;
  institutionId: number | null = null;
  departmentId: number | null = null;
  isHod = false;
  rejectReason = '';
  rejectingId: number | null = null;

  constructor(
    private documentService: DocumentService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.departmentId = this.authService.getCurrentDepartmentId();
    // Assume HOD if they have department - we could refine with role check
    this.isHod = !!this.departmentId;
    if (this.institutionId || this.departmentId) {
      this.loadItems();
    }
  }

  loadItems(): void {
    this.loading = true;
    const done = () => { this.loading = false; };

    if (this.departmentId) {
      this.documentService.getByDepartmentIdAndStatus(this.departmentId, 'PENDING').subscribe({
        next: (data) => { this.pendingItems = data || []; done(); },
        error: () => { this.pendingItems = []; done(); }
      });
    } else {
      this.pendingItems = [];
      done();
    }

    if (this.institutionId) {
      this.documentService.getByStatusAndInstitution('HOD_APPROVED', this.institutionId).subscribe({
        next: (data) => this.toPublishItems = data || []
      });
      this.documentService.getByInstitutionId(this.institutionId).subscribe({
        next: (data) => this.allItems = data || []
      });
    } else {
      this.toPublishItems = [];
      this.allItems = [];
    }
  }

  setTab(tab: TabType): void {
    this.activeTab = tab;
  }

  approve(item: DocumentResponse): void {
    this.documentService.approve({ documentId: item.id, reason: 'Approved' }).subscribe({
      next: () => {
        this.toastService.showSuccess('Document approved. Institution has been notified.');
        this.loadItems();
      },
      error: (err) => this.toastService.showError(err?.message || 'Failed to approve')
    });
  }

  setRejecting(id: number | null): void {
    this.rejectingId = id;
    this.rejectReason = id ? this.rejectReason : '';
  }

  reject(item: DocumentResponse): void {
    if (!this.rejectReason.trim()) {
      this.toastService.showError('Please enter a reason for rejection.');
      return;
    }
    this.documentService.reject({ documentId: item.id, reason: this.rejectReason }).subscribe({
      next: () => {
        this.toastService.showSuccess('Document rejected. Student has been notified.');
        this.setRejecting(null);
        this.loadItems();
      },
      error: (err) => this.toastService.showError(err?.message || 'Failed to reject')
    });
  }

  publish(item: DocumentResponse): void {
    this.documentService.markAsGenerated(item.id).subscribe({
      next: () => {
        this.toastService.showSuccess('Document published. Student and HOD have been notified.');
        this.loadItems();
      },
      error: (err) => this.toastService.showError(err?.message || 'Failed to publish')
    });
  }

  getDisplayItems(): DocumentResponse[] {
    if (this.activeTab === 'pending') return this.pendingItems;
    if (this.activeTab === 'to-publish') return this.toPublishItems;
    return this.allItems;
  }

  getStatusClass(status: string): string {
    const s = (status || '').toUpperCase();
    if (s === 'PENDING') return 'status-pending';
    if (s === 'HOD_APPROVED') return 'status-approved';
    if (s === 'HOD_REJECTED') return 'status-rejected';
    if (s === 'GENERATED' || s === 'ISSUED') return 'status-done';
    return '';
  }

  getDocumentTypeLabel(type: string): string {
    const labels: Record<string, string> = {
      LC: 'Leaving Certificate',
      BONAFIDE: 'Bonafide',
      TC: 'Transfer Certificate',
      MARKSHEET: 'Marksheet',
      CERTIFICATE: 'Certificate'
    };
    return labels[(type || '').toUpperCase()] || type || 'Document';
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

  close(): void {
    this.templateRouter.close('document-management');
  }
}
