-- =============================================================================
--  CAMPUS-MANAGEMENT - migration 006
--  The documents that say two records are the same person.
--
--  An institution takes students two ways. A new intake comes through
--  admissions - enquiry, offer, enrolment - and the students already studying
--  there when the product is adopted are entered directly by an administrator.
--  Both end in a STUDENT row, and nothing in the schema stopped the same person
--  appearing twice: once from the migration, once from an application.
--
--  Names do not settle that. Two students are called Priya Deshmukh; one person
--  is admitted twice under "Priya Deshmukh" and "Priya S Deshmukh". What settles
--  it is a document number, so the four an Indian institution actually holds are
--  here, and each is unique within an institution:
--
--    AADHAAR_NUMBER  the national identity number
--    PAN_NUMBER      the tax number, which older students have and school
--                    leavers often do not
--    PERSONAL_EMAIL  what the institution writes to
--    PERSONAL_PHONE  what the institution rings
--
--  All four are nullable, and MySQL allows many NULLs in a unique key. That is
--  deliberate: a record migrated from a register may have none of them, and
--  refusing it would mean the institution could not bring its own students in.
--  What the keys stop is a second record with the same number as an existing
--  one - which is the case that produces two transcripts for one person.
--
--  The same two numbers go on the application, so the duplicate is caught at
--  the counter rather than at enrolment, and one person cannot file two
--  applications into the same intake.
--
--  Aadhaar is sensitive. It is stored because an institution verifies against
--  it, and the services never log it, never show more than its last four digits
--  on a screen, and never send it to the assistant.
--
--  Re-runnable: each column and key is added only if it is absent.
-- =============================================================================

SET @schema := DATABASE();

-- --------------------------------------------------------------------------
--  On the student
-- --------------------------------------------------------------------------
SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'STUDENT'
                   AND COLUMN_NAME = 'AADHAAR_NUMBER') = 0,
  'ALTER TABLE STUDENT
     ADD COLUMN AADHAAR_NUMBER VARCHAR(12)  NULL AFTER USER_ID,
     ADD COLUMN PAN_NUMBER     VARCHAR(10)  NULL AFTER AADHAAR_NUMBER,
     ADD COLUMN PERSONAL_EMAIL VARCHAR(255) NULL AFTER PAN_NUMBER,
     ADD COLUMN PERSONAL_PHONE VARCHAR(20)  NULL AFTER PERSONAL_EMAIL',
  'SELECT ''student identity columns already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'STUDENT'
                   AND INDEX_NAME = 'UQ_STUDENT_AADHAAR') = 0,
  'ALTER TABLE STUDENT
     ADD UNIQUE KEY UQ_STUDENT_AADHAAR (INSTITUTION_ID, AADHAAR_NUMBER),
     ADD UNIQUE KEY UQ_STUDENT_PAN     (INSTITUTION_ID, PAN_NUMBER),
     ADD UNIQUE KEY UQ_STUDENT_EMAIL   (INSTITUTION_ID, PERSONAL_EMAIL),
     ADD UNIQUE KEY UQ_STUDENT_PHONE   (INSTITUTION_ID, PERSONAL_PHONE)',
  'SELECT ''student identity keys already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

-- --------------------------------------------------------------------------
--  On the application
-- --------------------------------------------------------------------------
SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
                   AND COLUMN_NAME = 'APPLICANT_AADHAAR') = 0,
  'ALTER TABLE ADMISSION_APPLICATION
     ADD COLUMN APPLICANT_AADHAAR VARCHAR(12) NULL AFTER APPLICANT_GENDER,
     ADD COLUMN APPLICANT_PAN     VARCHAR(10) NULL AFTER APPLICANT_AADHAAR',
  'SELECT ''applicant identity columns already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

-- One application per person per intake. Applying again next year is a new
-- intake and a new row; applying twice into the same one is a duplicate.
SET @sql := IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
                   AND INDEX_NAME = 'UQ_APPLICATION_AADHAAR_CYCLE') = 0,
  'ALTER TABLE ADMISSION_APPLICATION
     ADD UNIQUE KEY UQ_APPLICATION_AADHAAR_CYCLE (CYCLE_ID, APPLICANT_AADHAAR)',
  'SELECT ''applicant identity key already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

SELECT 'migration 006 applied' AS result,
       (SELECT COUNT(*) FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'STUDENT'
           AND COLUMN_NAME IN ('AADHAAR_NUMBER','PAN_NUMBER','PERSONAL_EMAIL','PERSONAL_PHONE')) AS student_columns,
       (SELECT COUNT(*) FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
           AND COLUMN_NAME IN ('APPLICANT_AADHAAR','APPLICANT_PAN')) AS applicant_columns;
