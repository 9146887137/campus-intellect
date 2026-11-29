-- =============================================================================
--  CAMPUS-MANAGEMENT - local demo data for one teacher's term
--
--  FOR A DEVELOPER MACHINE. Not part of the product, not run on deployment.
--
--  The teacher's performance page draws five things from five different parts
--  of the schema - the published timetable, the offerings, the registrations,
--  the examination marks and the student feedback. A fresh database has none of
--  them, so every chart on that page is an empty state and nobody can tell a
--  working chart from a broken one.
--
--  This builds one believable term for the Artificial Intelligence department
--  of the demo institute so those charts have something real to draw: an
--  academic year, a term, a programme, three courses, a section, a batch of
--  students, a published timetable, one examination with marks, attendance
--  registers and student feedback.
--
--  It writes nothing a real institution would not have, and it invents nothing
--  the application itself would not write - every row goes through the same
--  columns the services use.
--
--  Re-runnable: everything is keyed on codes that start DEMO- and is deleted
--  first, so a second run replaces rather than duplicates.
--
--  To remove it, run the DELETE block at the top on its own.
--
--  Usage:
--    mysql -uroot -p CAMPUS-MANAGEMENT < campus-management-seed-local-teaching-demo.sql
-- =============================================================================

SET @customer := 21;
SET @institution := (SELECT ID FROM INSTITUTION WHERE CUSTOMER_ID = @customer LIMIT 1);
SET @department := (SELECT ID FROM DEPARTMENT
                    WHERE CUSTOMER_ID = @customer AND NAME = 'Artificial Intelligence' LIMIT 1);
SET @staff := (SELECT ID FROM STAFF WHERE CUSTOMER_ID = @customer ORDER BY ID LIMIT 1);
SET @staffTwo := (SELECT ID FROM STAFF WHERE CUSTOMER_ID = @customer ORDER BY ID DESC LIMIT 1);

-- ---------------------------------------------------------------------------
--  Clear anything an earlier run left
-- ---------------------------------------------------------------------------
DELETE f FROM OFFERING_FEEDBACK f
  JOIN COURSE_OFFERING o ON o.ID = f.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE m FROM EXAM_MARK m
  JOIN EXAM_COURSE ec ON ec.ID = m.EXAM_COURSE_ID
  JOIN COURSE_OFFERING o ON o.ID = ec.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE er FROM EXAM_REGISTRATION er
  JOIN EXAM e ON e.ID = er.EXAM_ID WHERE e.CODE LIKE 'DEMO-%';

DELETE ec FROM EXAM_COURSE ec JOIN EXAM e ON e.ID = ec.EXAM_ID WHERE e.CODE LIKE 'DEMO-%';
DELETE FROM EXAM WHERE CODE LIKE 'DEMO-%';

DELETE cr FROM COURSE_RESULT cr
  JOIN COURSE c ON c.ID = cr.COURSE_ID WHERE c.CODE LIKE 'DEMO-%';

DELETE a FROM ATTENDANCE_SUMMARY a
  JOIN COURSE_OFFERING o ON o.ID = a.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE r FROM ATTENDANCE_RECORD r
  JOIN ATTENDANCE_SESSION s ON s.ID = r.SESSION_ID
  JOIN COURSE_OFFERING o ON o.ID = s.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE s FROM ATTENDANCE_SESSION s
  JOIN COURSE_OFFERING o ON o.ID = s.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE sl FROM TIMETABLE_SLOT sl
  JOIN TIMETABLE t ON t.ID = sl.TIMETABLE_ID
  JOIN SECTION sec ON sec.ID = t.SECTION_ID WHERE sec.CODE LIKE 'DM%';
DELETE t FROM TIMETABLE t JOIN SECTION sec ON sec.ID = t.SECTION_ID WHERE sec.CODE LIKE 'DM%';

DELETE r FROM STUDENT_COURSE_REGISTRATION r
  JOIN COURSE_OFFERING o ON o.ID = r.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE te FROM STUDENT_TERM_ENROLLMENT te
  JOIN TERM t ON t.ID = te.TERM_ID WHERE t.CODE LIKE 'DEMO-%';

DELETE ot FROM OFFERING_TEACHER ot
  JOIN COURSE_OFFERING o ON o.ID = ot.OFFERING_ID
  JOIN COURSE c ON c.ID = o.COURSE_ID
 WHERE c.CODE LIKE 'DEMO-%';

DELETE o FROM COURSE_OFFERING o JOIN COURSE c ON c.ID = o.COURSE_ID WHERE c.CODE LIKE 'DEMO-%';
DELETE FROM STUDENT WHERE ADMISSION_NUMBER LIKE 'DEMO-%';
DELETE FROM SECTION WHERE CODE LIKE 'DM%' AND CUSTOMER_ID = @customer;
DELETE FROM BATCH WHERE CODE LIKE 'DEMO-%' AND CUSTOMER_ID = @customer;
DELETE FROM COURSE WHERE CODE LIKE 'DEMO-%' AND CUSTOMER_ID = @customer;
DELETE FROM PROGRAM WHERE CODE LIKE 'DEMO-%' AND CUSTOMER_ID = @customer;
DELETE FROM TERM WHERE CODE LIKE 'DEMO-%' AND CUSTOMER_ID = @customer;
DELETE FROM ACADEMIC_YEAR WHERE CODE LIKE 'DEMO-%' AND CUSTOMER_ID = @customer;
DELETE FROM PERIOD_DEFINITION WHERE CODE LIKE 'DP%' AND CUSTOMER_ID = @customer;

-- ---------------------------------------------------------------------------
--  The calendar
-- ---------------------------------------------------------------------------
INSERT INTO ACADEMIC_YEAR (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, CODE, NAME,
                           START_DATE, END_DATE, STATUS, CREATED_TIME, MODIFIED_TIME)
VALUES ('demoyear0000000000000001', @customer, @institution, 'DEMO-2026', '2026-27',
        '2026-06-01', '2027-05-31', 'ACTIVE', NOW(6), NOW(6));
SET @year := LAST_INSERT_ID();

INSERT INTO TERM (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, ACADEMIC_YEAR_ID, CODE, NAME,
                  SEQUENCE_NO, START_DATE, END_DATE, STATUS, IS_CURRENT,
                  CREATED_TIME, MODIFIED_TIME)
VALUES ('demoterm0000000000000001', @customer, @institution, @year, 'DEMO-SEM1', 'Semester 1',
        1, '2026-06-15', '2026-11-30', 'ACTIVE', 1, NOW(6), NOW(6));
SET @term := LAST_INSERT_ID();

-- Six forty-five minute periods, so the weekly chart is drawn in the
-- institution's own hours rather than in assumed ones.
-- DURATION_MINUTES is generated from the two times, so it is not written here.
INSERT INTO PERIOD_DEFINITION (CUSTOMER_ID, INSTITUTION_ID, CODE, NAME, SEQUENCE_NO,
                               START_TIME, END_TIME, IS_BREAK, STATUS,
                               CREATED_TIME, MODIFIED_TIME)
VALUES (@customer, @institution, 'DP1', 'Period 1', 1, '09:00:00', '09:45:00', 0, 'ACTIVE', NOW(6), NOW(6)),
       (@customer, @institution, 'DP2', 'Period 2', 2, '09:45:00', '10:30:00', 0, 'ACTIVE', NOW(6), NOW(6)),
       (@customer, @institution, 'DP3', 'Period 3', 3, '10:45:00', '11:30:00', 0, 'ACTIVE', NOW(6), NOW(6)),
       (@customer, @institution, 'DP4', 'Period 4', 4, '11:30:00', '12:15:00', 0, 'ACTIVE', NOW(6), NOW(6));

SET @p1 := (SELECT ID FROM PERIOD_DEFINITION WHERE CUSTOMER_ID = @customer AND CODE = 'DP1');
SET @p2 := (SELECT ID FROM PERIOD_DEFINITION WHERE CUSTOMER_ID = @customer AND CODE = 'DP2');
SET @p3 := (SELECT ID FROM PERIOD_DEFINITION WHERE CUSTOMER_ID = @customer AND CODE = 'DP3');
SET @p4 := (SELECT ID FROM PERIOD_DEFINITION WHERE CUSTOMER_ID = @customer AND CODE = 'DP4');

-- ---------------------------------------------------------------------------
--  What is taught
-- ---------------------------------------------------------------------------
INSERT INTO PROGRAM (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, DEPARTMENT_ID, CODE, NAME,
                     LEVEL, DURATION_YEARS, STATUS, CREATED_TIME, MODIFIED_TIME)
VALUES ('demoprog0000000000000001', @customer, @institution, @department, 'DEMO-BTAI',
        'B.Tech Artificial Intelligence', 'UNDERGRADUATE', 4.0, 'ACTIVE', NOW(6), NOW(6));
SET @program := LAST_INSERT_ID();

INSERT INTO COURSE (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, DEPARTMENT_ID, CODE, TITLE,
                    COURSE_TYPE, CREDITS, THEORY_HOURS, TUTORIAL_HOURS, PRACTICAL_HOURS,
                    INTERNAL_MAX_MARKS, EXTERNAL_MAX_MARKS, STATUS, CREATED_TIME, MODIFIED_TIME)
VALUES ('democrs10000000000000001', @customer, @institution, @department, 'DEMO-ML201',
        'Machine Learning', 'CORE', 4, 3, 1, 2, 40, 60, 'ACTIVE', NOW(6), NOW(6)),
       ('democrs20000000000000002', @customer, @institution, @department, 'DEMO-DL301',
        'Deep Learning', 'CORE', 4, 3, 0, 2, 40, 60, 'ACTIVE', NOW(6), NOW(6)),
       ('democrs30000000000000003', @customer, @institution, @department, 'DEMO-NLP32',
        'Natural Language Processing', 'ELECTIVE', 3, 2, 0, 2, 40, 60, 'ACTIVE', NOW(6), NOW(6));

SET @ml := (SELECT ID FROM COURSE WHERE CUSTOMER_ID = @customer AND CODE = 'DEMO-ML201');
SET @dl := (SELECT ID FROM COURSE WHERE CUSTOMER_ID = @customer AND CODE = 'DEMO-DL301');
SET @nlp := (SELECT ID FROM COURSE WHERE CUSTOMER_ID = @customer AND CODE = 'DEMO-NLP32');

-- ---------------------------------------------------------------------------
--  Who is taught
-- ---------------------------------------------------------------------------
INSERT INTO BATCH (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, PROGRAM_ID, ADMISSION_YEAR_ID,
                   CODE, NAME, EXPECTED_GRADUATION_YEAR, INTAKE_CAPACITY, STATUS,
                   CREATED_TIME, MODIFIED_TIME)
VALUES ('demobatc0000000000000001', @customer, @institution, @program, @year, 'DEMO-B26',
        'AI 2026 intake', 2030, 60, 'ACTIVE', NOW(6), NOW(6));
SET @batch := LAST_INSERT_ID();

INSERT INTO SECTION (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, PROGRAM_ID, BATCH_ID,
                     ACADEMIC_YEAR_ID, YEAR_OF_STUDY, CODE, NAME, MAX_STRENGTH,
                     CURRENT_STRENGTH, STATUS, CREATED_TIME, MODIFIED_TIME)
VALUES ('demosect0000000000000001', @customer, @institution, @program, @batch,
        @year, 2, 'DMA', 'AI Year 2 - A', 60, 12, 'ACTIVE', NOW(6), NOW(6));
SET @section := LAST_INSERT_ID();

-- Twelve students. Enough for a pass rate and a feedback spread to mean
-- something, few enough to read in the database by hand.
INSERT INTO STUDENT (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, PROGRAM_ID, BATCH_ID,
                     ADMISSION_NUMBER, ADMISSION_DATE, STATUS, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demostu', LPAD(n, 19, '0')), @customer, @institution, @program, @batch,
       CONCAT('DEMO-S', LPAD(n, 3, '0')), '2026-06-10', 'ACTIVE', NOW(6), NOW(6)
  FROM (SELECT 1 n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6
        UNION SELECT 7 UNION SELECT 8 UNION SELECT 9 UNION SELECT 10 UNION SELECT 11
        UNION SELECT 12) numbers;

-- ---------------------------------------------------------------------------
--  The offerings, and who teaches them
-- ---------------------------------------------------------------------------
INSERT INTO COURSE_OFFERING (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, TERM_ID, COURSE_ID,
                             SECTION_ID, PROGRAM_ID, DELIVERY_MODE, PLANNED_SESSIONS,
                             CONDUCTED_SESSIONS, INTERNAL_MAX_MARKS, EXTERNAL_MAX_MARKS,
                             SYLLABUS_COMPLETION_PERCENTAGE, STATUS, CREATED_TIME, MODIFIED_TIME)
VALUES ('demooff10000000000000001', @customer, @institution, @term, @ml, @section, @program,
        'OFFLINE', 60, 44, 40, 60, 72.50, 'RUNNING', NOW(6), NOW(6)),
       ('demooff20000000000000002', @customer, @institution, @term, @dl, @section, @program,
        'HYBRID', 50, 31, 40, 60, 61.00, 'RUNNING', NOW(6), NOW(6)),
       ('demooff30000000000000003', @customer, @institution, @term, @nlp, @section, @program,
        'OFFLINE', 40, 22, 40, 60, 55.00, 'RUNNING', NOW(6), NOW(6));

SET @offML := (SELECT ID FROM COURSE_OFFERING WHERE PUBLIC_ID = 'demooff10000000000000001');
SET @offDL := (SELECT ID FROM COURSE_OFFERING WHERE PUBLIC_ID = 'demooff20000000000000002');
SET @offNLP := (SELECT ID FROM COURSE_OFFERING WHERE PUBLIC_ID = 'demooff30000000000000003');

-- The first teacher takes two of them; the second takes one, so the two pages
-- do not look alike.
INSERT INTO OFFERING_TEACHER (CUSTOMER_ID, OFFERING_ID, STAFF_ID, TEACHING_ROLE,
                              WEEKLY_HOURS, VALID_FROM, CREATED_TIME, MODIFIED_TIME)
VALUES (@customer, @offML, @staff, 'PRIMARY', 6, '2026-06-15', NOW(6), NOW(6)),
       (@customer, @offDL, @staff, 'PRIMARY', 5, '2026-06-15', NOW(6), NOW(6)),
       (@customer, @offNLP, @staffTwo, 'PRIMARY', 4, '2026-06-15', NOW(6), NOW(6));

-- ---------------------------------------------------------------------------
--  Enrolment and registration
-- ---------------------------------------------------------------------------
INSERT INTO STUDENT_TERM_ENROLLMENT (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, STUDENT_ID,
                                     TERM_ID, ACADEMIC_YEAR_ID, PROGRAM_ID, SECTION_ID,
                                     YEAR_OF_STUDY, STATUS, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demoenr', LPAD(s.ID, 19, '0')), @customer, @institution, s.ID,
       @term, @year, @program, @section, 2, 'ENROLLED', NOW(6), NOW(6)
  FROM STUDENT s
 WHERE s.CUSTOMER_ID = @customer AND s.ADMISSION_NUMBER LIKE 'DEMO-%';

INSERT INTO STUDENT_COURSE_REGISTRATION (PUBLIC_ID, CUSTOMER_ID, ENROLLMENT_ID, OFFERING_ID,
                                         STUDENT_ID, REGISTRATION_TYPE, ATTEMPT_NO, CREDITS,
                                         STATUS, IS_ATTENDANCE_ELIGIBLE, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demoreg', LPAD(e.ID, 12, '0'), LPAD(o.ID, 7, '0')), @customer, e.ID, o.ID,
       e.STUDENT_ID, 'REGULAR', 1, 4, 'REGISTERED', 1, NOW(6), NOW(6)
  FROM STUDENT_TERM_ENROLLMENT e
  JOIN COURSE_OFFERING o ON o.TERM_ID = e.TERM_ID
 WHERE e.TERM_ID = @term AND o.PUBLIC_ID LIKE 'demooff%';

-- ---------------------------------------------------------------------------
--  The published timetable: four days, six periods of class
-- ---------------------------------------------------------------------------
INSERT INTO TIMETABLE (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, TERM_ID, SECTION_ID,
                       VERSION_NO, EFFECTIVE_FROM, STATUS, PUBLISHED_AT, CREATED_TIME, MODIFIED_TIME)
VALUES ('demotime0000000000000001', @customer, @institution, @term, @section,
        1, '2026-06-15', 'PUBLISHED', NOW(6), NOW(6), NOW(6));
SET @timetable := LAST_INSERT_ID();

-- 1 = Monday .. 7 = Sunday, as the column records it.
INSERT INTO TIMETABLE_SLOT (CUSTOMER_ID, TIMETABLE_ID, TERM_ID, IS_PUBLISHED, DAY_OF_WEEK,
                            PERIOD_ID, SLOT_TYPE, OFFERING_ID, STAFF_ID, DURATION_PERIODS,
                            CREATED_TIME, MODIFIED_TIME)
VALUES (@customer, @timetable, @term, 1, 1, @p1, 'LECTURE', @offML,  @staff, 1, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 1, @p2, 'LECTURE', @offDL,  @staff, 1, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 2, @p1, 'LECTURE', @offML,  @staff, 1, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 2, @p3, 'LAB',     @offML,  @staff, 2, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 3, @p2, 'LECTURE', @offDL,  @staff, 1, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 4, @p1, 'LECTURE', @offML,  @staff, 1, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 4, @p4, 'LAB',     @offDL,  @staff, 2, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 5, @p2, 'LECTURE', @offNLP, @staffTwo, 1, NOW(6), NOW(6)),
       (@customer, @timetable, @term, 1, 3, @p4, 'LECTURE', @offNLP, @staffTwo, 1, NOW(6), NOW(6));

-- ---------------------------------------------------------------------------
--  One examination, with marks
-- ---------------------------------------------------------------------------
INSERT INTO EXAM (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, TERM_ID, CODE, NAME, EXAM_TYPE,
                  EXAM_CATEGORY, STARTS_ON, ENDS_ON, STATUS, CREATED_TIME, MODIFIED_TIME)
VALUES ('demoexam0000000000000001', @customer, @institution, @term, 'DEMO-MID1',
        'Mid-semester 1', 'MIDTERM', 'INTERNAL', '2026-09-07', '2026-09-11',
        'RESULT_PUBLISHED', NOW(6), NOW(6));
SET @exam := LAST_INSERT_ID();

INSERT INTO EXAM_COURSE (PUBLIC_ID, CUSTOMER_ID, EXAM_ID, OFFERING_ID, EXAM_DATE, START_TIME,
                         END_TIME, MAX_MARKS, PASSING_MARKS, MARKS_ENTRY_STATUS,
                         CREATED_TIME, MODIFIED_TIME)
VALUES ('demoexc10000000000000001', @customer, @exam, @offML, '2026-09-07', '10:00:00',
        '11:30:00', 40.00, 16.00, 'LOCKED', NOW(6), NOW(6)),
       ('demoexc20000000000000002', @customer, @exam, @offDL, '2026-09-09', '10:00:00',
        '11:30:00', 40.00, 16.00, 'LOCKED', NOW(6), NOW(6)),
       ('demoexc30000000000000003', @customer, @exam, @offNLP, '2026-09-11', '10:00:00',
        '11:30:00', 40.00, 16.00, 'LOCKED', NOW(6), NOW(6));

SET @ecML := (SELECT ID FROM EXAM_COURSE WHERE PUBLIC_ID = 'demoexc10000000000000001');
SET @ecDL := (SELECT ID FROM EXAM_COURSE WHERE PUBLIC_ID = 'demoexc20000000000000002');
SET @ecNLP := (SELECT ID FROM EXAM_COURSE WHERE PUBLIC_ID = 'demoexc30000000000000003');

INSERT INTO EXAM_REGISTRATION (CUSTOMER_ID, EXAM_ID, STUDENT_ID, ENROLLMENT_ID, STATUS,
                               CREATED_TIME, MODIFIED_TIME)
SELECT @customer, @exam, e.STUDENT_ID, e.ID, 'REGISTERED', NOW(6), NOW(6)
  FROM STUDENT_TERM_ENROLLMENT e WHERE e.TERM_ID = @term;

-- Marks that differ by course, so the outcomes chart has something to compare:
-- Machine Learning goes well, Deep Learning is harder, and a couple of students
-- fail each - which is what a real mid-semester looks like.
-- EFFECTIVE_MARKS and PERCENTAGE are generated by the schema from the marks, so
-- they are not written here. IS_PASS is not: it is the examiner's decision
-- against the paper's passing mark, which for these papers is 16 of 40.
-- REGISTRATION_ID is the student's registration on that offering, not their
-- registration for the examination: that is what the foreign key points at.
INSERT INTO EXAM_MARK (CUSTOMER_ID, EXAM_COURSE_ID, REGISTRATION_ID, STUDENT_ID, MAX_MARKS,
                       MARKS_OBTAINED, IS_PASS, ATTENDANCE_FLAG, CREATED_TIME, MODIFIED_TIME)
SELECT @customer, @ecML, ranked.ID, ranked.STUDENT_ID, 40.00, marks.m,
       IF(marks.m >= 16, 1, 0), 'PRESENT', NOW(6), NOW(6)
  FROM (SELECT ROW_NUMBER() OVER (ORDER BY ID) rn, ID, STUDENT_ID
          FROM STUDENT_COURSE_REGISTRATION
         WHERE CUSTOMER_ID = @customer AND OFFERING_ID = @offML) ranked
  JOIN (SELECT 1 rn, 34 m UNION SELECT 2, 31 UNION SELECT 3, 28 UNION SELECT 4, 37 UNION SELECT 5, 22 UNION SELECT 6, 14 UNION SELECT 7, 30 UNION SELECT 8, 26 UNION SELECT 9, 33 UNION SELECT 10, 19 UNION SELECT 11, 12 UNION SELECT 12, 29) marks ON marks.rn = ranked.rn;

INSERT INTO EXAM_MARK (CUSTOMER_ID, EXAM_COURSE_ID, REGISTRATION_ID, STUDENT_ID, MAX_MARKS,
                       MARKS_OBTAINED, IS_PASS, ATTENDANCE_FLAG, CREATED_TIME, MODIFIED_TIME)
SELECT @customer, @ecDL, ranked.ID, ranked.STUDENT_ID, 40.00, marks.m,
       IF(marks.m >= 16, 1, 0), 'PRESENT', NOW(6), NOW(6)
  FROM (SELECT ROW_NUMBER() OVER (ORDER BY ID) rn, ID, STUDENT_ID
          FROM STUDENT_COURSE_REGISTRATION
         WHERE CUSTOMER_ID = @customer AND OFFERING_ID = @offDL) ranked
  JOIN (SELECT 1 rn, 27 m UNION SELECT 2, 21 UNION SELECT 3, 18 UNION SELECT 4, 30 UNION SELECT 5, 15 UNION SELECT 6, 11 UNION SELECT 7, 24 UNION SELECT 8, 17 UNION SELECT 9, 28 UNION SELECT 10, 13 UNION SELECT 11, 20 UNION SELECT 12, 23) marks ON marks.rn = ranked.rn;

INSERT INTO EXAM_MARK (CUSTOMER_ID, EXAM_COURSE_ID, REGISTRATION_ID, STUDENT_ID, MAX_MARKS,
                       MARKS_OBTAINED, IS_PASS, ATTENDANCE_FLAG, CREATED_TIME, MODIFIED_TIME)
SELECT @customer, @ecNLP, ranked.ID, ranked.STUDENT_ID, 40.00, marks.m,
       IF(marks.m >= 16, 1, 0), 'PRESENT', NOW(6), NOW(6)
  FROM (SELECT ROW_NUMBER() OVER (ORDER BY ID) rn, ID, STUDENT_ID
          FROM STUDENT_COURSE_REGISTRATION
         WHERE CUSTOMER_ID = @customer AND OFFERING_ID = @offNLP) ranked
  JOIN (SELECT 1 rn, 31 m UNION SELECT 2, 29 UNION SELECT 3, 25 UNION SELECT 4, 33 UNION SELECT 5, 26 UNION SELECT 6, 20 UNION SELECT 7, 35 UNION SELECT 8, 22 UNION SELECT 9, 30 UNION SELECT 10, 24 UNION SELECT 11, 18 UNION SELECT 12, 27) marks ON marks.rn = ranked.rn;

-- ---------------------------------------------------------------------------
--  Attendance registers taken by the teacher
--
--  A register every week for the last twenty-four, on two of the three
--  courses. The department's attendance chart is drawn by month, so a
--  fortnight of classes would be one point on a six-month line and nobody
--  could tell a trend from a gap.
-- ---------------------------------------------------------------------------
INSERT INTO ATTENDANCE_SESSION (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, SESSION_SCOPE,
                                OFFERING_ID, SECTION_ID, SESSION_DATE, STARTS_AT, ENDS_AT,
                                CAPTURE_MODE, TAKEN_BY_STAFF_ID, EXPECTED_COUNT, PRESENT_COUNT,
                                STATUS, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demosess', course.tag, LPAD(w.n, 16, '0')), @customer, @institution, 'COURSE',
       course.offering, @section, DATE_SUB(CURDATE(), INTERVAL w.n WEEK),
       TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL w.n WEEK), course.at),
       TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL w.n WEEK), course.until),
       'MANUAL', course.taken_by, 12, 12, 'LOCKED', NOW(6), NOW(6)
  FROM (SELECT (tens.t * 4 + units.u) AS n
          FROM (SELECT 0 t UNION SELECT 1 UNION SELECT 2
                UNION SELECT 3 UNION SELECT 4 UNION SELECT 5) tens
          JOIN (SELECT 0 u UNION SELECT 1 UNION SELECT 2 UNION SELECT 3) units) w
  JOIN (SELECT 'a' tag, @offML offering, '09:00:00' at, '09:45:00' until, @staff taken_by
        UNION ALL
        SELECT 'b', @offDL, '11:00:00', '11:45:00', @staff) course;

-- Who was in the room. The pattern is deterministic rather than random, so
-- two runs of this file produce the same figures and a chart that changed
-- means the code changed.
INSERT INTO ATTENDANCE_RECORD (CUSTOMER_ID, SESSION_ID, STUDENT_ID, REGISTRATION_ID,
                               ATTENDANCE_STATUS, MARKED_VIA, MARKED_AT,
                               CREATED_TIME, MODIFIED_TIME)
SELECT @customer, s.ID, reg.STUDENT_ID, reg.ID,
       CASE
         /* Two students who are in trouble: short of the threshold, which is
            what the department's "below threshold" figure is counting. */
         WHEN reg.rn >= 11 AND (DAYOFYEAR(s.SESSION_DATE) % 3) <> 0 THEN 'ABSENT'
         WHEN ((reg.rn + WEEK(s.SESSION_DATE)) % 9) = 0 THEN 'ABSENT'
         WHEN ((reg.rn + WEEK(s.SESSION_DATE)) % 11) = 0 THEN 'LATE'
         ELSE 'PRESENT'
       END,
       'MANUAL', TIMESTAMP(s.SESSION_DATE, '09:05:00'), NOW(6), NOW(6)
  FROM ATTENDANCE_SESSION s
  JOIN (SELECT ROW_NUMBER() OVER (PARTITION BY OFFERING_ID ORDER BY ID) rn,
               ID, STUDENT_ID, OFFERING_ID
          FROM STUDENT_COURSE_REGISTRATION
         WHERE CUSTOMER_ID = @customer) reg ON reg.OFFERING_ID = s.OFFERING_ID
 WHERE s.PUBLIC_ID LIKE 'demosess%';

-- The register's own counts, from the register.
UPDATE ATTENDANCE_SESSION s
   SET s.PRESENT_COUNT = (SELECT COUNT(*) FROM ATTENDANCE_RECORD r
                           WHERE r.SESSION_ID = s.ID
                             AND r.ATTENDANCE_STATUS IN ('PRESENT', 'LATE')),
       s.EXPECTED_COUNT = (SELECT COUNT(*) FROM ATTENDANCE_RECORD r WHERE r.SESSION_ID = s.ID)
 WHERE s.PUBLIC_ID LIKE 'demosess%';

-- What the institution keeps per student per course, which is what the
-- shortfall figure is read from. The percentage is generated by the schema.
INSERT INTO ATTENDANCE_SUMMARY (CUSTOMER_ID, INSTITUTION_ID, STUDENT_ID, TERM_ID, OFFERING_ID,
                                SESSIONS_HELD, SESSIONS_PRESENT, SESSIONS_LATE, SESSIONS_EXCUSED,
                                IS_BELOW_THRESHOLD, CREATED_TIME, MODIFIED_TIME)
SELECT @customer, @institution, r.STUDENT_ID, @term, s.OFFERING_ID,
       COUNT(*),
       SUM(r.ATTENDANCE_STATUS = 'PRESENT'),
       SUM(r.ATTENDANCE_STATUS = 'LATE'),
       SUM(r.ATTENDANCE_STATUS = 'EXCUSED'),
       /* The institution's rule: three quarters of the classes held. */
       SUM(r.ATTENDANCE_STATUS IN ('PRESENT', 'LATE')) < (COUNT(*) * 0.75),
       NOW(6), NOW(6)
  FROM ATTENDANCE_RECORD r
  JOIN ATTENDANCE_SESSION s ON s.ID = r.SESSION_ID
 WHERE s.PUBLIC_ID LIKE 'demosess%'
 GROUP BY r.STUDENT_ID, s.OFFERING_ID;

-- ---------------------------------------------------------------------------
--  What the students thought
-- ---------------------------------------------------------------------------
INSERT INTO OFFERING_FEEDBACK (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, OFFERING_ID, STAFF_ID,
                               STUDENT_ID, TEACHING_SCORE, CLARITY_SCORE, ENGAGEMENT_SCORE,
                               FAIRNESS_SCORE, AVAILABILITY_SCORE, OVERALL_SCORE, COMMENTS,
                               SUBMITTED_AT, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demofb1', LPAD(s.ID, 19, '0')), @customer, @institution, @offML, @staff, s.ID,
       f.teaching, f.clarity, f.engagement, f.fairness, f.availability,
       ROUND((f.teaching + f.clarity + f.engagement + f.fairness + f.availability) / 5, 2),
       NULL, NOW(6), NOW(6), NOW(6)
  FROM (SELECT ROW_NUMBER() OVER (ORDER BY ID) rn, ID FROM STUDENT
         WHERE CUSTOMER_ID = @customer AND ADMISSION_NUMBER LIKE 'DEMO-%') s
  JOIN (SELECT 1 rn, 5 teaching, 5 clarity, 4 engagement, 5 fairness, 4 availability
        UNION SELECT 2, 4, 4, 4, 5, 3
        UNION SELECT 3, 5, 4, 5, 4, 4
        UNION SELECT 4, 4, 3, 4, 4, 4
        UNION SELECT 5, 5, 5, 5, 5, 5
        UNION SELECT 6, 3, 3, 3, 4, 2
        UNION SELECT 7, 4, 4, 5, 4, 4
        UNION SELECT 8, 5, 4, 4, 5, 5
        UNION SELECT 9, 4, 5, 4, 4, 3
        UNION SELECT 10, 2, 3, 2, 3, 2) f ON f.rn = s.rn;

INSERT INTO OFFERING_FEEDBACK (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, OFFERING_ID, STAFF_ID,
                               STUDENT_ID, TEACHING_SCORE, CLARITY_SCORE, ENGAGEMENT_SCORE,
                               FAIRNESS_SCORE, AVAILABILITY_SCORE, OVERALL_SCORE, COMMENTS,
                               SUBMITTED_AT, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demofb2', LPAD(s.ID, 19, '0')), @customer, @institution, @offDL, @staff, s.ID,
       f.teaching, f.clarity, f.engagement, f.fairness, f.availability,
       ROUND((f.teaching + f.clarity + f.engagement + f.fairness + f.availability) / 5, 2),
       NULL, NOW(6), NOW(6), NOW(6)
  FROM (SELECT ROW_NUMBER() OVER (ORDER BY ID) rn, ID FROM STUDENT
         WHERE CUSTOMER_ID = @customer AND ADMISSION_NUMBER LIKE 'DEMO-%') s
  JOIN (SELECT 1 rn, 4 teaching, 3 clarity, 4 engagement, 4 fairness, 3 availability
        UNION SELECT 2, 4, 4, 3, 4, 4
        UNION SELECT 3, 3, 3, 4, 4, 3
        UNION SELECT 4, 5, 4, 4, 5, 4
        UNION SELECT 5, 4, 3, 3, 4, 3
        UNION SELECT 6, 3, 2, 3, 3, 3) f ON f.rn = s.rn;

-- The second teacher's own course, so both profiles have something to show.
INSERT INTO OFFERING_FEEDBACK (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, OFFERING_ID, STAFF_ID,
                               STUDENT_ID, TEACHING_SCORE, CLARITY_SCORE, ENGAGEMENT_SCORE,
                               FAIRNESS_SCORE, AVAILABILITY_SCORE, OVERALL_SCORE, COMMENTS,
                               SUBMITTED_AT, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demofb3', LPAD(s.ID, 19, '0')), @customer, @institution, @offNLP, @staffTwo, s.ID,
       f.teaching, f.clarity, f.engagement, f.fairness, f.availability,
       ROUND((f.teaching + f.clarity + f.engagement + f.fairness + f.availability) / 5, 2),
       NULL, NOW(6), NOW(6), NOW(6)
  FROM (SELECT ROW_NUMBER() OVER (ORDER BY ID) rn, ID FROM STUDENT
         WHERE CUSTOMER_ID = @customer AND ADMISSION_NUMBER LIKE 'DEMO-%') s
  JOIN (SELECT 1 rn, 5 teaching, 5 clarity, 5 engagement, 4 fairness, 5 availability
        UNION SELECT 2, 4, 5, 4, 5, 4
        UNION SELECT 3, 5, 4, 5, 5, 4
        UNION SELECT 4, 4, 4, 4, 4, 5
        UNION SELECT 5, 5, 5, 4, 5, 5
        UNION SELECT 6, 3, 4, 3, 4, 3
        UNION SELECT 7, 4, 4, 5, 4, 4
        UNION SELECT 8, 5, 5, 5, 5, 4) f ON f.rn = s.rn;

-- ---------------------------------------------------------------------------
--  Published results
--
--  The department dashboard reads COURSE_RESULT, not the examination marks:
--  a mark is one paper, a result is the course. These are built from the
--  marks above so the two agree - the mid-semester paper is the internal
--  component, and an end-semester component is added to it out of sixty.
--
--  PERCENTAGE is generated by the schema from the totals and is not written.
-- ---------------------------------------------------------------------------
INSERT INTO COURSE_RESULT (PUBLIC_ID, CUSTOMER_ID, REGISTRATION_ID, STUDENT_ID, TERM_ID,
                           COURSE_ID, ATTEMPT_NO, INTERNAL_MARKS, INTERNAL_MAX,
                           EXTERNAL_MARKS, EXTERNAL_MAX, TOTAL_MARKS, TOTAL_MAX,
                           GRADE_CODE, GRADE_POINT, CREDITS, CREDITS_EARNED,
                           RESULT_STATUS, PUBLISHED_AT, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('democr', LPAD(scored.registration, 20, '0')), @customer, scored.registration,
       scored.student, @term, scored.course, 1,
       scored.paper, 40.00, scored.finals, 60.00,
       scored.paper + scored.finals, 100.00,
       CASE
         WHEN scored.paper + scored.finals >= 85 THEN 'A+'
         WHEN scored.paper + scored.finals >= 75 THEN 'A'
         WHEN scored.paper + scored.finals >= 65 THEN 'B'
         WHEN scored.paper + scored.finals >= 55 THEN 'C'
         WHEN scored.paper + scored.finals >= 40 THEN 'D'
         ELSE 'F'
       END,
       CASE
         WHEN scored.paper + scored.finals >= 85 THEN 10.0
         WHEN scored.paper + scored.finals >= 75 THEN 9.0
         WHEN scored.paper + scored.finals >= 65 THEN 8.0
         WHEN scored.paper + scored.finals >= 55 THEN 7.0
         WHEN scored.paper + scored.finals >= 40 THEN 6.0
         ELSE 0.0
       END,
       scored.credits,
       IF(scored.paper + scored.finals >= 40, scored.credits, 0.0),
       IF(scored.paper + scored.finals >= 40, 'PASS', 'FAIL'),
       TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 21 DAY), '17:00:00'), NOW(6), NOW(6)
  FROM (SELECT r.ID AS registration, r.STUDENT_ID AS student, o.COURSE_ID AS course,
               COALESCE(c.CREDITS, 4.0) AS credits,
               m.MARKS_OBTAINED AS paper,
               /* The end-semester paper, out of sixty. Built from the same
                  student's mid-semester mark so a weak student stays weak,
                  with a little movement either way. */
               LEAST(60.00, GREATEST(12.00,
                     ROUND(m.MARKS_OBTAINED * 1.4 + (CAST(r.ID % 7 AS SIGNED) - 3), 2))) AS finals
          FROM EXAM_MARK m
          JOIN STUDENT_COURSE_REGISTRATION r ON r.ID = m.REGISTRATION_ID
          JOIN COURSE_OFFERING o ON o.ID = r.OFFERING_ID
          JOIN COURSE c ON c.ID = o.COURSE_ID
         WHERE m.CUSTOMER_ID = @customer AND c.CODE LIKE 'DEMO-%') scored;

SELECT 'teaching demo seeded' AS result,
       (SELECT COUNT(*) FROM COURSE_OFFERING WHERE PUBLIC_ID LIKE 'demooff%') AS offerings,
       (SELECT COUNT(*) FROM TIMETABLE_SLOT WHERE TIMETABLE_ID = @timetable) AS slots,
       (SELECT COUNT(*) FROM EXAM_MARK WHERE EXAM_COURSE_ID IN (@ecML, @ecDL, @ecNLP)) AS marks,
       (SELECT COUNT(*) FROM OFFERING_FEEDBACK WHERE CUSTOMER_ID = @customer) AS feedback,
       (SELECT COUNT(*) FROM ATTENDANCE_RECORD r JOIN ATTENDANCE_SESSION s ON s.ID = r.SESSION_ID
         WHERE s.PUBLIC_ID LIKE 'demosess%') AS attendance_marks,
       (SELECT COUNT(*) FROM COURSE_RESULT WHERE PUBLIC_ID LIKE 'democr%') AS results;
