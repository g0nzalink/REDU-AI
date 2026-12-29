#!/bin/sh
# Render y otros servicios entregan postgresql://usuario:clave@servidor/base; Java necesita jdbc:postgresql://servidor/base.
case "$DB_URL" in
  postgres://* | postgresql://*) DB_URL="jdbc:postgresql://${DB_URL##*@}" ;;
esac
export DB_URL
exec java -jar redu.jar
