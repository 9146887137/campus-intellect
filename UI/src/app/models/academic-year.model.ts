export interface AcademicYear {
  id?: number;
  uniqueId?: string;
  institutionId?: number;
  yearLabel: string;
  startDate: Date | string;
  endDate: Date | string;
  isActive: boolean;
  isCurrent: boolean;
  description?: string;
  minPassingCgpa: number;
  minAttendancePercentage: number;
  promotionCompleted?: boolean;
  promotionDate?: Date | string;
  totalStudents?: number;
  promotedStudents?: number;
  detainedStudents?: number;
  graduatedStudents?: number;
}

export interface AcademicYearRequest {
  yearLabel: string;
  startDate: string;
  endDate: string;
  isActive: boolean;
  isCurrent: boolean;
  description?: string;
  minPassingCgpa: number;
  minAttendancePercentage: number;
}
