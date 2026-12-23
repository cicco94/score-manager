# Builds the Score Manager image FROM THIS FOLDER (your local code, committed or not),
# pushes it to Google Artifact Registry (+ Docker Hub), deploys it on Cloud Run and checks CORS.
# Usage, in PowerShell:   .\deploy.ps1
# Needs: Docker Desktop running, `docker login` (Docker Hub) and `gcloud init` done once.
# Asks for the MongoDB password on every run and passes the connection string to Cloud Run as
# SCORE_MANAGER_MONGODB_BASE_URI: it is never written to the repo or to the image.
# Other environment variables and secrets already set on the Cloud Run service are kept.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$Project    = 'score-manager-516407'
$Region     = 'europe-west1'
$Registry   = "$Region-docker.pkg.dev/$Project/nextnstream"   # Google Artifact Registry: what Cloud Run runs
$Service    = 'score-manager'
$Image      = "$Registry/${Service}:latest"
$HubImage   = "d8rcicco94/${Service}:latest"
$Url        = 'https://score-manager-791045478622.europe-west1.run.app'
$MongoUser  = 'score-manager'
$MongoHost  = 'cluster0.venhr88.mongodb.net'
$MongoDb    = 'score-manager'

function Invoke-Step([string]$Title, [scriptblock]$Command) {
    Write-Host "`n==> $Title" -ForegroundColor Cyan
    & $Command
    if ($LASTEXITCODE -ne 0) { throw "Step failed: $Title" }
}

# --- Required tools: stop now rather than after a long build ---
foreach ($tool in 'docker', 'gcloud', 'curl.exe') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        $hint = @{
            'docker'   = 'install and start Docker Desktop'
            'gcloud'   = 'install the Google Cloud CLI: winget install --id Google.CloudSDK -e, reopen the terminal, then run gcloud init'
            'curl.exe' = 'it ships with Windows 10/11: check that C:\Windows\System32 is on the PATH'
        }[$tool]
        throw "'$tool' not found: $hint"
    }
}

# --- MongoDB password: asked now, before the long build ---
$securePwd = Read-Host "MongoDB password for user '$MongoUser'" -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePwd)
try   { $mongoPwd = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
if (-not $mongoPwd) { throw 'Empty MongoDB password' }
$MongoUri = "mongodb+srv://${MongoUser}:$([Uri]::EscapeDataString($mongoPwd))@${MongoHost}/${MongoDb}"
Remove-Variable mongoPwd, securePwd

Write-Host "Building from: $PSScriptRoot" -ForegroundColor Yellow

$yaml = 'src/main/resources/application.yaml'
$originsLine = (Select-String -Path $yaml -Pattern 'allowed-origins:').Line.Trim()
Write-Host "CORS from ${yaml}: $originsLine"
if (Select-String -Path $yaml -Pattern 'mongodb\+srv://[^<]' -Quiet) {
    Write-Warning "$yaml contains a real MongoDB connection string: it will be inside the PUBLIC image on Docker Hub. Use the SCORE_MANAGER_MONGODB_BASE_URI environment variable instead."
}

# --- Artifact Registry (created automatically the first time) ---
Invoke-Step 'Enable Artifact Registry' { gcloud services enable artifactregistry.googleapis.com --project $Project }
$ErrorActionPreference = 'Continue'   # "not found" is an expected answer here, not an error
gcloud artifacts repositories describe nextnstream --location $Region --project $Project 2>&1 | Out-Null
$repoExists = ($LASTEXITCODE -eq 0)
$ErrorActionPreference = 'Stop'
if (-not $repoExists) {
    Invoke-Step 'Create the Docker repository "nextnstream" in Artifact Registry' {
        gcloud artifacts repositories create nextnstream --repository-format docker --location $Region --project $Project --description 'NextNStream images'
    }
}
Invoke-Step 'Let Docker push to Artifact Registry' { gcloud auth configure-docker "$Region-docker.pkg.dev" --quiet }

Invoke-Step "Build $Image" { docker build -t $Image -t $HubImage -f dockerfile . }

Invoke-Step "Push $Image" { docker push $Image }
Invoke-Step "Push $HubImage (Docker Hub, public copy)" { docker push $HubImage }

# ^##^ = custom delimiter, so characters in the connection string are not parsed by gcloud.
# Only the base connection string is passed: application.yaml appends the driver options to it.
# SPRING_MONGODB_URI is removed because it would replace the whole URI, options included.
# LOGGING_STRUCTURED_FORMAT_CONSOLE + SCORE_MANAGER_GCP_PROJECT = JSON logs linked to the Cloud Run request log (traceId).
# The list is quoted: PowerShell would turn a bare a,b into "a b" and gcloud would silently remove nothing.
# --cpu-throttling = request-based billing: idle time is not billed. The app pushes its metrics to
# Grafana during requests (metrics/MetricsConfig), so it does not need CPU while idle.
Invoke-Step 'Deploy on Cloud Run' {
    gcloud run deploy $Service --image $Image --region $Region --project $Project `
        --cpu-throttling `
        --update-env-vars "^##^SCORE_MANAGER_MONGODB_BASE_URI=$MongoUri##LOGGING_STRUCTURED_FORMAT_CONSOLE=com.academy.scoremanager.logging.CloudLoggingFormatter##SCORE_MANAGER_GCP_PROJECT=$Project" `
        --remove-env-vars 'SPRING_PROFILES_ACTIVE,SPRING_MONGODB_URI'
}
Remove-Variable MongoUri

# --- Check that Cloud Run really runs the image just pushed ---
$pushed = (docker inspect --format '{{range .RepoDigests}}{{println .}}{{end}}' $Image |
    Where-Object { $_ -like "$Registry/*" } | Select-Object -First 1) -replace '^.*@', ''
$revision = gcloud run services describe $Service --region $Region --project $Project --format 'value(status.latestReadyRevisionName)'
$deployed = (gcloud run revisions describe $revision --region $Region --project $Project --format 'value(status.imageDigest)') -replace '^.*@', ''
if ($deployed -eq $pushed) {
    Write-Host "Cloud Run revision $revision runs the new image ($pushed)" -ForegroundColor Green
} else {
    Write-Warning "Cloud Run revision $revision runs $deployed, but the image just pushed is $pushed"
}

# --- Check CORS on the live service (preflight requests are not rate limited) ---
Write-Host "`n==> CORS check on $Url" -ForegroundColor Cyan
$origins = ($originsLine -replace '^allowed-origins:\s*', '').Split(',') | ForEach-Object { $_.Trim() } | Where-Object { $_ -like 'https://*' }
foreach ($origin in $origins) {
    $headers = curl.exe -s -D - -o NUL -X OPTIONS -H "Origin: $origin" -H 'Access-Control-Request-Method: GET' "$Url/scores"
    if ($headers -match [regex]::Escape("Access-Control-Allow-Origin: $origin")) {
        Write-Host "  OK    $origin" -ForegroundColor Green
    } else {
        Write-Host "  FAIL  $origin" -ForegroundColor Red
    }
}

Write-Host "`nDeployed $Image" -ForegroundColor Green
