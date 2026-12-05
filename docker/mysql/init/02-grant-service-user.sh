#!/bin/bash
set -euo pipefail

# Provision service user privileges across all 8 schemas using environment variables
mysql -u root -p"${MYSQL_ROOT_PASSWORD}" <<-EOSQL
  CREATE USER IF NOT EXISTS '${MYSQL_USER}'@'%' IDENTIFIED BY '${MYSQL_PASSWORD}';
  GRANT ALL PRIVILEGES ON ish_auth_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_application_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_verification_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_eligibility_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_case_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_payment_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_document_db.* TO '${MYSQL_USER}'@'%';
  GRANT ALL PRIVILEGES ON ish_analytics_db.* TO '${MYSQL_USER}'@'%';
  FLUSH PRIVILEGES;
EOSQL
