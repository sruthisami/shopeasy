CREATE TABLE users (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  email             VARCHAR(150) NOT NULL UNIQUE,
  password_hash     VARCHAR(100) NOT NULL,
  first_name        VARCHAR(60)  NOT NULL,
  last_name         VARCHAR(60),
  phone             VARCHAR(15)  UNIQUE,
  profile_image_url VARCHAR(255),
  status            VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
  last_login_at     DATETIME,
  created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted_at        DATETIME,
  version           INT NOT NULL DEFAULT 0
);

CREATE TABLE roles (
  id   BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE user_roles (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id),
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (role_id) REFERENCES roles(id)
);

INSERT INTO roles (name) VALUES ('ROLE_USER'), ('ROLE_ADMIN');