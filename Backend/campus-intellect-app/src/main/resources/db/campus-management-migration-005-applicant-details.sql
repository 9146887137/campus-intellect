-- =============================================================================
--  CAMPUS-MANAGEMENT - migration 005
--  Who is applying, and what for.
--
--  ADMISSION_APPLICATION could say everything about an application except the
--  two things a clerk asks first: whose it is, and which programme it is for.
--  The applicant was only APPLICANT_USER_ID - a campus-core account - and the
--  programme appeared no earlier than the offer.
--
--  Both are wrong for the way admissions actually work.
--
--  An applicant is not a member of the institution. Creating a core account for
--  everybody who ever enquires would mean a sign-in for every enquiry, which is
--  a security problem rather than a feature; and it would make the enquiry
--  itself impossible until the person had been provisioned. So their details
--  live on the application, which is the only thing that exists at that point,
--  and the core person is created later - at enrolment, when they become a
--  student of the institution. APPLICANT_USER_ID stays for the case where the
--  applicant already has an account, such as an online portal sign-up.
--
--  The programme is on the application because an applicant applies to one.
--  Leaving it until the offer meant the merit list, the seat counts and the
--  funnel could not be read per programme, which is how every one of them is
--  actually read. It is nullable because an enquiry may not have chosen yet;
--  the service requires it on submission.
--
--  Re-runnable: each column is added only if it is absent.
-- =============================================================================

SET @schema := DATABASE();

-- --------------------------------------------------------------------------
--  The applicant, as the form holds them
-- --------------------------------------------------------------------------
SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
                   AND COLUMN_NAME = 'APPLICANT_FIRST_NAME') = 0,
  'ALTER TABLE ADMISSION_APPLICATION
     ADD COLUMN APPLICANT_FIRST_NAME    VARCHAR(80)  NULL AFTER APPLICANT_USER_ID,
     ADD COLUMN APPLICANT_LAST_NAME     VARCHAR(80)  NULL AFTER APPLICANT_FIRST_NAME,
     ADD COLUMN APPLICANT_EMAIL         VARCHAR(255) NULL AFTER APPLICANT_LAST_NAME,
     ADD COLUMN APPLICANT_PHONE         VARCHAR(20)  NULL AFTER APPLICANT_EMAIL,
     ADD COLUMN APPLICANT_DATE_OF_BIRTH DATE         NULL AFTER APPLICANT_PHONE,
     ADD COLUMN APPLICANT_GENDER        VARCHAR(20)  NULL AFTER APPLICANT_DATE_OF_BIRTH',
  'SELECT ''applicant columns already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

-- --------------------------------------------------------------------------
--  What they applied for
-- --------------------------------------------------------------------------
SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
                   AND COLUMN_NAME = 'PROGRAM_ID') = 0,
  'ALTER TABLE ADMISSION_APPLICATION
     ADD COLUMN PROGRAM_ID BIGINT UNSIGNED NULL AFTER CYCLE_ID,
     ADD KEY IX_APPLICATION_PROGRAM (PROGRAM_ID)',
  'SELECT ''program column already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

-- The same foreign key shape the rest of the schema uses: the institute first,
-- so a row can only ever point at a programme of its own institute.
SET @sql := IF((SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
                   AND CONSTRAINT_NAME = 'FK_APPLICATION_PROGRAM') = 0,
  'ALTER TABLE ADMISSION_APPLICATION
     ADD CONSTRAINT FK_APPLICATION_PROGRAM FOREIGN KEY (CUSTOMER_ID, PROGRAM_ID)
         REFERENCES PROGRAM (CUSTOMER_ID, ID)',
  'SELECT ''program key already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

-- --------------------------------------------------------------------------
--  Searching by applicant
--
--  The admissions list is searched by name far more than by anything else,
--  and a list of applications is long by nature.
-- --------------------------------------------------------------------------
SET @sql := IF((SELECT COUNT(*) FROM information_schema.STATISTICS
                 WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
                   AND INDEX_NAME = 'IX_APPLICATION_APPLICANT') = 0,
  'ALTER TABLE ADMISSION_APPLICATION
     ADD KEY IX_APPLICATION_APPLICANT (CUSTOMER_ID, APPLICANT_LAST_NAME, APPLICANT_FIRST_NAME)',
  'SELECT ''applicant index already present''');
PREPARE statement FROM @sql; EXECUTE statement; DEALLOCATE PREPARE statement;

SELECT 'migration 005 applied' AS result,
       (SELECT COUNT(*) FROM information_schema.COLUMNS
         WHERE TABLE_SCHEMA = @schema AND TABLE_NAME = 'ADMISSION_APPLICATION'
           AND COLUMN_NAME LIKE 'APPLICANT_%') AS applicant_columns;
