-- Addresses with geo coordinates (geo location tagging from the React app)
CREATE TABLE addresses (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT       NOT NULL,
  label       VARCHAR(40)  NOT NULL,              -- Home, Office, ...
  line1       VARCHAR(255) NOT NULL,
  city        VARCHAR(100),
  state       VARCHAR(100),
  pincode     VARCHAR(10),
  country     VARCHAR(60),
  latitude    DECIMAL(9,6),
  longitude   DECIMAL(9,6),
  is_default  BIT(1)       NOT NULL DEFAULT b'0',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- Every login attempt, successful or not (security audit + "Login history" page)
CREATE TABLE login_history (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT,                             -- null when the email is unknown
  email       VARCHAR(150) NOT NULL,
  ip_address  VARCHAR(45),
  user_agent  VARCHAR(255),
  success     BIT(1)       NOT NULL,
  reason      VARCHAR(40),                        -- SUCCESS, BAD_CREDENTIALS, LOCKED, INACTIVE
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_login_history_user (user_id, created_at)
);
