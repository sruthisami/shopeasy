-- V3: new user-service features. Flyway never edits V1/V2; every change is a new version.

-- 1. Login history is no longer used (lockout lives in Redis, logins are counted in Prometheus)
DROP TABLE login_history;

-- 2. Users: email verification + consent to the Terms and Privacy Policy
ALTER TABLE users
  ADD COLUMN email_verified          BIT(1)      NOT NULL DEFAULT b'0',
  ADD COLUMN terms_accepted_at       DATETIME,
  ADD COLUMN privacy_policy_version  VARCHAR(20);

-- 3. Addresses: extra delivery details
ALTER TABLE addresses
  ADD COLUMN landmark               VARCHAR(120),
  ADD COLUMN delivery_instructions  VARCHAR(255);

-- 4. Size & beauty profile (one row per user). Fields that don't fit the gender stay NULL.
CREATE TABLE user_style_profiles (
  user_id         BIGINT       PRIMARY KEY,
  gender          VARCHAR(20)  NOT NULL,        -- MALE, FEMALE, OTHER, PREFER_NOT_TO_SAY
  height_cm       INT,
  top_size        VARCHAR(5),                   -- XS ... XXL
  dress_size      VARCHAR(5),                   -- FEMALE only
  bottom_waist    INT,                          -- inches
  shoe_size_uk    INT,
  chest_cm        INT,                          -- MALE / OTHER
  bust_cm         INT,                          -- FEMALE
  waist_cm        INT,
  hip_cm          INT,                          -- FEMALE
  fit_preference  VARCHAR(20),
  hair_type       VARCHAR(20),
  hair_length     VARCHAR(20),
  hair_concerns   VARCHAR(255),                 -- comma separated, e.g. HAIR_FALL,DANDRUFF
  beard_style     VARCHAR(20),                  -- MALE only
  beard_concerns  VARCHAR(255),                 -- MALE only
  skin_type       VARCHAR(20),
  skin_tone       VARCHAR(20),
  skin_concerns   VARCHAR(255),
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 5. Preferences. Marketing messages are OFF by default (opt-in, privacy friendly).
CREATE TABLE user_preferences (
  user_id                 BIGINT       PRIMARY KEY,
  language                VARCHAR(5)   NOT NULL DEFAULT 'en',
  currency                VARCHAR(3)   NOT NULL DEFAULT 'INR',
  favourite_categories    VARCHAR(255),
  order_updates           BIT(1)       NOT NULL DEFAULT b'1',
  marketing_emails        BIT(1)       NOT NULL DEFAULT b'0',
  sms_notifications       BIT(1)       NOT NULL DEFAULT b'0',
  whatsapp_notifications  BIT(1)       NOT NULL DEFAULT b'0',
  updated_at              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 6. Profile photos (max 2 MB, checked in code)
CREATE TABLE user_photos (
  user_id       BIGINT       PRIMARY KEY,
  content_type  VARCHAR(50)  NOT NULL,
  data          LONGBLOB     NOT NULL,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id)
);
