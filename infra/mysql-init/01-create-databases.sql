-- Only runs on a FRESH container (docker-entrypoint-initdb.d scripts run once,
-- when the data volume is first created). MYSQL_DATABASE in docker-compose.yml
-- already creates and grants wallet_service; this covers every other
-- service's own database as they're added.
CREATE DATABASE IF NOT EXISTS payment_service;
GRANT ALL PRIVILEGES ON payment_service.* TO 'hexpay'@'%';
FLUSH PRIVILEGES;
