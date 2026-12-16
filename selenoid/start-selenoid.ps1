$ErrorActionPreference = "Stop"

$SELENOID_DIR = Split-Path -Parent $MyInvocation.MyCommand.Path
$VIDEO_DIR = Join-Path $SELENOID_DIR "video"
$LOGS_DIR = Join-Path $SELENOID_DIR "logs"

New-Item -ItemType Directory -Force $VIDEO_DIR | Out-Null
New-Item -ItemType Directory -Force $LOGS_DIR | Out-Null

Write-Host "Checking Docker..."
docker info | Out-Null

Write-Host "Downloading Selenoid images..."
docker pull aerokube/selenoid:1.11.3
docker pull --platform linux/amd64 selenoid/vnc:chrome_128.0
docker pull --platform linux/amd64 selenoid/video-recorder:latest-release
docker pull --platform linux/amd64 aerokube/selenoid-ui:latest

docker network inspect selenoid 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Creating Docker network..."
    docker network create selenoid | Out-Null
}

Write-Host "Recreating Selenoid containers..."
docker rm -f selenoid-ui selenoid 2>$null | Out-Null

docker run -d `
  --name selenoid `
  --restart unless-stopped `
  --network selenoid `
  -p 4444:4444 `
  -v "/var/run/docker.sock:/var/run/docker.sock" `
  -v "${SELENOID_DIR}\browsers.json:/etc/selenoid/browsers.json:ro" `
  -v "${VIDEO_DIR}:/opt/selenoid/video" `
  -v "${LOGS_DIR}:/opt/selenoid/logs" `
  -e "DOCKER_API_VERSION=1.40" `
  -e "OVERRIDE_VIDEO_OUTPUT_DIR=$VIDEO_DIR" `
  aerokube/selenoid:1.11.3 `
  -conf /etc/selenoid/browsers.json `
  -video-output-dir /opt/selenoid/video `
  -log-output-dir /opt/selenoid/logs `
  -container-network selenoid `
  -service-startup-timeout 2m `
  -limit 5

docker run -d `
  --name selenoid-ui `
  --restart unless-stopped `
  --network selenoid `
  --platform linux/amd64 `
  -p 8080:8080 `
  aerokube/selenoid-ui:latest `
  --selenoid-uri=http://selenoid:4444

Write-Host ""
Write-Host "Selenoid started successfully."
Write-Host "Status: http://localhost:4444/status"
Write-Host "UI:     http://localhost:8080"
Write-Host "Videos: $VIDEO_DIR"
Write-Host "Logs:   $LOGS_DIR"
