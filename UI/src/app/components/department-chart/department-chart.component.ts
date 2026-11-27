import { Component, OnInit, Input, OnChanges, SimpleChanges } from '@angular/core';
import { DashboardService, StudentDistribution } from '../../services/dashboard.service';
import { DashboardFilters } from '../../models/institute.model';

@Component({
  selector: 'app-department-chart',
  templateUrl: './department-chart.component.html',
  styleUrls: ['./department-chart.component.scss']
})
export class DepartmentChartComponent implements OnInit, OnChanges {
  @Input() filters?: DashboardFilters;
  
  distributions: StudentDistribution[] = [];
  loading: boolean = true;
  totalStudents: number = 0;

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
    this.dashboardService.getStudentDistributionByDepartment().subscribe({
      next: (data: StudentDistribution[]) => {
        this.distributions = data;
        this.calculateChartData();
        this.loading = false;
      },
      error: (error: any) => {
        console.error('Error loading student distribution:', error);
        this.loading = false;
      }
    });
  }

  calculateChartData(): void {
    this.totalStudents = this.distributions.reduce((sum, dist) => sum + dist.studentCount, 0);
    
    this.chartData = this.distributions.map((dist) => {
      return {
        label: dist.departmentName,
        value: dist.studentCount,
        percentage: dist.percentage,
        color: dist.color
      };
    });

    // Sort by value descending
    this.chartData.sort((a, b) => b.value - a.value);
  }

  getCircleDashArray(percentage: number): string {
    const circumference = 2 * Math.PI * 45; // radius = 45
    const dashLength = (percentage / 100) * circumference;
    return `${dashLength} ${circumference}`;
  }

  getCircleDashOffset(percentage: number, index: number): number {
    let previousPercentage = 0;
    for (let i = 0; i < index; i++) {
      previousPercentage += this.chartData[i].percentage;
    }
    const circumference = 2 * Math.PI * 45;
    return -(previousPercentage / 100) * circumference;
  }
}

