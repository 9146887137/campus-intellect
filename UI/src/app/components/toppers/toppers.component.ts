import { Component, OnInit } from '@angular/core';
import { DashboardService } from '../../services/dashboard.service';
import { Topper } from '../../models/institute.model';

@Component({
  selector: 'app-toppers',
  templateUrl: './toppers.component.html',
  styleUrls: ['./toppers.component.scss']
})
export class ToppersComponent implements OnInit {
  toppers: Topper[] = [];
  loading: boolean = true;
  selectedIndex: number | null = null;
  selectedStudent: Topper | null = null;
  showProfileModal: boolean = false;

  constructor(private dashboardService: DashboardService) {}

  ngOnInit(): void {
    this.loadToppers();
  }

  loadToppers(): void {
    this.loading = true;
    // Get toppers from dashboard data
    this.dashboardService.getDashboardData().subscribe({
      next: (dashboardData) => {
        if (dashboardData.toppers && dashboardData.toppers.length > 0) {
          // Get top 6 performers
          this.toppers = dashboardData.toppers.slice(0, 6);
        } else {
          // Use hardcoded data if API returns empty
          this.toppers = this.getDefaultToppers();
        }
        this.loading = false;
      },
      error: (error: any) => {
        console.error('Error loading toppers:', error);
        // Use hardcoded data on error
        this.toppers = this.getDefaultToppers();
        this.loading = false;
      }
    });
  }

  private getDefaultToppers(): Topper[] {
    return [
      {
        id: 1,
        studentId: 'ST001',
        name: 'Aarav Sharma',
        academicYear: 2024,
        percentage: 98.5,
        totalMarks: 500,
        obtainedMarks: 492.5,
        class: 'Class 12-A',
        rank: 1
      },
      {
        id: 2,
        studentId: 'ST002',
        name: 'Diya Patel',
        academicYear: 2024,
        percentage: 97.8,
        totalMarks: 500,
        obtainedMarks: 489.0,
        class: 'Class 12-B',
        rank: 2
      },
      {
        id: 3,
        studentId: 'ST003',
        name: 'Arjun Reddy',
        academicYear: 2023,
        percentage: 97.2,
        totalMarks: 500,
        obtainedMarks: 486.0,
        class: 'Class 12-A',
        rank: 3
      },
      {
        id: 4,
        studentId: 'ST004',
        name: 'Ananya Iyer',
        academicYear: 2023,
        percentage: 96.8,
        totalMarks: 500,
        obtainedMarks: 484.0,
        class: 'Class 12-C',
        rank: 4
      },
      {
        id: 5,
        studentId: 'ST005',
        name: 'Rohan Mehta',
        academicYear: 2022,
        percentage: 96.4,
        totalMarks: 500,
        obtainedMarks: 482.0,
        class: 'Class 12-A',
        rank: 5
      },
      {
        id: 6,
        studentId: 'ST006',
        name: 'Ishita Singh',
        academicYear: 2022,
        percentage: 96.0,
        totalMarks: 500,
        obtainedMarks: 480.0,
        class: 'Class 12-B',
        rank: 6
      }
    ];
  }

  selectTopper(index: number): void {
    this.selectedIndex = this.selectedIndex === index ? null : index;
    this.selectedStudent = this.toppers[index];
    this.showProfileModal = true;
  }

  closeProfileModal(): void {
    this.showProfileModal = false;
    this.selectedStudent = null;
  }

  getMedalGradient(index: number): string {
    if (index === 0) return '#fbbf24'; // Gold
    if (index === 1) return '#9ca3af'; // Grey
    if (index === 2) return '#f97316'; // Orange
    if (index === 3) return '#8b5cf6'; // Purple
    if (index === 4) return '#3b82f6'; // Blue
    return '#10b981'; // Green
  }

  getMedalClass(index: number): string {
    if (index === 0) return 'medal-gold';
    if (index === 1) return 'medal-silver';
    if (index === 2) return 'medal-bronze';
    return '';
  }
}

