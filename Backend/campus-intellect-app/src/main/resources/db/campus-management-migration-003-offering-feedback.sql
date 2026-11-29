-- =============================================================================
--  CAMPUS-MANAGEMENT - migration 003
--  What students say about the teaching they received.
--
--  The platform could already say how much a teacher carries and how their
--  students scored. It could not say what those students thought of the
--  teaching, which is the one judgement that cannot be inferred from any other
--  table - and the one a head of department is asked for at every review.
--
--  One row is one student's feedback on one offering, given once. Five scores
--  out of five, because a single overall figure hides the difference between a
--  teacher who explains badly and one who is never available, and an optional
--  comment.
--
--  Deliberately not a rating of the teacher. A teacher is rated through the
--  offerings they taught, so a bad term is attached to the term it happened in
--  rather than following somebody for the rest of their career. The teacher's
--  own figure is the average across their offerings, computed when it is read.
--
--  Anonymity: STUDENT_ID is stored because a student may give feedback once
--  per offering and that has to be enforced, but nothing in the API ever
--  returns it alongside the scores. Feedback is read as counts and averages.
--
--  Re-runnable: the table is created only if it is absent.
-- =============================================================================

CREATE TABLE IF NOT EXISTS OFFERING_FEEDBACK (
  ID                     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  PUBLIC_ID              CHAR(26)        NOT NULL,
  CUSTOMER_ID            BIGINT UNSIGNED NOT NULL,
  INSTITUTION_ID         BIGINT UNSIGNED NOT NULL,

  -- What the feedback is about. The offering carries the course, the term and
  -- the section, so none of those is repeated here.
  OFFERING_ID            BIGINT UNSIGNED NOT NULL,

  -- Who taught it. Held as well as the offering because an offering can have a
  -- co-teacher and a lab instructor, and feedback is about one of them.
  STAFF_ID               BIGINT UNSIGNED NOT NULL,

  -- Who gave it. Never returned with the scores; here so one student cannot
  -- rate the same offering twice.
  STUDENT_ID             BIGINT UNSIGNED NOT NULL,

  -- Five judgements, each out of five.
  TEACHING_SCORE         TINYINT UNSIGNED NOT NULL,
  CLARITY_SCORE          TINYINT UNSIGNED NOT NULL,
  ENGAGEMENT_SCORE       TINYINT UNSIGNED NOT NULL,
  FAIRNESS_SCORE         TINYINT UNSIGNED NOT NULL,
  AVAILABILITY_SCORE     TINYINT UNSIGNED NOT NULL,

  -- The average of the five, stored so a page of teachers can be ordered by it
  -- without recomputing five columns per row. Written by the service.
  OVERALL_SCORE          DECIMAL(3,2)    NOT NULL,

  COMMENTS               VARCHAR(1000)   NULL,

  SUBMITTED_AT           DATETIME(6)     NOT NULL,

  CREATED_TIME           DATETIME(6)     NULL,
  MODIFIED_TIME          DATETIME(6)     NULL,
  CREATOR                BIGINT UNSIGNED NULL,
  LAST_MODIFIER          BIGINT UNSIGNED NULL,
  ROW_VERSION            BIGINT UNSIGNED NOT NULL DEFAULT 0,

  PRIMARY KEY (ID),
  UNIQUE KEY UK_OFFERING_FEEDBACK_PUBLIC_ID (PUBLIC_ID),

  -- One student, one offering, one teacher, once.
  UNIQUE KEY UK_OFFERING_FEEDBACK_ONCE (CUSTOMER_ID, OFFERING_ID, STAFF_ID, STUDENT_ID),

  KEY IX_OFFERING_FEEDBACK_STAFF (CUSTOMER_ID, STAFF_ID),
  KEY IX_OFFERING_FEEDBACK_OFFERING (CUSTOMER_ID, OFFERING_ID),

  CONSTRAINT CK_OFFERING_FEEDBACK_SCORES CHECK (
    TEACHING_SCORE     BETWEEN 1 AND 5 AND
    CLARITY_SCORE      BETWEEN 1 AND 5 AND
    ENGAGEMENT_SCORE   BETWEEN 1 AND 5 AND
    FAIRNESS_SCORE     BETWEEN 1 AND 5 AND
    AVAILABILITY_SCORE BETWEEN 1 AND 5
  )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
