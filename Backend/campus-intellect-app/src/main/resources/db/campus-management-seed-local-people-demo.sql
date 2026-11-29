-- =============================================================================
--  CAMPUS-MANAGEMENT - local demo data for people's addresses and education
--
--  FOR A DEVELOPER MACHINE. Not part of the product, not run on deployment.
--
--  The profile page shows where somebody lives and what they studied. A fresh
--  database has neither, so both panels are empty states and nobody can tell a
--  working panel from a broken one.
--
--  Gives every member of staff a permanent and a current address, every demo
--  student a permanent one, and the two teachers a believable education
--  history. Addresses are spread across a few cities so the dashboards that
--  group by city have something to group.
--
--  Re-runnable: it clears what it wrote before writing again.
--
--  Usage:
--    mysql -uroot -p CAMPUS-MANAGEMENT < campus-management-seed-local-people-demo.sql
-- =============================================================================

SET @customer := 21;
SET @institution := (SELECT ID FROM INSTITUTION WHERE CUSTOMER_ID = @customer LIMIT 1);

DELETE FROM PERSON_ADDRESS WHERE CUSTOMER_ID = @customer;
DELETE FROM STAFF_QUALIFICATION WHERE CUSTOMER_ID = @customer;

-- ---------------------------------------------------------------------------
--  Where the staff live
-- ---------------------------------------------------------------------------
INSERT INTO PERSON_ADDRESS (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, OWNER_TYPE, OWNER_ID,
                            ADDRESS_TYPE, ADDRESS_LINE1, ADDRESS_LINE2, LANDMARK, CITY,
                            DISTRICT, STATE, COUNTRY, POSTCODE, LATITUDE, LONGITUDE,
                            IS_PRIMARY, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demoadrP', LPAD(s.ID, 18, '0')), @customer, @institution, 'STAFF', s.ID,
       'PERMANENT', CONCAT('Flat ', 10 + s.ID, ', Sahyadri Residency'), 'Baner Road',
       'Near Balewadi Stadium', 'Pune', 'Pune', 'Maharashtra', 'India', '411045',
       18.5641000, 73.7769000, 0, NOW(6), NOW(6)
  FROM STAFF s WHERE s.CUSTOMER_ID = @customer;

INSERT INTO PERSON_ADDRESS (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, OWNER_TYPE, OWNER_ID,
                            ADDRESS_TYPE, ADDRESS_LINE1, ADDRESS_LINE2, LANDMARK, CITY,
                            DISTRICT, STATE, COUNTRY, POSTCODE, LATITUDE, LONGITUDE,
                            IS_PRIMARY, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demoadrC', LPAD(s.ID, 18, '0')), @customer, @institution, 'STAFF', s.ID,
       'CURRENT', CONCAT('House ', 200 + s.ID, ', Staff Quarters'), 'DIT Campus',
       'Opposite the library', 'Pune', 'Pune', 'Maharashtra', 'India', '411048',
       18.5204000, 73.8567000, 1, NOW(6), NOW(6)
  FROM STAFF s WHERE s.CUSTOMER_ID = @customer;

-- ---------------------------------------------------------------------------
--  Where the students live, spread over a few places
-- ---------------------------------------------------------------------------
INSERT INTO PERSON_ADDRESS (PUBLIC_ID, CUSTOMER_ID, INSTITUTION_ID, OWNER_TYPE, OWNER_ID,
                            ADDRESS_TYPE, ADDRESS_LINE1, LANDMARK, CITY, DISTRICT, STATE,
                            COUNTRY, POSTCODE, IS_PRIMARY, CREATED_TIME, MODIFIED_TIME)
SELECT CONCAT('demoadrS', LPAD(s.ID, 18, '0')), @customer, @institution, 'STUDENT', s.ID,
       'PERMANENT', CONCAT(100 + s.ID, ', ', place.street), place.landmark, place.city,
       place.district, place.state, 'India', place.postcode, 1, NOW(6), NOW(6)
  FROM (SELECT ID, ROW_NUMBER() OVER (ORDER BY ID) rn FROM STUDENT
         WHERE CUSTOMER_ID = @customer AND ADMISSION_NUMBER LIKE 'DEMO-%') s
  JOIN (SELECT 0 r, 'MG Road' street, 'Near the fort' landmark, 'Pune' city,
               'Pune' district, 'Maharashtra' state, '411001' postcode
        UNION SELECT 1, 'Shivaji Nagar', 'Beside the bus stand', 'Nashik', 'Nashik', 'Maharashtra', '422001'
        UNION SELECT 2, 'Station Road', 'Above the chemist', 'Nagpur', 'Nagpur', 'Maharashtra', '440001'
        UNION SELECT 3, 'Gandhi Chowk', 'Next to the school', 'Kolhapur', 'Kolhapur', 'Maharashtra', '416001')
       place ON place.r = (s.rn % 4);

-- ---------------------------------------------------------------------------
--  What the teachers studied
-- ---------------------------------------------------------------------------
INSERT INTO STAFF_QUALIFICATION (CUSTOMER_ID, STAFF_ID, QUALIFICATION_LEVEL, DEGREE, DISCIPLINE,
                                 INSTITUTION_NAME, UNIVERSITY_NAME, COMPLETION_YEAR, PERCENTAGE,
                                 IS_VERIFIED, VERIFIED_AT, CREATED_TIME, MODIFIED_TIME)
SELECT @customer, s.ID, q.level, q.degree, q.discipline, q.college, q.university,
       q.year, q.percentage, q.verified, IF(q.verified = 1, NOW(6), NULL), NOW(6), NOW(6)
  FROM (SELECT ID, ROW_NUMBER() OVER (ORDER BY ID) rn FROM STAFF WHERE CUSTOMER_ID = @customer) s
  JOIN (SELECT 1 rn, 'PHD' level, 'Ph.D.' degree, 'Machine Learning' discipline,
               'Indian Institute of Technology Bombay' college, 'IIT Bombay' university,
               2018 year, 0.00 percentage, 1 verified
        UNION SELECT 1, 'MASTER', 'M.Tech', 'Computer Science',
               'College of Engineering Pune', 'Savitribai Phule Pune University', 2012, 81.40, 1
        UNION SELECT 1, 'BACHELOR', 'B.E.', 'Information Technology',
               'Vishwakarma Institute of Technology', 'Savitribai Phule Pune University', 2010, 76.20, 1
        UNION SELECT 2, 'PHD', 'Ph.D.', 'Natural Language Processing',
               'International Institute of Information Technology', 'IIIT Hyderabad', 2021, 0.00, 0
        UNION SELECT 2, 'MASTER', 'M.Sc.', 'Applied Mathematics',
               'Fergusson College', 'Savitribai Phule Pune University', 2015, 79.80, 1
        UNION SELECT 2, 'CERTIFICATION', 'Deep Learning Specialisation', 'Deep Learning',
               'DeepLearning.AI', 'Coursera', 2022, 0.00, 0) q ON q.rn = s.rn;

-- A doctorate has no percentage; the column is left empty rather than zero.
UPDATE STAFF_QUALIFICATION SET PERCENTAGE = NULL
 WHERE CUSTOMER_ID = @customer AND PERCENTAGE = 0.00;

SELECT 'people demo seeded' AS result,
       (SELECT COUNT(*) FROM PERSON_ADDRESS WHERE CUSTOMER_ID = @customer AND OWNER_TYPE = 'STAFF') AS staff_addresses,
       (SELECT COUNT(*) FROM PERSON_ADDRESS WHERE CUSTOMER_ID = @customer AND OWNER_TYPE = 'STUDENT') AS student_addresses,
       (SELECT COUNT(*) FROM STAFF_QUALIFICATION WHERE CUSTOMER_ID = @customer) AS qualifications;
