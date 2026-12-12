#!/bin/bash
set -euo pipefail

ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-root}"
WRITER_HOST="${MYSQL_WRITER_HOST:-mysql-writer}"
REPL_USER="${MYSQL_REPLICATION_USER:-repl}"
REPL_PASSWORD="${MYSQL_REPLICATION_PASSWORD:-replpass}"

echo "Waiting for writer at ${WRITER_HOST}..."
until mysqladmin ping -h"${WRITER_HOST}" -uroot -p"${ROOT_PASSWORD}" --silent; do
  sleep 2
done

echo "Configuring replication from ${WRITER_HOST}..."
mysql -uroot -p"${ROOT_PASSWORD}" <<-EOSQL
  STOP REPLICA;
  RESET REPLICA ALL;
  CHANGE REPLICATION SOURCE TO
    SOURCE_HOST='${WRITER_HOST}',
    SOURCE_PORT=3306,
    SOURCE_USER='${REPL_USER}',
    SOURCE_PASSWORD='${REPL_PASSWORD}',
    SOURCE_AUTO_POSITION=1,
    GET_SOURCE_PUBLIC_KEY=1;
  START REPLICA;
  SET PERSIST read_only = ON;
  SET PERSIST super_read_only = ON;
EOSQL

echo "Reader replication configured."
