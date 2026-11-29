-- =============================================================================
--  CAMPUS-MANAGEMENT - migration 004
--  Where the institution's people live.
--
--  Staff and students both have addresses, and the institution needs them for
--  the same handful of reasons: posting a certificate, arranging transport,
--  knowing which students travel furthest, and reaching somebody's home in an
--  emergency. One table serves both, because the shape of an address does not
--  change with the kind of person at it, and two tables would mean two sets of
--  the same validation, the same lookups and the same bugs.
--
--  OWNER_TYPE says which record it hangs off - STAFF or STUDENT - and OWNER_ID
--  is that record's id. Deliberately not a foreign key: a key cannot point at
--  two tables at once, and splitting the table to get one would be the two
--  tables this avoids. The services only ever write an id they have just read
--  from the owning table in the same institute.
--
--  Campus-core also stores an address against a person it knows about. That is
--  the platform's copy, used wherever somebody appears across products; this is
--  the institution's own record, which exists from admission onward - long
--  before a student has any platform account at all. Staff addresses are
--  written here and mirrored into core with the rest of the person, the same
--  way their name and contact details already are.
--
--  Re-runnable: the table is created only if it is absent.
-- =============================================================================

CREATE TABLE IF NOT EXISTS PERSON_ADDRESS (
  ID                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  PUBLIC_ID           CHAR(26)        NOT NULL,
  CUSTOMER_ID         BIGINT UNSIGNED NOT NULL,
  INSTITUTION_ID      BIGINT UNSIGNED NOT NULL,

  -- STAFF or STUDENT, with the id of that row.
  OWNER_TYPE          ENUM('STAFF','STUDENT') NOT NULL,
  OWNER_ID            BIGINT UNSIGNED NOT NULL,

  -- PERMANENT is where they are from, CURRENT where they live now,
  -- CORRESPONDENCE where post should go when it differs from both.
  ADDRESS_TYPE        ENUM('PERMANENT','CURRENT','CORRESPONDENCE') NOT NULL DEFAULT 'PERMANENT',

  ADDRESS_LINE1       VARCHAR(200)    NOT NULL,
  ADDRESS_LINE2       VARCHAR(200)    NULL,
  LANDMARK            VARCHAR(120)    NULL,
  CITY                VARCHAR(100)    NOT NULL,
  DISTRICT            VARCHAR(100)    NULL,
  STATE               VARCHAR(100)    NOT NULL,
  COUNTRY             VARCHAR(100)    NOT NULL DEFAULT 'India',
  POSTCODE            VARCHAR(16)     NULL,

  -- Where it is, when somebody has resolved it. Used for distance and for
  -- transport planning; null everywhere nobody has, which is most rows.
  LATITUDE            DECIMAL(10,7)   NULL,
  LONGITUDE           DECIMAL(10,7)   NULL,

  -- The one to use when only one can be shown.
  IS_PRIMARY          TINYINT(1)      NOT NULL DEFAULT 0,

  CREATED_TIME        DATETIME(6)     NULL,
  MODIFIED_TIME       DATETIME(6)     NULL,
  CREATOR             BIGINT UNSIGNED NULL,
  LAST_MODIFIER       BIGINT UNSIGNED NULL,
  ROW_VERSION         BIGINT UNSIGNED NOT NULL DEFAULT 0,

  PRIMARY KEY (ID),
  UNIQUE KEY UK_PERSON_ADDRESS_PUBLIC_ID (PUBLIC_ID),

  -- One address of each kind per person. Somebody with two permanent
  -- addresses has one of them wrong.
  UNIQUE KEY UK_PERSON_ADDRESS_KIND (CUSTOMER_ID, OWNER_TYPE, OWNER_ID, ADDRESS_TYPE),

  KEY IX_PERSON_ADDRESS_OWNER (CUSTOMER_ID, OWNER_TYPE, OWNER_ID),
  KEY IX_PERSON_ADDRESS_CITY (CUSTOMER_ID, CITY)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
