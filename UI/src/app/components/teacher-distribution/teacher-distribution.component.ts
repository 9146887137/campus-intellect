import { Component, OnInit, Input, OnChanges, SimpleChanges } from '@angular/core';
import { DashboardService, TeacherDistribution } from '../../services/dashboard.service';
import { DashboardFilters } from '../../models/institute.model';

@Component({
  selector: 'app-teacher-distribution',
  templateUrl: './teacher-distribution.component.html',
  styleUrls: ['./teacher-distribution.component.scss']
})
export class TeacherDistributionComponent implements OnInit, OnChanges {
  @Input() filters?: DashboardFilters;
  
  distributions: TeacherDistribution[] = [];
  loading: boolean = true;
  totalTeachers: number = 0;

  // Chart data
  chartData: { label: string; value: number; percentage: number; color: string }[] = [];

  constructor(private dashboardService: DashboardService) {}

  ngOnInit(): void {
    this.loadDistribution();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['filters'] && !changes['filters'].firstChange) {
      this.loadDistribution();
    }
  }

  loadDistribution(): void {
    this.loading = true;
    this.dashboardService.getTeacherDistributionByDepartment().subscribe({
      next: (data: TeacherDistribution[]) => {
        this.distributions = data;
        this.calculateChartData();
        this.loading = false;
      },
      error: (error: any) => {
        console.error('Error loading teacher distribution:', error);
        this.loading = false;
      }
    });
  }

  calculateChartData(): void {
    this.totalTeachers = this.distributions.reduce((sum, dist) => sum + dist.teacherCount, 0);
    
    this.chartData = this.distributions.map((dist) => {
      return {
        label: dist.departmentName,
        value: dist.teacherCount,
        percentage: dist.percentage,
        color: dist.color
      };
    });

    // Sort by value descending
    this.chartData.sort((a, b) => b.value - a.value);
  }

  getBarWidth(percentage: number): string {
    return `${percentage}%`;
  }
}

