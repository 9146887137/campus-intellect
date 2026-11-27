import { Component, OnInit, Input } from '@angular/core';
import { DocumentService, DocumentResponse } from '../../../services/document.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';

@Component({
  selector: 'app-document-request-list',
  templateUrl: './document-request-list.component.html',
  styleUrls: ['./document-request-list.component.scss']
})
export class DocumentRequestListComponent implements OnInit {
  @Input() hideCloseButton = false;
  items: DocumentResponse[] = [];
  loading = false;
  studentId: number | null = null;

  constructor(
    private documentService: DocumentService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService
  ) {}

  ngOnInit(): void {
    this.studentId = this.authService.getCurrentStudentId();
    if (this.studentId) {
      this.loadItems();
    }
  }

  loadItems(): void {
    if (!this.studentId) return;
    this.loading = true;
    this.documentService.getByStudentId(this.studentId).subscribe({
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

  openRequestModal(): void {
    this.templateRouter.navigate('request-document', { onSuccess: () => this.loadItems() });
  }

  getStatusClass(status: string): string {
    const s = (status || '').toUpperCase();
    if (s === 'PENDING') return 'status-pending';
    if (s === 'HOD_APPROVED') return 'status-approved';
    if (s === 'HOD_REJECTED') return 'status-rejected';
    if (s === 'GENERATED') return 'status-generated';
    if (s === 'ISSUED') return 'status-issued';
    return '';
  }

  getDocumentTypeLabel(type: string): string {
    const labels: Record<string, string> = {
      LC: 'Leaving Certificate',
      BONAFIDE: 'Bonafide Certificate',
      TC: 'Transfer Certificate',
      MARKSHEET: 'Marksheet',
      CERTIFICATE: 'Other Certificate'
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

  canDownload(item: DocumentResponse): boolean {
    const s = (item.status || '').toUpperCase();
    return s === 'GENERATED' || s === 'ISSUED';
  }

  downloadDocument(item: DocumentResponse): void {
    if (!item.filePath) {
      this.toastService.showError('Document file not available yet.');
      return;
    }
    window.open(item.filePath, '_blank');
  }

  close(): void {
    this.templateRouter.close('document-request-list');
  }
}
