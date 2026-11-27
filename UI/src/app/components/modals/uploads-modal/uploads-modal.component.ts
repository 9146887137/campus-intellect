import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';

@Component({
  selector: 'app-uploads-modal',
  templateUrl: './uploads-modal.component.html',
  styleUrls: ['./uploads-modal.component.scss']
})
export class UploadsModalComponent implements OnInit, OnDestroy, OnChanges {
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;
  /** Optional context from AI (category, title, description) */
  @Input() bindingData: any;
  aiUploadTitle = '';
  aiUploadDescription = '';
  selectedFiles: File[] = [];
  uploadHistory: any[] = [];

  constructor(private templateRouter: TemplateRouterService) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden'; // Prevent body scroll
    this.applyAiBindingPrefill();
    this.loadUploadHistory();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') {
      this.aiUploadTitle = '';
      this.aiUploadDescription = '';
      return;
    }
    const t = firstAiScalar(b, 'title', 'category');
    this.aiUploadTitle = t !== null ? String(t) : '';
    const d = firstAiScalar(b, 'description', 'remarks');
    this.aiUploadDescription = d !== null ? String(d) : '';
  }

  ngOnDestroy(): void {
    document.body.style.overflow = ''; // Restore body scroll
  }

  loadUploadHistory(): void {
    // Hardcoded upload history
    this.uploadHistory = [
      { id: 1, fileName: 'Student_List_2024.xlsx', uploadedAt: '2024-01-15 10:30 AM', status: 'Completed', size: '2.5 MB' },
      { id: 2, fileName: 'Teacher_Records.csv', uploadedAt: '2024-01-14 03:45 PM', status: 'Completed', size: '1.2 MB' },
      { id: 3, fileName: 'Marks_Sheet_Sem1.pdf', uploadedAt: '2024-01-13 11:20 AM', status: 'Completed', size: '5.8 MB' },
      { id: 4, fileName: 'Department_Structure.xlsx', uploadedAt: '2024-01-12 09:15 AM', status: 'Completed', size: '890 KB' }
    ];
  }

  close(): void {
    this.templateRouter.close('uploads');
  }

  onFileSelected(event: any): void {
    const files = Array.from(event.target.files) as File[];
    this.selectedFiles = [...this.selectedFiles, ...files];
  }

  removeFile(index: number): void {
    this.selectedFiles.splice(index, 1);
  }

  uploadFiles(): void {
    if (this.selectedFiles.length === 0) {
      alert('Please select files to upload');
      return;
    }
    console.log('Uploading files:', this.selectedFiles);
    alert('Files uploaded successfully!');
    this.selectedFiles = [];
    this.close();
  }

  formatFileSize(bytes: number): string {
    if (bytes === 0) return '0 Bytes';
    const k = 1024;
    const sizes = ['Bytes', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i];
  }

  refresh(): void {
    this.loadUploadHistory();
  }
}

