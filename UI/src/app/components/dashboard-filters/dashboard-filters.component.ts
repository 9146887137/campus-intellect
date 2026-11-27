import { Component, OnInit, Output, EventEmitter, Input } from '@angular/core';
import { DashboardService } from '../../services/dashboard.service';
import { DashboardFilters, ClassFilter } from '../../models/institute.model';

@Component({
  selector: 'app-dashboard-filters',
  templateUrl: './dashboard-filters.component.html',
  styleUrls: ['./dashboard-filters.component.scss']
})
export class DashboardFiltersComponent implements OnInit {
  @Input() filters: DashboardFilters = {};
  @Output() filtersChange = new EventEmitter<DashboardFilters>();

  availableYears: number[] = [];
  availableClasses: ClassFilter[] = [];
  selectedYear?: number;
  selectedClass?: string;

  constructor(private dashboardService: DashboardService) {}

  ngOnInit(): void {
    this.loadFilterOptions();
    this.selectedYear = this.filters.selectedYear;
    this.selectedClass = this.filters.selectedClass;
  }

  loadFilterOptions(): void {
    this.dashboardService.getAvailableYears().subscribe({
      next: (years: number[]) => {
        this.availableYears = years;
      }
    });

    this.dashboardService.getClasses().subscribe({
      next: (classes: ClassFilter[]) => {
        this.availableClasses = classes;
      }
    });
  }

  onYearChange(year: number | undefined): void {
    this.selectedYear = year;
    this.applyFilters();
  }

  onClassChange(className: string | undefined): void {
    this.selectedClass = className;
    this.applyFilters();
  }

  clearFilters(): void {
    this.selectedYear = undefined;
    this.selectedClass = undefined;
    this.applyFilters();
  }

  private applyFilters(): void {
    const newFilters: DashboardFilters = {
      selectedYear: this.selectedYear,
      selectedClass: this.selectedClass
    };
    this.filtersChange.emit(newFilters);
  }

  getClassDisplayName(classItem: ClassFilter): string {
    return `${classItem.className} ${classItem.section}${classItem.departmentName ? ' - ' + classItem.departmentName : ''}`;
  }
}

