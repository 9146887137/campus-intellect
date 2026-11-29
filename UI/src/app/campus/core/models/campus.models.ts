/**
 * The shapes the API returns.
 *
 * Nothing in this file holds data. Every type here is the contract a
 * campus-management endpoint fills, and the pages render whatever the endpoint
 * gives them - which is why there is no sample list to fall back on when an
 * endpoint is not ready: the page shows that it has nothing, rather than
 * showing something that was never true.
 *
 * Ids are strings. The database issues numeric ids, but they arrive as JSON
 * numbers large enough to lose precision in JavaScript, and nothing in the UI
 * does arithmetic on one.
 */

/** A role as campus-core issues it. */
export type RoleCode = string;

/** The roles the navigation is built for. */
export type RoleKey =
  | 'PRINCIPAL'
  | 'INSTITUTE_ADMIN'
  | 'HOD'
  | 'TEACHER'
  | 'STUDENT'
  | 'PARENT';

/** The signed-in person, as campus-core reports them. */
export interface SessionUser {
  userId: string;
  name: string;
  email: string | null;
  /** The institute the token resolves to; every request is scoped to it. */
  instituteId: string | null;
  instituteName: string | null;
  roles: RoleCode[];
  /** Which navigation to build. Derived from roles by the session service. */
  primaryRole: RoleKey;
}

/** One entry in the left navigation. */
export interface NavItem {
  /** A label key resolved through campus-core, not the text itself. */
  label: string;
  icon: string;
  route: string;
}

/** A page of rows, as the list endpoints return them. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/**
 * What the API reports when a request fails.
 *
 * One shape for every failure, so a form can show field-level messages without
 * guessing. `fields` is present only on a validation failure.
 */
export interface ApiError {
  status: number;
  errorCode: string;
  message: string;
  timestamp: string;
  fields?: Record<string, string>;
}

export type DepartmentStatus = 'ACTIVE' | 'INACTIVE' | 'MERGED';

/**
 * A department, exactly as /campus/departments returns it.
 *
 * Addressed by publicId; the database id is never sent. rowVersion comes back
 * so an update can be rejected rather than silently overwrite a concurrent
 * edit.
 */
export interface Department {
  publicId: string;
  institutionId: number;
  /** The faculty or school above this one, or null at the top level. */
  parentDepartmentPublicId: string | null;
  /** The parent's name, resolved by the server so a list need not join. */
  parentDepartmentName: string | null;
  code: string;
  name: string;
  description: string | null;
  /**
   * Whether nobody heads the department.
   *
   * The fact rather than the person: who holds the post, and since when,
   * comes from the department's own head endpoint.
   */
  headVacant: boolean;
  email: string | null;
  phone: string | null;
  establishedYear: number | null;
  status: DepartmentStatus;
  rowVersion: number;
  creator: number | null;
  createdTime: string | null;
  lastModifier: number | null;
  modifiedTime: string | null;
  /**
   * The two people above, by name, resolved by the server from campus-core.
   *
   * Null when core could not answer. A screen shows the name when there is
   * one and says nothing when there is not - the id means nothing to a reader.
   */
  creatorName: string | null;
  lastModifierName: string | null;
}

/**
 * What create and update send.
 *
 * Neither the institute nor the institution appears here. The server takes
 * both from the signed-in user, so there is no field through which a screen
 * could file a department somewhere the person does not work.
 */
export interface DepartmentRequest {
  parentDepartmentPublicId?: string | null;
  code: string;
  name: string;
  description?: string | null;
  email?: string | null;
  phone?: string | null;
  establishedYear?: number | null;
  status?: DepartmentStatus;
}

/**
 * Who heads a department, and since when.
 *
 * An appointment rather than a field on the department: somebody is appointed
 * on a date and relieved on another, and a vacant post is an ordinary state
 * the screen says plainly.
 */
export interface DepartmentHead {
  departmentPublicId: string;
  vacant: boolean;
  staffPublicId: string | null;
  employeeCode: string | null;
  fullName: string | null;
  designation: string | null;
  since: string | null;
  /** Who held it before, for the line the screen shows after a change. */
  previousHeadName: string | null;
}

/** Somebody who may be appointed to head a department. */
export interface DepartmentHeadCandidate {
  staffPublicId: string;
  employeeCode: string;
  fullName: string | null;
  designation: string | null;
  highestQualification: string | null;
  specialization: string | null;
  joiningDate: string | null;
  /** True for the person who holds the post now. */
  current: boolean;
}

export type StudentStatus =
  | 'PROVISIONAL' | 'ACTIVE' | 'ON_HOLD' | 'DETAINED' | 'SUSPENDED'
  | 'GRADUATED' | 'TRANSFERRED' | 'DROPPED_OUT' | 'CANCELLED';

/**
 * A student, exactly as /campus/students returns one.
 *
 * No name: campus-core owns people, and the enrolment is all this service
 * holds. A screen that needs the name asks core for it by userId.
 */
export interface Student {
  publicId: string;
  userId: number | null;
  /** This product's own code for them, such as DIT-STU-0007. */
  studentCode: string;
  /** The institution's own registration number, where it brought one. */
  registrationNumber: string | null;
  rollNumber: string | null;
  programPublicId: string | null;
  programName: string | null;
  departmentPublicId: string | null;
  departmentName: string | null;
  batchPublicId: string | null;
  batchName: string | null;
  currentYearOfStudy: number | null;
  admissionDate: string | null;
  status: StudentStatus;
  /** Their name, from campus-core. Null when core could not be asked. */
  fullName: string | null;
  admissionType: string | null;
  /** The last four digits of their Aadhaar. The full number is never returned. */
  aadhaarLastFour: string | null;
  panNumber: string | null;
  personalEmail: string | null;
  personalPhone: string | null;
  hosteller: boolean | null;
  usesTransport: boolean | null;
  /** Filled on a single read, left out of a list. */
  addresses?: PersonAddress[];
  rowVersion: number | null;
}

export type StaffCategory = 'TEACHING' | 'NON_TEACHING' | 'ADMINISTRATIVE' | 'SUPPORT';

export type EmploymentType =
  | 'PERMANENT' | 'CONTRACT' | 'VISITING' | 'GUEST' | 'PROBATION' | 'INTERN';

export type StaffStatus =
  | 'ACTIVE' | 'ON_LEAVE' | 'SUSPENDED' | 'RESIGNED' | 'RETIRED' | 'TERMINATED';

/** A member of staff, exactly as /campus/staff returns one. */
export interface Staff {
  publicId: string;

  /** campus-core user id, or null while no account has been linked. */
  userId: number | null;

  /** Whether the appointment has a campus-core person behind it. */
  identityLinked: boolean;

  /**
   * Whether this person can actually sign in.
   *
   * Null when nobody asked: a list does not check, because that would be one
   * call to campus-core per row. The profile asks, and shows the answer.
   */
  canSignIn: boolean | null;

  firstName: string | null;
  lastName: string | null;

  /** First and last together, as campus-core assembles it. */
  fullName: string | null;

  personalEmail: string | null;
  personalPhone: string | null;
  dateOfBirth: string | null;
  gender: string | null;

  /** Where their photograph is, from campus-core. Null when none is recorded. */
  photoUrl: string | null;

  departmentPublicId: string | null;
  departmentName: string | null;
  employeeCode: string;
  staffCategory: StaffCategory;
  designation: string | null;
  employmentType: EmploymentType;
  joiningDate: string | null;
  confirmationDate: string | null;
  relievingDate: string | null;
  highestQualification: string | null;
  specialization: string | null;
  priorExperienceMonths: number | null;
  teachingLoadHoursPerWeek: number | null;
  officialEmail: string | null;
  officialPhone: string | null;
  status: StaffStatus;
  rowVersion: number | null;

  /** Where they live. Absent on list rows, which do not fetch it. */
  addresses: PersonAddress[] | null;

  creator: number | null;
  creatorName: string | null;
  createdTime: string | null;
  lastModifier: number | null;
  lastModifierName: string | null;
  modifiedTime: string | null;
}

/**
 * What appointing or editing a member of staff sends.
 *
 * The person and the employment travel together: campus-core owns the first
 * and campus-management the second, and the server splits them. Neither the
 * institute nor the institution appears - both come from the signed-in user.
 */
export interface StaffRequest {
  firstName: string;
  middleName?: string | null;
  lastName: string;
  dateOfBirth?: string | null;
  gender?: string | null;
  personalEmail?: string | null;
  personalPhone?: string | null;
  photoUrl?: string | null;

  departmentPublicId?: string | null;
  employeeCode: string;
  staffCategory: StaffCategory;
  designation: string;
  employmentType: EmploymentType;
  joiningDate: string;
  confirmationDate?: string | null;
  highestQualification?: string | null;
  specialization?: string | null;
  priorExperienceMonths?: number | null;
  teachingLoadHoursPerWeek?: number | null;
  officialEmail?: string | null;
  officialPhone?: string | null;
  status?: StaffStatus;

  /**
   * Where they live, sent whole.
   *
   * An address absent from the list has been removed; omitting the field
   * leaves what is on file alone.
   */
  addresses?: AddressRequest[];

  /** What they studied, sent whole, on the same rule as the addresses. */
  qualifications?: QualificationRequest[];
}

/** One address, as the form sends it. */
export interface AddressRequest {
  addressType: 'PERMANENT' | 'CURRENT' | 'CORRESPONDENCE';
  addressLine1: string;
  addressLine2?: string | null;
  landmark?: string | null;
  city: string;
  district?: string | null;
  state: string;
  country?: string | null;
  postcode?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  primaryAddress?: boolean;
}

/** One qualification, as the form sends it. */
export interface QualificationRequest {
  level: string;
  degree: string;
  discipline?: string | null;
  institutionName?: string | null;
  universityName?: string | null;
  completionYear?: number | null;
  percentage?: number | null;
}

/** The three statuses that mean somebody has left. */
export type LeavingStatus = 'RESIGNED' | 'RETIRED' | 'TERMINATED';

/** What ending an employment sends. */
export interface StaffRelieveRequest {
  status: LeavingStatus;
  relievingDate: string;
}

/** What came of inviting somebody to sign in. Never carries a credential. */
export interface AccountInvitation {
  staffPublicId: string;
  hasAccount: boolean;
  invitationSent: boolean;
  message: string;
}

/** Where one of the institution's people lives. */
export interface PersonAddress {
  publicId: string;
  addressType: 'PERMANENT' | 'CURRENT' | 'CORRESPONDENCE';
  addressLine1: string;
  addressLine2: string | null;
  landmark: string | null;
  city: string;
  district: string | null;
  state: string;
  country: string;
  postcode: string | null;
  latitude: number | null;
  longitude: number | null;
  primaryAddress: boolean;
  /** The whole thing on one line, assembled by the server. */
  formatted: string;
}

/** What students said about one teacher. */
export interface StaffRating {
  responses: number;
  overall: number | null;
  teaching: number | null;
  clarity: number | null;
  engagement: number | null;
  fairness: number | null;
  availability: number | null;
  distribution: { stars: number; responses: number }[];
}

/** One day of the teaching week. */
export interface StaffWeeklyLoad {
  day: string;
  periods: number;
  hours: number;
}

/** One course they teach, and how much of their week it is. */
export interface StaffSubjectLoad {
  courseCode: string;
  courseTitle: string;
  offerings: number;
  hoursPerWeek: number;
  students: number;
}

/** How one of their courses did. */
export interface StaffCourseOutcome {
  courseCode: string;
  courseTitle: string;
  results: number;
  passPercentage: number | null;
  averagePercentage: number | null;
}

/** Classes taken, as the attendance register records them. */
export interface StaffSessionSummary {
  sessionsTaken: number;
  expected: number;
  present: number;
  attendancePercentage: number | null;
}

/** How one member of staff's teaching is going, in figures. */
export interface StaffPerformance {
  staffPublicId: string;
  rating: StaffRating;
  weeklyLoad: StaffWeeklyLoad[];
  subjects: StaffSubjectLoad[];
  outcomes: StaffCourseOutcome[];
  sessions: StaffSessionSummary;
}

/** The assistant's reading of what somebody is strong at. */
export interface StaffExpertise {
  staffPublicId: string;
  level: 'EMERGING' | 'ESTABLISHED' | 'ADVANCED' | 'DISTINGUISHED';
  headline: string;
  strengths: string[];
  development: string[];
  evidence: string[];
  promptName: string;
}

/**
 * The written summary that opens a performance report.
 *
 * In labelled parts rather than one block of prose, because a report template
 * places each paragraph somewhere of its own and a single string would leave
 * whoever builds it parsing sentences.
 */
export interface StaffPerformanceSummary {
  staffPublicId: string;
  summary: string;
  teaching: string | null;
  students: string | null;
  results: string | null;
  recommendation: string | null;
  evidence: string[];
  generatedAt: string;
  promptName: string;
}

/** One course a member of staff is teaching. */
export interface StaffAssignment {
  offeringPublicId: string;
  courseCode: string;
  courseTitle: string;
  termName: string | null;
  sectionName: string | null;
  teachingRole: string;
  weeklyHours: number | null;
  offeringStatus: string;
}

/** What one member of staff is carrying, and how it compares with their contract. */
export interface StaffTeaching {
  staffPublicId: string;
  contractedHoursPerWeek: number | null;
  assignedHoursPerWeek: number;
  utilisationPercentage: number | null;
  band: 'OVERLOADED' | 'BALANCED' | 'LIGHT' | 'UNASSIGNED' | 'NO_CONTRACT';
  assignments: StaffAssignment[];
}

/** One qualification a member of staff holds. */
export interface StaffQualification {
  level: string;
  degree: string | null;
  discipline: string | null;
  institutionName: string | null;
  universityName: string | null;
  completionYear: number | null;
  percentage: number | null;
  verified: boolean;
}

/** A post a member of staff holds in a department. */
export interface StaffResponsibility {
  departmentPublicId: string;
  departmentName: string;
  roleInDepartment: string;
  validFrom: string | null;
  validTill: string | null;
}

export type ProgramLevel =
  | 'PRIMARY' | 'SECONDARY' | 'HIGHER_SECONDARY' | 'DIPLOMA'
  | 'UNDERGRADUATE' | 'POSTGRADUATE' | 'DOCTORATE' | 'CERTIFICATE';

export type AcademicPattern = 'ANNUAL' | 'SEMESTER' | 'TRIMESTER';

export type ProgramStatus = 'ACTIVE' | 'INACTIVE' | 'PHASING_OUT';

/** A programme of study, exactly as /campus/programs returns one. */
export interface Program {
  publicId: string;
  departmentPublicId: string | null;
  departmentName: string | null;
  code: string;
  name: string;
  level: ProgramLevel;
  academicPattern: AcademicPattern;
  durationYears: number | null;
  termsPerYear: number | null;
  totalCredits: number | null;
  intakeCapacity: number | null;
  status: ProgramStatus;
}

/**
 * What create and update send for a programme.
 *
 * Neither the institute nor the institution appears: the server takes both
 * from the signed-in user.
 */
export interface ProgramRequest {
  departmentPublicId: string;
  code: string;
  name: string;
  level: ProgramLevel;
  academicPattern?: AcademicPattern;
  durationYears: number;
  /** Worked out from the pattern when it is left out. */
  termsPerYear?: number | null;
  totalCredits?: number | null;
  intakeCapacity?: number | null;
  status?: ProgramStatus;
}

export type BatchStatus = 'ACTIVE' | 'COMPLETED' | 'CANCELLED';

/**
 * The students who started a programme together.
 *
 * A batch is the year group - "B.Tech CSE 2026", "Class X 2025-26". Every
 * student belongs to one, and a roll number is numbered within it.
 */
export interface Batch {
  publicId: string;
  code: string;
  name: string;
  programPublicId: string | null;
  programName: string | null;
  departmentPublicId: string | null;
  departmentName: string | null;
  admissionYearName: string | null;
  intakeCapacity: number | null;
  expectedGraduationYear: number | null;
  status: BatchStatus;
  /** Counted from the students, never stored. */
  students: number;
  placesLeft: number;
  rowVersion: number | null;
  creator: number | null;
  creatorName: string | null;
  createdTime: string | null;
  lastModifier: number | null;
  lastModifierName: string | null;
  modifiedTime: string | null;
}

/** What opening or editing a batch sends. */
export interface BatchRequest {
  programPublicId: string;
  code: string;
  name: string;
  intakeCapacity: number;
  expectedGraduationYear?: number | null;
  status?: BatchStatus;
}

export type CourseType =
  | 'CORE' | 'ELECTIVE' | 'OPEN_ELECTIVE' | 'LAB'
  | 'PROJECT' | 'INTERNSHIP' | 'AUDIT' | 'VALUE_ADDED';

export type CourseStatus = 'ACTIVE' | 'INACTIVE' | 'ARCHIVED';

/** A course, exactly as /campus/courses returns one. */
export interface Course {
  publicId: string;
  departmentPublicId: string | null;
  departmentName: string | null;
  code: string;
  title: string;
  shortTitle: string | null;
  courseType: CourseType;
  credits: number | null;
  theoryHours: number | null;
  practicalHours: number | null;
  status: CourseStatus;
}

/**
 * The figures at the top of a department's page.
 *
 * One call rather than five counts, so the numbers on screen were all true at
 * the same moment.
 */
export interface DepartmentDashboard {
  department: Department;
  staffTotal: number;
  staffActive: number;
  staffTeaching: number;
  programTotal: number;
  programActive: number;
  courseTotal: number;
  studentTotal: number;
  studentActive: number;
  studentsPerTeacher: number | null;
}

/** How much a finding matters. */
export type InsightSeverity = 'CRITICAL' | 'WARNING' | 'INFO';

/** One thing the department's figures say about it. */
export interface DepartmentInsight {
  key: string;
  titleKey: string;
  message: string;
  severity: InsightSeverity;
  evidence: string | null;
}

/** One grade, and how many results carry it. */
export interface GradeCount {
  gradeCode: string;
  count: number;
}

/** One course's share of a department's results. */
export interface CoursePerformance {
  courseCode: string;
  courseTitle: string;
  results: number;
  passed: number;
  passRate: number | null;
  averagePercentage: number | null;
}

/**
 * How a department's students have done in published results.
 *
 * The pass rate is over passes and failures only: a withheld or absent result
 * is neither, and counting it as a failure would punish a department for exams
 * still being processed.
 */
export interface ExamPerformance {
  resultsPublished: number;
  passed: number;
  failed: number;
  passRate: number | null;
  averagePercentage: number | null;
  grades: GradeCount[];
  courses: CoursePerformance[];
}

/** One month of attendance marks. */
export interface MonthlyAttendance {
  month: string;
  marks: number;
  present: number;
  rate: number | null;
}

/** How attendance has gone in a department over a window of months. */
export interface AttendancePerformance {
  months: MonthlyAttendance[];
  overallRate: number | null;
  studentsBelowThreshold: number;
  studentsTracked: number;
}

/**
 * Text an assistant proposed, for a person to accept, edit or ignore.
 *
 * Never a saved value: nothing reaches the database until somebody presses
 * save on the form it was dropped into.
 */
export interface AiSuggestion {
  suggestion: string;
  generatedAt: string;
  promptName: string;
}

/** How much concern a student's record raises. */
export type RiskBand = 'HIGH' | 'MEDIUM' | 'LOW';

/** One student, and what put them on the list. */
export interface AtRiskStudent {
  studentPublicId: string;
  admissionNumber: string;
  rollNumber: string | null;
  programName: string | null;
  currentYearOfStudy: number | null;
  attendancePercentage: number | null;
  backlogs: number;
  overdueInvoices: number;
  overdueAmount: string | number | null;
  reasons: string[];
  riskScore: number;
  riskBand: RiskBand;
}

/**
 * The students of a department who need someone to look at them.
 *
 * Rules over records, not a prediction: each student carries the reasons and
 * the figures behind them, so the list can be checked rather than trusted.
 */
export interface AtRiskStudents {
  students: AtRiskStudent[];
  studentsConsidered: number;
  studentsAtRisk: number;
  flaggedForAttendance: number;
  flaggedForBacklogs: number;
  flaggedForFees: number;
}

/** Where a teacher sits against their contracted load. */
export type WorkloadBand = 'OVERLOADED' | 'BALANCED' | 'LIGHT' | 'UNASSIGNED' | 'NO_CONTRACT';

/** What one teacher is carrying. */
export interface TeacherWorkload {
  staffPublicId: string;
  employeeCode: string;
  designation: string | null;
  offerings: number;
  assignedHoursPerWeek: number;
  contractedHoursPerWeek: number | null;
  utilisation: number | null;
  band: WorkloadBand;
}

/**
 * What a department's teachers are carrying.
 *
 * Scoped by the teacher's own department, not by whose course it is: the
 * hours are the person's, wherever they teach them.
 */
export interface TeachingWorkload {
  teachers: TeacherWorkload[];
  teacherCount: number;
  assignedHoursTotal: number;
  averageUtilisation: number | null;
  overloadedCount: number;
  underloadedCount: number;
  unassignedCount: number;
}

/** The findings for a department, most serious first. */
export interface DepartmentInsights {
  generatedAt: string;
  insights: DepartmentInsight[];
}


export type EducationLevel =
  | 'TENTH' | 'TWELFTH' | 'DIPLOMA' | 'GRADUATION' | 'POST_GRADUATION' | 'OTHER';

export type RecordVerification = 'PENDING' | 'VERIFIED' | 'REJECTED' | 'NOT_REQUIRED';

/** One qualification a student held before this institution. */
export interface StudentEducation {
  educationLevel: EducationLevel;
  boardOrUniversity: string;
  institutionName: string;
  stream: string | null;
  rollNumber: string | null;
  passingYear: number;
  marksObtained: number | null;
  marksTotal: number | null;
  /** Worked out from the marks, so the two cannot disagree. */
  percentage: number | null;
  cgpa: number | null;
  certificateNumber: string | null;
  verificationStatus: RecordVerification;
  remarks: string | null;
}

/** What replacing a student's previous education sends. */
export interface StudentEducationRequest {
  educationLevel: EducationLevel;
  boardOrUniversity: string;
  institutionName: string;
  stream?: string | null;
  rollNumber?: string | null;
  passingYear: number;
  marksObtained?: number | null;
  marksTotal?: number | null;
  cgpa?: number | null;
  certificateNumber?: string | null;
  /** Left out, what was already recorded is kept. */
  verified?: boolean | null;
  remarks?: string | null;
}

/** One change in what a student is, as the trail keeps it. */
export interface StudentStatusHistory {
  fromStatus: StudentStatus | null;
  toStatus: StudentStatus;
  effectiveDate: string | null;
  reason: string | null;
  changedByName: string | null;
  recordedAt: string | null;
}

/**
 * The totals a student's page shows above its tabs.
 *
 * Every average is null rather than zero where nothing has been recorded. A
 * student whose course has not been examined yet has no performance figure;
 * they do not have a performance figure of nought.
 */
export interface StudentRecordSummary {
  classesHeld: number;
  classesAttended: number;
  attendancePercentage: number | null;
  performancePercentage: number | null;
  resultsCounted: number;
  coursesPassed: number;
  coursesFailed: number;
  gradePointAverage: number | null;
  creditsRegistered: number;
  creditsEarned: number;
  backlogCount: number;
  coursesRegistered: number;
  assignmentsPending: number;
  assignmentsGraded: number;
  tasksOpen: number;
  tasksDone: number;
}

/** One term a student has been enrolled for. */
export interface StudentTerm {
  termCode: string | null;
  termName: string | null;
  yearOfStudy: number | null;
  status: string | null;
  creditsRegistered: number | null;
  creditsEarned: number | null;
  sgpa: number | null;
  cgpa: number | null;
  attendancePercentage: number | null;
  backlogCount: number | null;
  promotionStatus: string | null;
  rollNumber: string | null;
}

/** One course a student registered on, with its attendance and its result. */
export interface StudentCourseRow {
  courseCode: string | null;
  courseTitle: string | null;
  termName: string | null;
  credits: number | null;
  registrationStatus: string | null;
  classesHeld: number;
  classesAttended: number;
  attendancePercentage: number | null;
  percentage: number | null;
  gradeCode: string | null;
  gradePoint: number | null;
  resultStatus: string | null;
  totalMarks: number | null;
  totalMax: number | null;
}

/** One mark recorded against a student in an examination. */
export interface StudentExamRow {
  examName: string | null;
  examCategory: string | null;
  courseCode: string | null;
  courseTitle: string | null;
  maxMarks: number | null;
  marksObtained: number | null;
  percentage: number | null;
  gradeCode: string | null;
  passed: boolean | null;
  evaluatedAt: string | null;
}

/** One calendar month of the attendance register. */
export interface StudentAttendanceMonth {
  /** `yyyy-MM`, which is what the axis is built from. */
  month: string;
  held: number;
  attended: number;
  percentage: number | null;
}

/** One assignment set on a course a student registered on. */
export interface StudentAssignmentRow {
  title: string | null;
  assignmentType: string | null;
  courseCode: string | null;
  courseTitle: string | null;
  maxMarks: number | null;
  dueAt: string | null;
  assignmentStatus: string | null;
  /** Null where they have not submitted. */
  submissionStatus: string | null;
  submittedAt: string | null;
  late: boolean | null;
  marksObtained: number | null;
  feedback: string | null;
}

/** One task assigned to a student. */
export interface StudentTaskRow {
  title: string | null;
  taskType: string | null;
  priority: string | null;
  status: string | null;
  progressPercent: number | null;
  dueAt: string | null;
  completedAt: string | null;
  assigneeRole: string | null;
}

/** Everything the institution has recorded about one student's studies. */
export interface StudentRecord {
  studentPublicId: string;
  summary: StudentRecordSummary;
  terms: StudentTerm[];
  courses: StudentCourseRow[];
  exams: StudentExamRow[];
  attendanceByMonth: StudentAttendanceMonth[];
  assignments: StudentAssignmentRow[];
  tasks: StudentTaskRow[];
}

/**
 * What entering an existing student sends.
 *
 * The other way a student comes into being is admissions; this is the
 * administrator's path for the students the institution already had.
 */
export interface StudentRequest {
  firstName: string;
  lastName?: string | null;
  dateOfBirth?: string | null;
  gender?: string | null;
  aadhaarNumber?: string | null;
  panNumber?: string | null;
  personalEmail?: string | null;
  personalPhone?: string | null;
  programPublicId: string;
  batchPublicId: string;
  currentYearOfStudy: number;
  /** This product's own code. Allotted when it is left out. */
  studentCode?: string | null;
  /** The institution's own registration number, where it brought one. */
  registrationNumber?: string | null;
  rollNumber?: string | null;
  admissionDate: string;
  admissionType?: string | null;
  status?: StudentStatus | null;
  hosteller?: boolean | null;
  usesTransport?: boolean | null;
}

/**
 * Where an application has reached.
 *
 * <p>The server's own ladder, not a copy of it: these are the values the API
 * returns, and the order here is the order the funnel is read in.
 */
export type ApplicationStage =
  | 'ENQUIRY' | 'FORM_STARTED' | 'SUBMITTED' | 'DOCUMENTS_PENDING'
  | 'UNDER_VERIFICATION' | 'INTERVIEW_SCHEDULED' | 'MERIT_LIST'
  | 'OFFER_ISSUED' | 'OFFER_ACCEPTED' | 'FEE_PENDING' | 'ENROLLED' | 'CLOSED';

export type ApplicationStatus =
  | 'IN_PROGRESS' | 'COMPLETED' | 'REJECTED' | 'WITHDRAWN' | 'EXPIRED' | 'ON_HOLD';

export type ApplicationSource = 'ONLINE' | 'WALK_IN' | 'AGENT' | 'REFERRAL' | 'CAMPAIGN';

export type ApplicationDecision = 'SELECTED' | 'WAITLISTED' | 'REJECTED';

export type OfferType = 'PROVISIONAL' | 'FIRM' | 'WAITLIST';

export type OfferStatus = 'ISSUED' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED' | 'WITHDRAWN';

export type AdmissionCycleStatus = 'DRAFT' | 'OPEN' | 'CLOSED' | 'CANCELLED';

export type AdmissionTypeCode =
  | 'REGULAR' | 'LATERAL_ENTRY' | 'TRANSFER' | 'MANAGEMENT' | 'NRI';

/**
 * What may be done to an application next.
 *
 * <p>Decided by the server from the stage it is in, and sent with every
 * application. A screen that worked the buttons out for itself would be a
 * second copy of the rules, and the two would disagree the first time one of
 * them changed.
 */
export type ApplicationAction =
  | 'EDIT' | 'SUBMIT' | 'DECIDE' | 'ISSUE_OFFER'
  | 'ACCEPT_OFFER' | 'DECLINE_OFFER' | 'ENROL' | 'WITHDRAW';

/** One intake the institution is admitting to. */
export interface AdmissionCycle {
  publicId: string;
  code: string;
  name: string;
  opensOn: string | null;
  closesOn: string | null;
  applicationFee: number | null;
  currency: string | null;
  offerValidityDays: number | null;
  online: boolean | null;
  status: AdmissionCycleStatus;
  /** How many applications have been filed under it. */
  applications: number;
  rowVersion: number | null;
}

/** What opening an intake sends. */
export interface AdmissionCycleRequest {
  code: string;
  name: string;
  opensOn: string;
  closesOn: string;
  applicationFee?: number | null;
  offerValidityDays?: number | null;
  online?: boolean | null;
}

/** An offer of a place. */
export interface AdmissionOffer {
  publicId: string;
  offerNumber: string;
  programPublicId: string | null;
  programName: string | null;
  batchPublicId: string | null;
  batchName: string | null;
  offerType: OfferType;
  issuedAt: string | null;
  expiresAt: string | null;
  tokenAmount: number | null;
  status: OfferStatus;
  respondedAt: string | null;
  declineReason: string | null;
  /** Still open: issued, and not yet expired. */
  live: boolean;
  issuedByName: string | null;
}

/** One application, exactly as /campus/admissions/applications returns it. */
export interface AdmissionApplication {
  publicId: string;
  applicationNumber: string;
  cyclePublicId: string | null;
  cycleName: string | null;
  programPublicId: string | null;
  programName: string | null;
  applicantFirstName: string | null;
  applicantLastName: string | null;
  /** Both names together, so a list need not join them itself. */
  applicantName: string | null;
  applicantEmail: string | null;
  applicantPhone: string | null;
  applicantDateOfBirth: string | null;
  applicantGender: string | null;
  /** The last four digits of their Aadhaar. The full number is never returned. */
  applicantAadhaarLastFour: string | null;
  applicantPan: string | null;
  stage: ApplicationStage;
  status: ApplicationStatus;
  source: ApplicationSource | null;
  entranceExamName: string | null;
  entranceRollNo: string | null;
  entranceScore: number | null;
  entranceRank: number | null;
  meritScore: number | null;
  meritRank: number | null;
  appliedQuota: string | null;
  submittedAt: string | null;
  decision: ApplicationDecision | null;
  decidedAt: string | null;
  decidedByName: string | null;
  decisionRemarks: string | null;
  /** The student this became, once it has been enrolled. */
  enrolledStudentPublicId: string | null;
  admissionNumber: string | null;
  /** The live offer, where one has been issued. */
  offer: AdmissionOffer | null;
  allowedActions: ApplicationAction[];
  rowVersion: number | null;
}

/**
 * What taking an application sends.
 *
 * <p>Only the name and the intake are required: a walk-in enquiry is taken at
 * a desk with half the form blank, and refusing it would push the institution
 * back to paper. Submission is where the rest becomes required.
 */
export interface AdmissionApplicationRequest {
  cyclePublicId: string;
  programPublicId?: string | null;
  applicantFirstName: string;
  applicantLastName?: string | null;
  applicantEmail?: string | null;
  applicantPhone?: string | null;
  applicantDateOfBirth?: string | null;
  applicantGender?: string | null;
  applicantAadhaar?: string | null;
  applicantPan?: string | null;
  source?: ApplicationSource | null;
  entranceExamName?: string | null;
  entranceRollNo?: string | null;
  entranceScore?: number | null;
  entranceRank?: number | null;
  appliedQuota?: string | null;
}

/** The institution's answer to an application. */
export interface ApplicationDecisionRequest {
  decision: ApplicationDecision;
  meritScore?: number | null;
  meritRank?: number | null;
  remarks?: string | null;
}

/** What issuing a place sends. */
export interface AdmissionOfferRequest {
  batchPublicId: string;
  offerType: OfferType;
  tokenAmount?: number | null;
}

/** What turning an accepted offer into a student sends. */
export interface EnrolmentRequest {
  admissionType: AdmissionTypeCode;
  hosteller?: boolean | null;
  usesTransport?: boolean | null;
  rollNumber?: string | null;
}

/**
 * The letter an applicant receives, as the server rendered it.
 *
 * Rendered there rather than here so what is printed, what is emailed and
 * what is stamped are one document rather than three.
 */
export interface AdmissionLetter {
  /** ACKNOWLEDGEMENT, OFFER or CONFIRMATION — decided by the stage. */
  kind: string;
  title: string;
  reference: string;
  issuedOn: string;
  html: string;
  css: string;
  /** Whether the institution has stamped it. */
  stamped: boolean;
  /** The verification code on the stamp, where there is one. */
  stampCode: string | null;
}

export type DocumentVerification = 'PENDING' | 'VERIFIED' | 'REJECTED' | 'RESUBMIT';

/**
 * One line of the documents checklist.
 *
 * Every line the institution asks for appears, whether or not anything has
 * been produced against it: the question the screen answers is what is still
 * missing.
 */
export interface ApplicationDocument {
  /** Null until something is uploaded. */
  publicId: string | null;
  documentType: string;
  label: string;
  required: boolean;
  uploaded: boolean;
  fileName: string | null;
  contentType: string | null;
  sizeBytes: number | null;
  documentNumber: string | null;
  verificationStatus: DocumentVerification | null;
  verifiedByName: string | null;
  verifiedAt: string | null;
  rejectionReason: string | null;
  uploadedAt: string | null;
}

/** How an intake is going: how many applications sit at each stage. */
export interface AdmissionFunnel {
  cyclePublicId: string | null;
  cycleName: string | null;
  total: number;
  enrolled: number;
  closed: number;
  stages: AdmissionStageCount[];
}

/** One stage of the funnel. */
export interface AdmissionStageCount {
  stage: ApplicationStage;
  applications: number;
}

/** A tile on the dashboard. The API decides what the tiles are. */
export interface DashboardMetric {
  key: string;
  label: string;
  value: number | string;
  /** Change against the previous period, as a percentage. Null when unknown. */
  deltaPercent: number | null;
  /** Which way is good, so the colour is not guessed from the sign. */
  improvement: 'UP_IS_GOOD' | 'DOWN_IS_GOOD' | 'NEUTRAL';
}
