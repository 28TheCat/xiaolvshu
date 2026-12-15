#!/bin/bash
set -eu
rm -f /run/xhs-ready

bootstrap() {
    export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
    # The official entrypoint's temporary server only accepts socket connections.
    until mysqladmin --protocol=tcp -h127.0.0.1 -uroot ping --silent >/dev/null 2>&1; do
        sleep 1
    done
    local count password database
    count=$(mysql -uroot -Nse "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='xxl_job'")
    if [[ "$count" == 0 ]]; then
        mysql -uroot < /tmp/tables_xxl_job.sql
    fi
    password=$(printf '%s' "$CANAL_DB_PASSWORD" | sed "s/'/''/g")
    database=$(printf '%s' "$MYSQL_DATABASE" | sed 's/`/``/g')
    mysql -uroot <<SQL
SET SESSION sql_mode='NO_BACKSLASH_ESCAPES';
CREATE USER IF NOT EXISTS 'canal'@'%' IDENTIFIED BY '$password';
ALTER USER 'canal'@'%' IDENTIFIED BY '$password';
GRANT SELECT ON \`$database\`.* TO 'canal'@'%';
GRANT SELECT ON performance_schema.* TO 'canal'@'%';
GRANT REPLICATION SLAVE, REPLICATION CLIENT ON *.* TO 'canal'@'%';
SQL
    touch /run/xhs-ready
}

bootstrap &
exec docker-entrypoint.sh mysqld "$@"
