#!/usr/bin/env bash
set -euo pipefail

SELENOID_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VIDEO_DIR="$SELENOID_DIR/video"
LOGS_DIR="$SELENOID_DIR/logs"

mkdir -p "$VIDEO_DIR" "$LOGS_DIR"

echo "Checking Docker..."
docker info >/dev/null

echo "Downloading Selenoid images..."
docker pull aerokube/selenoid:1.11.3
docker pull --platform linux/amd64 selenoid/vnc:chrome_128.0
docker pull --platform linux/amd64 selenoid/video-recorder:latest-release
docker pull --platform linux/amd64 aerokube/selenoid-ui:latest

if ! docker network inspect selenoid >/dev/null 2>&1; then
  echo "Creating Docker network..."
  docker network create selenoid >/dev/null
fi

echo "Recreating Selenoid containers..."
docker rm -f selenoid-ui selenoid >/dev/null 2>&1 || true

docker run -d \
  --name selenoid \
  --restart unless-stopped \
  --network selenoid \
  -p 4444:4444 \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v "$SELENOID_DIR/browsers.json:/etc/selenoid/browsers.json:ro" \
  -v "$VIDEO_DIR:/opt/selenoid/video" \
  -v "$LOGS_DIR:/opt/selenoid/logs" \
  -e DOCKER_API_VERSION=1.40 \
  -e OVERRIDE_VIDEO_OUTPUT_DIR="$VIDEO_DIR" \
  aerokube/selenoid:1.11.3 \
  -conf /etc/selenoid/browsers.json \
  -video-output-dir /opt/selenoid/video \
  -log-output-dir /opt/selenoid/logs \
  -container-network selenoid \
  -service-startup-timeout 2m \
  -limit 5

docker run -d \
  --name selenoid-ui \
  --restart unless-stopped \
  --network selenoid \
  --platform linux/amd64 \
  -p 8080:8080 \
  aerokube/selenoid-ui:latest \
  --selenoid-uri=http://selenoid:4444

echo ""
echo "Selenoid started successfully."
echo "Status: http://localhost:4444/status"
echo "UI:     http://localhost:8080"
echo "Videos: $VIDEO_DIR"
echo "Logs:   $LOGS_DIR"
