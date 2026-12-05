#!/bin/sh
cd "$(dirname "$0")/.." || exit 1
java -jar target/smartroom.jar client "${1:-localhost}"
