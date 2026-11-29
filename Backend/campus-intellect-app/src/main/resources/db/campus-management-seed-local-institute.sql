-- =============================================================================
--  CAMPUS-MANAGEMENT - the tenant and institution used on a local machine
--
--  Every table in this schema is tenant-scoped through CUSTOMER_ID, and
--  DEPARTMENT carries a composite foreign key (CUSTOMER_ID, INSTITUTION_ID)
--  into INSTITUTION. Nothing can be created until those two rows exist, so a
--  fresh database rejects the very first department with a constraint error.
--
--  CUSTOMER.ID is 21 to match the institute campus-core issued for Demo
--  Institute of Technology: core decides the institute, this schema follows
--  it, and a different number here would put every row under a tenant the
--  token never resolves to.
--
--  Idempotent: re-running changes nothing.
--
--  Apply with:
--    mysql -h 127.0.0.1 -u <user> -p 'CAMPUS-MANAGEMENT' < campus-management-seed-local-institute.sql
-- =============================================================================

INSERT INTO `CUSTOMER`
  (`ID`, `PUBLIC_ID`, `SLUG`, `DISPLAY_NAME`, `CUSTOMER_TYPE`, `STATUS`,
   `DEFAULT_TIMEZONE`, `DEFAULT_LOCALE`, `DEFAULT_CURRENCY`, `IS_READ_ONLY`,
   `SOURCE_VERSION`, `CREATED_TIME`, `MODIFIED_TIME`)
SELECT 21, 'cust00000000000000000021', 'dit-pune', 'Demo Institute of Technology',
       'SINGLE_INSTITUTION', 'ACTIVE', 'Asia/Kolkata', 'en', 'INR', 0, 1, NOW(), NOW()
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `CUSTOMER` WHERE `ID` = 21) existing);

INSERT INTO `INSTITUTION`
  (`ID`, `PUBLIC_ID`, `CUSTOMER_ID`, `CODE`, `NAME`, `INSTITUTION_TYPE`,
   `ACADEMIC_PATTERN`, `TIMEZONE`, `CURRENCY`, `STATUS`, `ROW_VERSION`,
   `SOURCE_VERSION`, `CREATED_TIME`, `MODIFIED_TIME`)
SELECT 1, 'inst0000000000000000000001', 21, 'DIT-PUNE', 'Demo Institute of Technology',
       'ENGINEERING_COLLEGE', 'SEMESTER', 'Asia/Kolkata', 'INR', 'ACTIVE', 0, 1, NOW(), NOW()
 WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `INSTITUTION` WHERE `ID` = 1) existing);

SELECT (SELECT COUNT(*) FROM `CUSTOMER`) AS customers,
       (SELECT COUNT(*) FROM `INSTITUTION`) AS institutions;
