import { PromotionStatus } from './student-academic.model';

export interface PromotionRequest {
  academicYearId: number;
  nextAcademicYearId: number;
  autoPromote: boolean;
  includeDetained?: boolean;
  studentIds?: number[];
  dryRun: boolean;
}

export interface PromotionResult {
  academicYearId: number;
  academicYearLabel: string;
  nextAcademicYearId: number;
  nextAcademicYearLabel: string;
  totalStudents: number;
  promotedCount: number;
  detainedCount: number;
  graduatedCount: number;
  failedCount?: number;
  promotionDetails: PromotionDetail[];
  isDryRun: boolean;
}

export interface PromotionDetail {
  studentId: number;
  studentName: string;
  studentCode: string;
  currentYear: number;
  nextYear?: number;
  cgpa: number;
  attendancePercentage: number;
  promotionStatus: PromotionStatus;
  promotionRemarks: string;
  isEligible: boolean;
  isPromoted: boolean;
  isGraduated: boolean;
  isDetained: boolean;
  backlogCount: number;
}
