-- =============================================================================
-- Campus Intellect — Full RAG Knowledge Seed (PostgreSQL maip_knowledge)
-- =============================================================================
-- Prerequisites: knowledge_documents + knowledge_chunks tables (MAIP RAG schema)
--
-- USAGE:
--   psql -h localhost -U postgres -d maip_knowledge \
--     -f campus-intellect-app/src/main/resources/db/campus-intellect-rag-seed.sql
--
--   curl -X POST http://localhost:8090/api/v1/knowledge/index \
--     -H "Content-Type: application/json" \
--     -d '{"reindex":true}'
--
-- Document ID scheme (c0000000-0000-4000-8000-XXXXXXXX):
--   000001-000009  Platform & entity master data
--   000010-000029  Per-entity MASTERDATA detail
--   000030-000049  API_DOCUMENTATION (REST modules)
--   000050-000069  BUSINESS_RULE
--   000070-000089  TOOL_METADATA / TOOL_DESCRIPTION
--   000090-000099  PROMPT_TEMPLATE & AI routing
--   000100+        EXECUTION_HISTORY samples
--
-- Campus Intellect base URL:
--   http://localhost:8081/campusIntellect
-- Auth: Bearer JWT from POST /auth/login
-- =============================================================================

-- ── PLATFORM OVERVIEW ─────────────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000001',
    'Campus Intellect — Platform Overview',
    'BUSINESS_RULE',
    'PENDING',
    'Campus Intellect is a smart campus management backend (Spring Boot, MariaDB).
Base URL: http://localhost:8081/campusIntellect
Default port: 8081. Context path: /campusIntellect.

Authentication:
  POST /auth/login — returns JWT Bearer token
  POST /auth/register — new user registration
  POST /auth/forgot-password — password reset flow
All protected APIs require: Authorization: Bearer <token>

Response wrapper (all REST APIs):
  { "data": <payload>, "statusCode": 200, "message": "..." }

Multi-tenant scope: most APIs filter by institutionId from JWT (current user institution).

Core modules:
  Master Data: Institution, Department, Class, Subject, Teacher, Student
  Operations: Student Enrollment, Student Fees, Attendance, Documents
  Academics: Lecture Plan, Student Groups, Teacher Groups
  Events: Meeting Event (calendar), Comments on events
  Support: Emergency Support, Notifications
  Dashboards: Main, Admission, Accounting, Document Verification
  AI: /ai/prompt, /ai/lecture-assistant, WebSocket AI chat with templateRoute routing

Do not invent student/teacher data — use API responses only.
Sensitive Aadhar/salary data must not be echoed in chat.',
    '{"module":"GENERAL","source":"campus-intellect","version":"2.0"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── ENTITY RELATIONSHIP MASTERDATA (ER diagram text) ─────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000002',
    'Campus Intellect — Entity Relationship Master Data',
    'MASTERDATA',
    'PENDING',
    'Hierarchy:
Institution (root tenant)
  ├── InstitutionConfig (per-institution settings)
  ├── Department (unique per institution name; departmentCode globally unique)
  │     ├── ClassInfo (belongs to department + institution)
  │     │     └── Subject (belongs to class)
  │     ├── Teacher (many per department; optional HOD)
  │     └── Student (via classInfo.department)
  ├── TeacherGroup (institution-scoped groups of teachers)
  ├── StudentGroup (by institution / department / subject / class)
  ├── MeetingEvent (institution calendar events)
  ├── AttendanceSession → StudentAttendance (per student check-in)
  ├── Document / StudentDocument (verification workflow)
  ├── StudentFees (tuition, hostel, etc.; Razorpay payment)
  ├── EmergencySupport (student safety tickets)
  ├── Notification (per user / institution)
  ├── LecturePlan + LectureSubtask (weekly class scheduling)
  ├── RecentActivity (audit feed per institution)
  └── User (login) — linked to Student or Teacher profile

Student enrollment pipeline (stages):
  academic-details → document-details → fees-details → complete

Foreign keys (logical):
  Student.institutionId, Student.departmentId, Student.classId
  ClassInfo.departmentId, ClassInfo.institutionId
  Subject.classId
  Department.institutionId',
    '{"module":"MASTERDATA","subtype":"ER_DIAGRAM","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── MASTERDATA: Institution ───────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000010',
    'Master Data — Institution',
    'MASTERDATA',
    'PENDING',
    'Entity: Institution (table INSTITUTION)
Purpose: Top-level school/college/university tenant.

Key fields:
  id (Long, PK), uniqueId (UUID string), name, institutionCode
  type: SCHOOL | COLLEGE | UNIVERSITY
  status: ACTIVE | INACTIVE
  address, city, state, country, pincode, division, region
  contactEmail, contactPhone, website, logoUrl
  latitude, longitude

APIs (prefix /institution):
  POST /create — create institution
  POST /register — self-service institution registration
  POST /update — update institution
  GET /uniqueId/{uniqueId} — fetch by uniqueId
  GET /list — list all institutions

Aliases for AI: institute, college, university, campus, organization.
Related entities: Department, InstitutionConfig, all child records scoped by institutionId.',
    '{"module":"MASTERDATA","entity":"Institution","table":"INSTITUTION","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000011',
    'Master Data — Department',
    'MASTERDATA',
    'PENDING',
    'Entity: Department (table DEPARTMENT)
Purpose: Academic department within an institution (e.g. CSE, ECE, Mechanical).

Key fields:
  id, uniqueId, name, departmentCode (unique), description
  institution (FK), hod (Teacher FK — Head of Department)
  teachers (OneToMany), classes (OneToMany)

Constraint: unique (institutionId + name).

APIs (prefix /department):
  POST /create, POST /create-with-details, POST /update
  POST /import (multipart Excel), GET /export (Excel)
  GET /institution/{uniqueId}, GET /institution/id/{institutionId}
  GET /uniqueId/{uniqueId}, GET /{departmentId}/teachers
  POST /assign-teachers, POST /generateDepartmentCode
  DELETE /{uniqueId}

AI routing: templateRoute "departments-list" or "department-academics" when user manages subjects/teachers per department.',
    '{"module":"MASTERDATA","entity":"Department","table":"DEPARTMENT","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000012',
    'Master Data — ClassInfo',
    'MASTERDATA',
    'PENDING',
    'Entity: ClassInfo (table CLASS_INFO)
Purpose: A class/section/batch within a department (e.g. CSE-A 2024, B.Tech Year 2).

Key fields:
  id, uniqueId, name, classCode, classType (REGULAR, etc.)
  semester (enum Semester), academicYear
  department (FK), institution (FK)
  capacity, roomNumber

APIs (prefix /class):
  POST /create, PUT /update/{id}, GET /{id}
  GET /institution/{institutionId}, GET /department/{departmentId}
  DELETE /{id}

Students link via Student.classId. Subjects link via Subject.classId.',
    '{"module":"MASTERDATA","entity":"ClassInfo","table":"CLASS_INFO","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000013',
    'Master Data — Subject',
    'MASTERDATA',
    'PENDING',
    'Entity: Subject (table SUBJECT)
Purpose: Course subject taught in a class (e.g. Data Structures, Mathematics-II).

Key fields:
  id, name, code, credits, description
  classInfo (FK), assigned teacher optional

APIs (prefix /subject):
  POST /create, PUT /update/{id}, GET /{id}
  GET /class/{classId}, DELETE /{id}

Used in: StudentGroup (subject-based groups), LecturePlan scheduling.',
    '{"module":"MASTERDATA","entity":"Subject","table":"SUBJECT","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000014',
    'Master Data — Student',
    'MASTERDATA',
    'PENDING',
    'Entity: Student (table STUDENT)
Purpose: Enrolled student profile for an institution.

Key fields:
  id, uniqueId (UUID), studentId (institution roll number, unique)
  institutionId, departmentId, classId, userId (login link)
  firstName, lastName, middleName, email, phoneNumber (10 digits)
  dateOfBirth, gender (MALE/FEMALE/OTHER), bloodGroup
  address, city, state, pincode
  fatherName, motherName, fatherPhone
  status: ACTIVE | INACTIVE | SUSPENDED | GRADUATED
  aadharNumber, aadharName, aadharDateOfBirth, aadharAddress
  registrationStatus for enrollment pipeline

APIs (prefix /student):
  POST /create, PUT /update/{id}, GET /{id}, GET /me
  GET /uniqueId?uniqueId=, GET /all
  GET /institution/{institutionId}, GET /class/{classId}
  GET /institution/{institutionId}/department/{departmentId}
  POST /search — body filters: firstName_like, lastName_like, studentId, institutionId; query offset, limit
  DELETE /{id}

AI: "how many students", "search students", "open student list" → templateRoute students-list.',
    '{"module":"MASTERDATA","entity":"Student","table":"STUDENT","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000015',
    'Master Data — Teacher',
    'MASTERDATA',
    'PENDING',
    'Entity: Teacher (table TEACHER)
Purpose: Faculty/staff member assigned to department and subjects.

Key fields:
  id, uniqueId, employeeId, firstName, lastName, email, phone
  institution, department, user (login)
  teacherType, status (ACTIVE/INACTIVE)
  qualification, experience, designation

APIs (prefix /teacher):
  POST /create
  GET /institution/{institutionId}
  GET /available-for-department?departmentId=
  POST /search — filter map in body

Related: TeacherGroup, Department HOD, LecturePlan assignments.',
    '{"module":"MASTERDATA","entity":"Teacher","table":"TEACHER","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000016',
    'Master Data — User & Auth',
    'MASTERDATA',
    'PENDING',
    'Entity: User (table USER)
Purpose: Login account; may link to Student or Teacher.

Roles: ADMIN, INSTITUTION_ADMIN, TEACHER, STUDENT, etc. (from JWT roles array)

Auth APIs (prefix /auth):
  POST /login — body: { username, password } → token, userId, institutionId, studentId, roles
  POST /register — RegisterRequest (student/teacher signup fields)
  POST /forgot-password — email recovery

JWT used on all other /campusIntellect/* endpoints.
Login URL for agents: http://localhost:8081/campusIntellect/auth/login',
    '{"module":"MASTERDATA","entity":"User","table":"USER","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000017',
    'Master Data — Student Enrollment & Academic',
    'MASTERDATA',
    'PENDING',
    'Entities: StudentAcademic, StudentEducation, StudentDocument (enrollment sub-records)

Enrollment API (prefix /student-enrollment):
  POST /academic-details/{studentId} — prior education, marks
  POST /document-details/{studentId} — upload verification docs
  POST /fees-details/{studentId} — fee structure selection
  GET /progress/{studentId} — current stage
  PUT /complete/{studentId} — finalize enrollment
  GET /in-progress/{institutionId} — pending enrollments
  GET /next-stage/{studentId} — next required step

Enums: RegistrationStatus, AcademicStatus, AcademicType, EducationType, DocumentType, DocumentStatus

Admission dashboard: GET /admission-dashboard/{institutionId}',
    '{"module":"MASTERDATA","entity":"StudentEnrollment","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000018',
    'Master Data — Student Fees & Payments',
    'MASTERDATA',
    'PENDING',
    'Entity: StudentFees (fee line items per student)

FeeType enum: TUITION, HOSTEL, TRANSPORT, LIBRARY, EXAM, OTHER
PaymentStatus: PENDING, PAID, OVERDUE, PARTIAL

APIs (prefix /student-fees):
  POST /create-bulk — bulk fee generation for institution
  GET /me — current student fees
  GET /institution/{institutionId}/payable — overdue/payable list
  POST /{feeId}/record-payment — manual payment record
  POST /{feeId}/create-payment-order — Razorpay order
  POST /{feeId}/verify-payment — Razorpay verify

Notification: POST /notification/notify-student-overdue-fee
Accounting dashboard: GET /accounting-dashboard/{institutionId}',
    '{"module":"MASTERDATA","entity":"StudentFees","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000019',
    'Master Data — Attendance',
    'MASTERDATA',
    'PENDING',
    'Entities: AttendanceSession, StudentAttendance, AttendanceOtp

Flow:
  1. Admin creates session: POST /attendance/sessions
  2. Session QR: GET /attendance/session/{sessionId}/qr
  3. Student daily QR: GET /attendance/student/{studentId}/qr
  4. OTP: POST /attendance/send-otp
  5. Check-in: POST /attendance/check-in

Reports:
  GET /attendance/report/student/{studentId}?start=&end=
  GET /attendance/report/session/{sessionId}?date=
  GET /attendance/report/monthly?institutionId=&start=&end=
  GET /attendance/sessions?institutionId=',
    '{"module":"MASTERDATA","entity":"Attendance","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000020',
    'Master Data — Meeting Event (Calendar)',
    'MASTERDATA',
    'PENDING',
    'Entity: MeetingEvent — institution events/meetings (not lecture plans)

Status: DRAFT, PUBLISHED, CANCELLED (MeetingEventStatus)

APIs (prefix /meeting-event):
  POST /create, PUT /{id}, GET /{id}
  GET /institution/{institutionId}
  GET /calendar?institutionId=&startDate=&endDate= (ISO dates)
  POST /{id}/publish, POST /{id}/cancel, DELETE /{id}

Comments: POST /comment/{entityType}/{entityId} where entityType EVENT or NOTICE

AI queries: "events this week" counts Monday–Sunday range via repository.',
    '{"module":"MASTERDATA","entity":"MeetingEvent","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000021',
    'Master Data — Lecture Plan',
    'MASTERDATA',
    'PENDING',
    'Entities: LecturePlan, LectureSubtask
Purpose: Weekly lecture scheduling with AI-generated subtasks (distinct from MeetingEvent staff meetings).

Enums: LecturePublishStatus, TeacherLectureResponseStatus

APIs (prefix /lecture-plan):
  POST /create — create plan
  GET /{id}
  GET /calendar?institutionId=&startDate=&endDate=
  GET /my-assignments — teacher view
  POST /{id}/teacher-response — accept/decline
  POST /generate-subtasks — AI bullet points for lecture

AI: templateRoute "lecture-planner" for schedule lecture / assign work this week.
AI REST: POST /ai/lecture-assistant',
    '{"module":"MASTERDATA","entity":"LecturePlan","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000022',
    'Master Data — Document Verification',
    'MASTERDATA',
    'PENDING',
    'Entity: Document (certificates, transcripts, ID proofs)

DocumentStatus: PENDING, APPROVED, REJECTED, ISSUED
DocumentType: per enum (AADHAR, MARKSHEET, etc.)

APIs (prefix /document):
  POST /create, GET /{id}, GET /uniqueId/{uniqueId}
  GET /student/{studentId}, GET /institution/{institutionId}
  GET /department/{departmentId}, GET /department/{departmentId}/status/{status}
  GET /status/{status}/institution/{institutionId}
  POST /approve, POST /reject
  POST /generate/{id}, POST /issue/{id}

Dashboard: GET /document-verification-dashboard/{institutionId}',
    '{"module":"MASTERDATA","entity":"Document","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000023',
    'Master Data — Emergency Support',
    'MASTERDATA',
    'PENDING',
    'Entity: EmergencySupport, EmergencySupportDocument
Purpose: Student safety / help requests with location and status workflow.

APIs (prefix /emergency-support):
  POST /create
  GET /institution/{institutionId}
  GET /student/{studentId}, GET /{id}
  POST /{id}/status — update OPEN/IN_PROGRESS/CLOSED

AI: "any student need help", "emergency support" → templateRoute support-list',
    '{"module":"MASTERDATA","entity":"EmergencySupport","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000024',
    'Master Data — Student Group & Teacher Group',
    'MASTERDATA',
    'PENDING',
    'StudentGroup: collaborative groups (project teams, study groups)
  POST /student-group/create
  GET /institution/{id}, /department/{id}, /subject/{id}, /class/{id}
  GET /all/{institutionId}, /student/{studentId}, /{id}
  PUT /update/{id}, DELETE /delete/{id}
  POST /leave/{groupId}/student/{studentId}
  GET /students/{institutionId}

TeacherGroup: faculty teams
  POST /teacher-group/create
  GET /teachers, GET /all/{institutionId}, GET /{id}
  PUT /update/{id}, DELETE /delete/{id}

GroupStatus enum for active/archived groups.',
    '{"module":"MASTERDATA","entity":"StudentGroup","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000025',
    'Master Data — Notification & Recent Activity',
    'MASTERDATA',
    'PENDING',
    'Notification entity — in-app alerts per user/institution.

APIs (prefix /notification):
  POST /create
  PUT /read/{id}
  GET /user/{userId}, GET /user/{userId}/unread
  GET /user/{userId}/unread-count
  GET /institution/{institutionId}/type/{type}
  DELETE /delete/{id}
  POST /notify-student-overdue-fee

RecentActivity — institution activity feed.
  GET /recent-activity/{institutionId}
  RecentActivityType enum for categorization.',
    '{"module":"MASTERDATA","entity":"Notification","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── API CATALOG: Auth & Institution ─────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000030',
    'API — Auth Login & Register',
    'API_DOCUMENTATION',
    'PENDING',
    'POST /auth/login
Base: http://localhost:8081/campusIntellect/auth/login
Body: { "username": "email or username", "password": "..." }
Response data: token, type=Bearer, userId, institutionId, institutionName, departmentId, roles[], studentId, firstName, lastName

POST /auth/register
Body: RegisterRequest (email, password, role, institution linkage fields)

POST /auth/forgot-password
Body: { "email": "..." }

Use returned token in all subsequent API calls.',
    '{"module":"AUTH","httpMethod":"POST","paths":["/auth/login","/auth/register","/auth/forgot-password"],"source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000031',
    'API — Student Search & CRUD',
    'API_DOCUMENTATION',
    'PENDING',
    'Search all students (paginated):
POST http://localhost:8081/campusIntellect/student/search?offset=0&limit=100
Auth: Bearer JWT
Body filters (all optional):
  { "firstName_like": "rah", "lastName_like": "kumar", "studentId": "STU2024001", "institutionId": 1 }

List endpoints:
  GET /student/all
  GET /student/institution/{institutionId}
  GET /student/class/{classId}
  GET /student/institution/{institutionId}/department/{departmentId}
  GET /student/me — logged-in student profile
  GET /student/{id}

Create:
POST /student/create
Required: institutionId, firstName, lastName, dateOfBirth, gender, address, fatherName, bloodGroup, status
Optional: departmentId, classId, studentId (auto-generated if empty), email, phoneNumber',
    '{"module":"STUDENT","httpMethod":"POST","path":"/student/search","toolName":"Search Students","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000032',
    'API — Department & Class & Subject',
    'API_DOCUMENTATION',
    'PENDING',
    'Department:
  POST /department/create, /create-with-details, /update
  GET /department/institution/id/{institutionId}
  POST /department/assign-teachers
  POST /department/import (multipart), GET /department/export

Class:
  POST /class/create, PUT /class/update/{id}
  GET /class/institution/{institutionId}, GET /class/department/{departmentId}

Subject:
  POST /subject/create, GET /subject/class/{classId}

Institution:
  GET /institution/list, POST /institution/register

Pincode validation:
  GET /Pincode/generate/{pincode}',
    '{"module":"ACADEMICS","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000033',
    'API — Attendance Full Reference',
    'API_DOCUMENTATION',
    'PENDING',
    'Attendance module — http://localhost:8081/campusIntellect/attendance

Create session:
  POST /attendance/sessions
  Body: institutionId, classId or subjectId, sessionDate, etc. (CreateAttendanceSessionRequestDto)

Student QR (daily):
  GET /attendance/student/{studentId}/qr

Session QR:
  GET /attendance/session/{sessionId}/qr

OTP check-in:
  POST /attendance/send-otp — SendOtpRequestDto
  POST /attendance/check-in — AttendanceCheckInRequestDto (otp, sessionId, studentId)

Reports:
  GET /attendance/report/student/{studentId}?start=YYYY-MM-DD&end=YYYY-MM-DD
  GET /attendance/report/session/{sessionId}?date=YYYY-MM-DD
  GET /attendance/report/monthly?institutionId=1&start=&end=',
    '{"module":"ATTENDANCE","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000034',
    'API — Meeting Event Calendar',
    'API_DOCUMENTATION',
    'PENDING',
    'Meeting Event APIs:
POST /meeting-event/create
PUT /meeting-event/{id}
GET /meeting-event/{id}
GET /meeting-event/institution/{institutionId}
GET /meeting-event/calendar?institutionId=1&startDate=2026-05-26&endDate=2026-06-01
POST /meeting-event/{id}/publish
POST /meeting-event/{id}/cancel
DELETE /meeting-event/{id}

MeetingEventRequestDto typical fields:
  title, description, startDateTime, endDateTime, location, institutionId, status

Comment on event:
  POST /comment/EVENT/{eventId}
  GET /comment/EVENT/{eventId}',
    '{"module":"CALENDAR","httpMethod":"POST","path":"/meeting-event/create","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000035',
    'API — Lecture Plan & AI Assistant',
    'API_DOCUMENTATION',
    'PENDING',
    'Lecture Plan:
POST /lecture-plan/create
GET /lecture-plan/{id}
GET /lecture-plan/calendar?institutionId=&startDate=&endDate=
GET /lecture-plan/my-assignments
POST /lecture-plan/{id}/teacher-response
POST /lecture-plan/generate-subtasks — AI subtask generation

AI Chat REST:
POST /ai/prompt — general intent routing (returns templateRoute, message)
POST /ai/lecture-assistant — lecture-specific AI help

WebSocket: AI chat session with same templateRoute semantics as REST.',
    '{"module":"LECTURE","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000036',
    'API — Student Fees & Razorpay',
    'API_DOCUMENTATION',
    'PENDING',
    'Student Fees:
POST /student-fees/create-bulk
GET /student-fees/me
GET /student-fees/institution/{institutionId}/payable
POST /student-fees/{feeId}/record-payment
POST /student-fees/{feeId}/create-payment-order
POST /student-fees/{feeId}/verify-payment

Enrollment fees stage:
POST /student-enrollment/fees-details/{studentId}',
    '{"module":"FEES","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000037',
    'API — Dashboards',
    'API_DOCUMENTATION',
    'PENDING',
    'Main Dashboard:
GET /dashboard/{institutionId}
GET /dashboard/student-distribution/{institutionId}
GET /dashboard/teacher-distribution/{institutionId}

Admission Dashboard:
GET /admission-dashboard/{institutionId}

Accounting Dashboard:
GET /accounting-dashboard/{institutionId}

Document Verification Dashboard:
GET /document-verification-dashboard/{institutionId}',
    '{"module":"DASHBOARD","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000038',
    'API — Complete REST Endpoint Index',
    'API_DOCUMENTATION',
    'PENDING',
    'Campus Intellect REST index (all @RequestMapping paths):

/auth — login, register, forgot-password
/institution — create, register, update, uniqueId, list
/InstitutionConfig — create
/department — CRUD, import, export, assign-teachers, teachers list
/class — CRUD, by institution/department
/subject — CRUD, by class
/student — CRUD, search, me, by institution/class/department
/student-enrollment — academic, document, fees stages, progress, complete
/student-fees — bulk, me, payable, payment, Razorpay
/student-group — CRUD, leave, students list
/teacher — create, by institution, search, available-for-department
/teacher-group — CRUD, teachers
/attendance — QR, OTP, check-in, sessions, reports
/meeting-event — CRUD, calendar, publish, cancel
/lecture-plan — CRUD, calendar, assignments, subtasks, teacher-response
/document — CRUD, approve, reject, generate, issue
/emergency-support — create, list, status
/notification — CRUD, unread, overdue fee notify
/comment — POST/GET by entityType/entityId
/dashboard, /admission-dashboard, /accounting-dashboard, /document-verification-dashboard
/recent-activity/{institutionId}
/ai — prompt, lecture-assistant
/content-generation/generate
/Pincode/generate/{pincode}',
    '{"module":"GENERAL","subtype":"API_INDEX","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── BUSINESS RULES ────────────────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000050',
    'Business Rules — Student Management',
    'BUSINESS_RULE',
    'PENDING',
    'Student ID must be unique per institution; auto-generated if not supplied on create.
Phone numbers must be exactly 10 digits.
Email must be valid format when provided.
Student search is case-insensitive partial match on firstName_like and lastName_like.
Deleting a student requires existing record; cascades depend on DB constraints.
Only users with institution scope can list students for their institutionId.
Students link to User for portal login after registration completes.',
    '{"module":"STUDENT","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000051',
    'Business Rules — Enrollment Pipeline',
    'BUSINESS_RULE',
    'PENDING',
    'Enrollment stages must complete in order:
  1. academic-details
  2. document-details
  3. fees-details
  4. complete (PUT)

GET /student-enrollment/progress/{studentId} returns current stage.
GET /next-stage tells admin what is missing.
In-progress list: GET /in-progress/{institutionId} for admission dashboard.
Document approval required before issue certificate APIs.',
    '{"module":"ENROLLMENT","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000052',
    'Business Rules — Attendance & QR',
    'BUSINESS_RULE',
    'PENDING',
    'Attendance check-in requires valid OTP within time window.
Each student has a rotating daily QR for self check-in.
Teachers/admins create sessions tied to institution and class/subject.
Monthly report aggregates daily counts for institution date range.
Do not share OTP or QR tokens in AI chat responses — refer users to the app UI.',
    '{"module":"ATTENDANCE","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000053',
    'Business Rules — Meeting Event vs Lecture Plan',
    'BUSINESS_RULE',
    'PENDING',
    'MeetingEvent = institution events, meetings, notices on calendar (staff/events).
LecturePlan = academic class schedule with subjects, teachers, subtasks.

Do NOT confuse:
  "schedule a meeting with HR" → MeetingEvent (/meeting-event)
  "schedule lecture for CSE" → LecturePlan (templateRoute lecture-planner)

Meeting events: publish before visible to all; cancel retains audit trail.
Date params always ISO YYYY-MM-DD for calendar range queries.
Default timezone Asia/Kolkata for scheduling agents.',
    '{"module":"CALENDAR","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000054',
    'Business Rules — Fees & Accounting',
    'BUSINESS_RULE',
    'PENDING',
    'Fees can be bulk-created per institution/academic year.
Overdue fees trigger notification via /notification/notify-student-overdue-fee.
Razorpay flow: create-payment-order → client checkout → verify-payment.
Manual record-payment for cash/cheque at admin desk.
Accounting dashboard shows collections and pending dues — read-only for AI unless explicit payment API called.',
    '{"module":"FEES","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000055',
    'Business Rules — AI Chat & Dynamic Queries',
    'BUSINESS_RULE',
    'PENDING',
    'Campus AI fast-path (no LLM) handles:
  - schedule lecture / lecture planner → templateRoute lecture-planner
  - department academics / manage subjects → departments-list or department-academics
  - how many students (institute) → count from DB
  - how many students in {dept} → department name resolution
  - how many departments → count
  - events this week → meeting event count Mon–Sun
  - emergency support / student need help → support-list
  - send mail to student → students-list

Voice typos normalized: stuident→student, departmrnt→department, evemt→event.

LLM returns JSON: entity, intent, templateRoute, description, confidence.
Never expose templateRoute keys to end users in spoken responses.',
    '{"module":"AI","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── TOOL METADATA ─────────────────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000070',
    'Tool — Search Students',
    'TOOL_METADATA',
    'PENDING',
    'Tool Name: Search Students
Module: Student Management
Entity: Student
API: POST /student/search
When to use:
  - find student by name
  - list all students with pagination
  - filter by institution or student ID
When NOT to use:
  - create new student (use POST /student/create)
  - get only current logged-in profile (use GET /student/me)
Auth: Campus JWT required',
    '{"module":"STUDENT","toolName":"Search Students","httpMethod":"POST","path":"/student/search","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000071',
    'Tool — Open Students Directory (UI Route)',
    'TOOL_METADATA',
    'PENDING',
    'Tool Name: Open Students Directory
Module: Student Management
templateRoute: students-list
When to use:
  - show student list UI
  - send email to a student (pick from list)
  - manage student profiles
No direct API — navigates frontend; data loaded via GET /student/institution/{id} or /search',
    '{"module":"STUDENT","toolName":"Open Students Directory","templateRoute":"students-list","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000072',
    'Tool — Lecture Planner',
    'TOOL_METADATA',
    'PENDING',
    'Tool Name: Lecture Planner
templateRoute: lecture-planner
Module: Academics
APIs: /lecture-plan/*, POST /lecture-plan/generate-subtasks
When to use:
  - schedule class lectures this week
  - assign teaching work
  - generate AI subtasks for a lecture
When NOT to use:
  - staff meetings (use Meeting Event /meeting-event)',
    '{"module":"LECTURE","toolName":"Lecture Planner","templateRoute":"lecture-planner","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000073',
    'Tool — Department Academics',
    'TOOL_METADATA',
    'PENDING',
    'Tool Name: Department Academics
templateRoute: department-academics (named dept) or departments-list (no dept)
Module: Academics
When to use:
  - manage subjects per class
  - assign teachers to subjects
  - open CSE department academics
Binding data auto-attached: institutionId, departmentId, departmentName',
    '{"module":"DEPARTMENT","toolName":"Department Academics","templateRoute":"department-academics","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000074',
    'Tool — Emergency Support List',
    'TOOL_METADATA',
    'PENDING',
    'Tool Name: Emergency Support List
templateRoute: support-list
API: GET /emergency-support/institution/{institutionId}
When to use:
  - student needs help
  - open support tickets
  - latest emergency case',
    '{"module":"SUPPORT","toolName":"Emergency Support","templateRoute":"support-list","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000075',
    'Tool — Campus Login',
    'TOOL_METADATA',
    'PENDING',
    'Tool Name: Campus Intellect Login
API: POST /auth/login
Purpose: Obtain JWT for all other tools
When to use: before any authenticated Campus API call
Returns: token, institutionId, roles, studentId (if student user)',
    '{"module":"AUTH","toolName":"Campus Login","path":"/auth/login","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── TOOL DESCRIPTIONS ─────────────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000080',
    'Tool Description — Search Students',
    'TOOL_DESCRIPTION',
    'PENDING',
    'The Search Students tool queries the Campus Intellect student directory with optional name filters and pagination.
Administrators use it to find enrollees before sending notifications, updating records, or checking fee status.
Call POST /student/search with an empty body {} to retrieve all students (respecting offset/limit).
Combine firstName_like and lastName_like for fuzzy name search.
Results include institutionName, departmentName, className for display in AI responses.',
    '{"module":"STUDENT","toolName":"Search Students","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000081',
    'Tool Description — Student Enrollment',
    'TOOL_DESCRIPTION',
    'PENDING',
    'Student Enrollment guides new admits through academic history, document upload, and fee setup before activation.
Admins track incomplete registrations via in-progress list API.
Each stage POST stores partial data; complete marks student ready for class assignment.
Integrates with document verification and fee payment modules.',
    '{"module":"ENROLLMENT","toolName":"Student Enrollment","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000082',
    'Tool Description — Attendance QR Check-in',
    'TOOL_DESCRIPTION',
    'PENDING',
    'Attendance QR Check-in lets students mark presence by scanning session QR or entering OTP.
Faculty create sessions aligned to class schedules; reports show per-student and per-session attendance.
Supports monthly institution-wide attendance analytics for accreditation compliance.',
    '{"module":"ATTENDANCE","toolName":"Attendance Check-in","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── PROMPT TEMPLATES ──────────────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000090',
    'Prompt Patterns — Student Queries',
    'PROMPT_TEMPLATE',
    'PENDING',
    'how many students in our college → count + offer students-list
how many students in CSE department → department-scoped count
search student named Rahul → POST /student/search {"firstName_like":"Rahul"}
show all students → GET /student/all or search with {}
open student list → templateRoute students-list
send mail to student → students-list + ask for name and message
create new student → POST /student/create
update student profile → PUT /student/update/{id}
my student profile → GET /student/me',
    '{"module":"STUDENT","agentName":"Campus Admin Agent","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000091',
    'Prompt Patterns — Academics & Departments',
    'PROMPT_TEMPLATE',
    'PENDING',
    'create department → department form
manage subjects in CSE → department-academics for CSE
how many departments → count + departments-list
import departments from excel → POST /department/import
schedule lecture this week → lecture-planner
generate subtasks for DBMS lecture → POST /lecture-plan/generate-subtasks
assign teacher to subject → department-academics
list classes in ECE department → GET /class/department/{departmentId}',
    '{"module":"ACADEMICS","agentName":"Academic Admin Agent","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000092',
    'Prompt Patterns — Calendar & Events',
    'PROMPT_TEMPLATE',
    'PENDING',
    'create event for annual day → POST /meeting-event/create
events this week → calendar range query + count
publish event → POST /meeting-event/{id}/publish
cancel meeting → POST /meeting-event/{id}/cancel
show calendar → GET /meeting-event/calendar
schedule meeting with principal Friday 3pm → meeting-event (not lecture-plan)',
    '{"module":"CALENDAR","agentName":"Events Agent","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000093',
    'Prompt Patterns — Fees Attendance Support',
    'PROMPT_TEMPLATE',
    'PENDING',
    'show overdue fees → GET /student-fees/institution/{id}/payable
pay my fees → student-fees/me + Razorpay order
record cash payment → POST /student-fees/{feeId}/record-payment
mark attendance → attendance check-in flow
create attendance session → POST /attendance/sessions
student attendance report last month → report/monthly
any student need help → support-list
open accounting dashboard → accounting-dashboard route
admission pending list → GET /student-enrollment/in-progress/{institutionId}',
    '{"module":"OPERATIONS","agentName":"Campus Operations Agent","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000094',
    'AI templateRoute Catalog',
    'PROMPT_TEMPLATE',
    'PENDING',
    'Campus Intellect UI templateRoute values for AI routing:

students-list — Students Directory (search, filter, manage profiles)
departments-list — All departments picker
department-academics — Single department subject/teacher management (needs department name)
lecture-planner — Weekly lecture scheduling form
support-list — Emergency support tickets
(event/meeting routes map to meeting-event module)

DynamicCampusQueryService resolves department name from user text (e.g. CSE, ECE).
Description style for users: "Opening <Screen>. <one sentence what to do next>." — never say templateRoute aloud.',
    '{"module":"AI","subtype":"TEMPLATE_ROUTES","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── ENUM REFERENCE MASTERDATA ───────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000095',
    'Master Data — Enums Reference',
    'MASTERDATA',
    'PENDING',
    'Campus Intellect enum values for agents:

InstitutionType: SCHOOL, COLLEGE, UNIVERSITY
InstitutionStatus: ACTIVE, INACTIVE
StudentStatus: ACTIVE, INACTIVE, SUSPENDED, GRADUATED
TeacherStatus: ACTIVE, INACTIVE
Gender: MALE, FEMALE, OTHER
BloodGroup: A_POSITIVE, A_NEGATIVE, B_POSITIVE, B_NEGATIVE, O_POSITIVE, O_NEGATIVE, AB_POSITIVE, AB_NEGATIVE
ClassType: (see ClassType enum)
Semester: (see Semester enum)
MeetingEventStatus: DRAFT, PUBLISHED, CANCELLED
DocumentStatus: PENDING, APPROVED, REJECTED, ISSUED
PaymentStatus: PENDING, PAID, OVERDUE, PARTIAL
FeeType: TUITION, HOSTEL, TRANSPORT, LIBRARY, EXAM, OTHER
RegistrationStatus: (enrollment pipeline states)
EntityType (comments): EVENT, NOTICE
RecentActivityType, ConfigType, AcademicType, EducationType, DocumentType — use API schema or DB.',
    '{"module":"MASTERDATA","subtype":"ENUMS","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── EXECUTION HISTORY SAMPLES ─────────────────────────────────────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000100',
    'Execution — Search All Students Success',
    'EXECUTION_HISTORY',
    'PENDING',
    'User Query: "Show me all students in our institute"

Tool Selected: Search Students
API: POST /campusIntellect/student/search?offset=0&limit=100
Body: {}
Headers: Authorization: Bearer <jwt>

Result: SUCCESS — 247 students returned
Sample response data[0]: { studentId: "STU-2024-001", firstName: "Anita", lastName: "Sharma", className: "CSE-A" }

AI Response: "There are 247 students in your institute. I can filter by name or department if you specify."',
    '{"module":"STUDENT","toolName":"Search Students","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000101',
    'Execution — Student Count by Department',
    'EXECUTION_HISTORY',
    'PENDING',
    'User Query: "How many students in CSE department?"

Tool Selected: Dynamic campus query (no external API)
Logic: resolve department name CSE → departmentId → count students

Result: SUCCESS — 89 students
API alternative: GET /student/institution/1/department/3

AI Response: "CSE department has 89 students. Would you like me to open the student list?"',
    '{"module":"STUDENT","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000102',
    'Execution — Open Lecture Planner',
    'EXECUTION_HISTORY',
    'PENDING',
    'User Query: "Schedule lectures for this week in CSE department"

Tool Selected: Lecture Planner (UI)
templateRoute: lecture-planner
API follow-up: POST /lecture-plan/create after form submit

Result: SUCCESS (navigation)
AI Response: "Opening Lecture Planner. Set class, subject, timing, and subtasks to publish the lecture plan."',
    '{"module":"LECTURE","templateRoute":"lecture-planner","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000103',
    'Execution — Campus Login Then API',
    'EXECUTION_HISTORY',
    'PENDING',
    'User Query: "Fetch my institution students"

Step 1: POST /auth/login { username, password } → token, institutionId=5
Step 2: GET /student/institution/5

Result: SUCCESS — list returned
AI Response: "Retrieved all students for your institution. Say a name to search or ask to open the student directory."',
    '{"module":"AUTH","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000039',
    'API — Teacher & Emergency Support & Content',
    'API_DOCUMENTATION',
    'PENDING',
    'Teacher:
  POST /teacher/create
  GET /teacher/institution/{institutionId}
  GET /teacher/available-for-department?departmentId=
  POST /teacher/search

Emergency Support:
  POST /emergency-support/create
  GET /emergency-support/institution/{institutionId}
  GET /emergency-support/student/{studentId}
  POST /emergency-support/{id}/status

Content Generation (AI):
  POST /content-generation/generate — AI-generated content for campus materials

Institution Config:
  POST /InstitutionConfig/create — per-institution feature flags and settings',
    '{"module":"MISC","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'c0000000-0000-4000-8000-000000000040',
    'Master Data — Teacher & InstitutionConfig',
    'MASTERDATA',
    'PENDING',
    'Teacher: employeeId unique per institution; links User for portal access; assigned to Department; may be HOD.
TeacherGroup: groups teachers for committees or project supervision.

InstitutionConfig: key-value or typed config (ConfigType enum) per institution — branding, feature toggles, academic year defaults.

AcademicYear entity: defines active academic session for class promotion and fee cycles.

StudentMarks, StudentBusinessUnit, TeacherBusinessUnit: extended records for marks and organizational units.',
    '{"module":"MASTERDATA","entity":"Teacher","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', metadata = EXCLUDED.metadata, updated_at = NOW();

-- ── Legacy calendar seeds (compatible with MAIP meeting agent) ────────────────
INSERT INTO knowledge_documents (id, title, document_type, status, raw_content, metadata, chunk_count)
VALUES (
    'a0000000-0000-4000-8000-000000000001',
    'Campus Calendar — Business Rules',
    'BUSINESS_RULE',
    'PENDING',
    'Default timezone: Asia/Kolkata. Business hours 09:00-18:00 Mon-Fri.
All meetings/events need title. Date YYYY-MM-DD. Time HH:mm 24-hour.
Campus Intellect meeting events use /meeting-event not external /meetings unless MAIP agent configured separately.',
    '{"module":"CALENDAR","source":"campus-intellect"}'::jsonb,
    0
) ON CONFLICT (id) DO UPDATE SET raw_content = EXCLUDED.raw_content, status = 'PENDING', updated_at = NOW();

-- ── Verification ──────────────────────────────────────────────────────────────
SELECT document_type, count(*) AS cnt
FROM knowledge_documents
WHERE metadata->>'source' = 'campus-intellect'
GROUP BY document_type
ORDER BY document_type;

SELECT id, title, document_type, status
FROM knowledge_documents
WHERE id::text LIKE 'c0000000%' OR id::text LIKE 'a0000000%'
ORDER BY id;
