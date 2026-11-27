export enum AcademicStatus {
  ENROLLED = 'ENROLLED',
  PROMOTED = 'PROMOTED',
  FAILED = 'FAILED',
  COMPLETED = 'COMPLETED',
  DROPPED = 'DROPPED',
  TRANSFERRED = 'TRANSFERRED'
}

export enum PromotionStatus {
  PENDING = 'PENDING',
  PROMOTED = 'PROMOTED',
  HOLD = 'HOLD',
  REPEAT = 'REPEAT',
  NOT_APPLICABLE = 'NOT_APPLICABLE'
}

export enum Semester {
  SEMESTER_1 = 'SEMESTER_1',
  SEMESTER_2 = 'SEMESTER_2'
}

export interface StudentAcademic {
  id?: number;
  studentId: number;
  studentName?: string;
  studentCode?: string;
  departmentId: number;
  departmentName?: string;
  academicYearId: number;
  academicYearLabel?: string;
  yearOfStudy: number;
  currentSemester: Semester;
  status: AcademicStatus;
  promotionStatus: PromotionStatus;
  cgpa: number;
  sgpaSem1?: number;
  sgpaSem2?: number;
  attendancePercentage: number;
  totalCredits?: number;
  earnedCredits?: number;
  totalAbsences?: number;
  disciplinaryActions?: number;
  backlogCount?: number;
  isPromoted?: boolean;
  isDetained?: boolean;
  isGraduated?: boolean;
  promotionEligible?: boolean;
  promotionRemarks?: string;
  remarks?: string;
  previousAcademicId?: number;
  nextAcademicId?: number;
}

export interface StudentAcademicRequest {
  studentId: number;
  departmentId: number;
  academicYearId: number;
  yearOfStudy: number;
  currentSemester: Semester;
  status: AcademicStatus;
  promotionStatus?: PromotionStatus;
  cgpa?: number;
  sgpaSem1?: number;
  sgpaSem2?: number;
  attendancePercentage?: number;
  totalCredits?: number;
  earnedCredits?: number;
  backlogCount?: number;
  remarks?: string;
}
