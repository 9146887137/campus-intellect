import { Component, OnInit, OnDestroy, Input, Output, EventEmitter } from '@angular/core';

export interface SubjectPerformance {
  name: string;
  marks: number;
  totalMarks: number;
  percentage: number;
}

@Component({
  selector: 'app-student-profile',
  templateUrl: './student-profile.component.html',
  styleUrls: ['./student-profile.component.scss']
})
export class StudentProfileComponent implements OnInit, OnDestroy {
  @Input() student: any;
  @Output() closeModal = new EventEmitter<void>();

  studentData: any = {};
  subjects: SubjectPerformance[] = [];
  attendance: number = 96;

  constructor() {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    
    // Initialize student data
    this.studentData = {
      name: this.student?.name || 'Diya Patel',
      rank: this.student?.rank || 2,
      academicYear: this.student?.academicYear || 2024,
      class: this.student?.class || 'Class 12-B',
      rollNumber: 'B-045',
      email: 'diya.patel@smartcampus.edu',
      phone: '+91 98765 43211',
      address: 'Bandra East, Mumbai, Maharashtra',
      overallScore: this.student?.percentage || 97.8,
      totalMarks: this.student?.obtainedMarks || 489.0,
      maxMarks: this.student?.totalMarks || 500
    };

    // Initialize subject performance data
    this.subjects = [
      { name: 'Mathematics', marks: 98, totalMarks: 100, percentage: 98 },
      { name: 'Chemistry', marks: 99, totalMarks: 100, percentage: 99 },
      { name: 'Computer Science', marks: 95, totalMarks: 100, percentage: 95 },
      { name: 'Physics', marks: 97, totalMarks: 100, percentage: 97 },
      { name: 'English', marks: 96, totalMarks: 100, percentage: 96 }
    ];
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  getMedalGradient(): string {
    const rank = this.studentData.rank;
    if (rank === 1) return 'linear-gradient(135deg, #fbbf24 0%, #f59e0b 100%)'; // Gold
    if (rank === 2) return 'linear-gradient(135deg, #9ca3af 0%, #6b7280 100%)'; // Grey
    if (rank === 3) return 'linear-gradient(135deg, #f97316 0%, #ea580c 100%)'; // Orange
    if (rank === 4) return '#9564eb'; // Light purple
    if (rank === 5) return 'linear-gradient(135deg, #3b82f6 0%, #2563eb 100%)'; // Blue
    return 'linear-gradient(135deg, #10b981 0%, #059669 100%)'; // Green
  }

  getSubjectBadgeColor(percentage: number): string {
    if (percentage >= 90) return '#d1fae5'; // Light green for excellent
    if (percentage >= 75) return '#fef3c7'; // Light yellow for good
    if (percentage >= 60) return '#fed7aa'; // Light orange for average
    return '#fee2e2'; // Light red for below average
  }

  getSubjectBadgeTextColor(percentage: number): string {
    if (percentage >= 90) return '#10b981'; // Green
    if (percentage >= 75) return '#f59e0b'; // Yellow/Orange
    if (percentage >= 60) return '#f97316'; // Orange
    return '#ef4444'; // Red
  }

  getSubjectCardBackground(percentage: number): string {
    if (percentage >= 90) return '#f0fdf4'; // Very light green
    if (percentage >= 75) return '#fffbeb'; // Very light yellow
    if (percentage >= 60) return '#fff7ed'; // Very light orange
    return '#fef2f2'; // Very light red
  }

  close(): void {
    this.closeModal.emit();
  }
}
