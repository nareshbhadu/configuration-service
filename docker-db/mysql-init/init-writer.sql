-- Replication user for the local reader instance
CREATE USER IF NOT EXISTS 'repl'@'%' IDENTIFIED BY 'replpass';
GRANT REPLICATION SLAVE ON *.* TO 'repl'@'%';

-- Application user privileges on config database
GRANT ALL PRIVILEGES ON `config`.* TO 'app_user'@'%';

FLUSH PRIVILEGES;
