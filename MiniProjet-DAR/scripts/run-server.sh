#!/bin/sh
cd "$(dirname "$0")/.." || exit 1
[ -f target/smartroom.jar ] || mvn -q clean package
java -jar target/smartroom.jar server "$@"
