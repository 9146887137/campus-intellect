export interface Institute {
  id: number;
  uniqueId: string;
  name: string;
  institutionCode: string;
  type: 'SCHOOL' | 'COLLEGE' | 'UNIVERSITY';
  address: string;
  city: string;
  state: string;
  country: string;
  pincode: string;
  email: string;
  phoneNumber: string;
  website?: string;
  principalName: string;
  principalEmail: string;
  principalPhone: string;
  status: string;
  description?: string;
  logoPath?: string;
}

export interface InstituteStats {
  totalTeachers: number;
  totalStudents: number;
  totalDepartments: number;
  totalClasses: number;
  activeStudents: number;
  activeTeachers: number;
  averagePerformance: number;
  passPercentage: number;
}

export interface Topper {
  id: number;
  studentId: string;
  name: string;
  academicYear: number;
  percentage: number;
  totalMarks: number;
  obtainedMarks: number;
  class: string;
  rank: number;
  department?: string;
}

export interface DepartmentPerformance {
  departmentCode: string;
  departmentName: string;
  performancePercentage: number;
  topperCount: number;
  averagePercentage: number;
}

export interface PerformanceMetric {
  year: number;
  passPercentage: number;
  averagePercentage: number;
  totalStudents: number;
  totalPassed: number;
  totalFailed: number;
}

export interface Department {
  id: number;
  uniqueId: string;
  name: string;
  departmentCode: string;
  description?: string;
  studentCount: number;
  teacherCount: number;
}

export interface ClassFilter {
  id: number;
  uniqueId: string;
  className: string;
  section: string;
  academicYear: number;
  departmentName?: string;
  studentCount: number;
}

export interface DashboardFilters {
  selectedYear?: number;
  selectedClass?: string;
  selectedDepartment?: string;
}

export interface DashboardData {
  institute: Institute;
  stats: InstituteStats;
  toppers: Topper[];
  performanceMetrics: PerformanceMetric[];
  departments: Department[];
  classes: ClassFilter[];
}

