#!/bin/bash
set -euo pipefail

# Provision application and migration accounts cleanly across all 8 ISH schemas
mysql -u root -p"${MYSQL_ROOT_PASSWORD}" <<-EOSQL
  CREATE USER IF NOT EXISTS '${MYSQL_USER}'@'%' IDENTIFIED BY '${MYSQL_PASSWORD}';
  CREATE USER IF NOT EXISTS '${ISH_FLYWAY_USER:-ish_migrator}'@'%' IDENTIFIED BY '${ISH_FLYWAY_PASSWORD:-${MYSQL_PASSWORD}}';
  CREATE USER IF NOT EXISTS 'ish_app'@'%' IDENTIFIED BY '${MYSQL_PASSWORD}';

  GRANT ALL PRIVILEGES ON ish_auth_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_application_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_verification_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_eligibility_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_case_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_payment_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_document_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_analytics_db.* TO '${MYSQL_USER}'@'%';

  GRANT ALL PRIVILEGES ON ish_auth_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_application_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_verification_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_eligibility_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_case_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_payment_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_document_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';
  GRANT ALL PRIVILEGES ON ish_analytics_db.* TO '${ISH_FLYWAY_USER:-ish_migrator}'@'%';

  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_auth_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_application_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_verification_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_eligibility_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_case_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_payment_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_document_db.* TO 'ish_app'@'%';
  GRANT SELECT, INSERT, UPDATE, DELETE ON ish_analytics_db.* TO 'ish_app'@'%';

  FLUSH PRIVILEGES;
EOSQL
