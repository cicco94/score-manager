# One-time setup: lets the Score Manager on Cloud Run push its metrics to Grafana Cloud (OTLP).
# Asks for the Grafana Cloud token (glc_..., scope metrics:write), stores "Basic" credentials in
# Secret Manager and wires them into the Cloud Run service. The token is never written to the repo.
# Usage, in PowerShell:   .\setup-grafana-otlp.ps1     then deploy with .\deploy.ps1
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$Project    = 'score-manager-516407'
$Region     = 'europe-west1'
$Service    = 'score-manager'
$Secret     = 'grafana-otlp-auth'
$InstanceId = '1953370'   # Grafana Cloud stack instance id (not a secret)

function Invoke-Step([string]$Title, [scriptblock]$Command) {
    Write-Host "`n==> $Title" -ForegroundColor Cyan
    & $Command
    if ($LASTEXITCODE -ne 0) { throw "Step failed: $Title" }
}

$secure = Read-Host 'Grafana Cloud token (glc_...)' -AsSecureString
$bstr   = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try   { $token = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
if (-not $token.StartsWith('glc_')) { throw 'This does not look like a Grafana Cloud token (glc_...)' }
$auth = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${InstanceId}:$token"))
Remove-Variable token

Invoke-Step 'Enable Secret Manager' { gcloud services enable secretmanager.googleapis.com --project $Project }

$ErrorActionPreference = 'Continue'   # "not found" is an expected answer here, not an error
gcloud secrets describe $Secret --project $Project 2>&1 | Out-Null
$secretExists = ($LASTEXITCODE -eq 0)
$ErrorActionPreference = 'Stop'

# --data-file from a temp file: piping in PowerShell would add a newline to the value
$tmp = New-TemporaryFile
try {
    [IO.File]::WriteAllText($tmp.FullName, $auth)
    if ($secretExists) {
        Invoke-Step "Add a new version of secret $Secret" { gcloud secrets versions add $Secret --data-file $tmp.FullName --project $Project }
    } else {
        Invoke-Step "Create secret $Secret" { gcloud secrets create $Secret --data-file $tmp.FullName --replication-policy automatic --project $Project }
    }
} finally {
    Remove-Item $tmp.FullName -Force
    Remove-Variable auth
}

$sa = gcloud run services describe $Service --region $Region --project $Project --format 'value(spec.template.spec.serviceAccountName)'
if (-not $sa) {
    $number = gcloud projects describe $Project --format 'value(projectNumber)'
    $sa = "$number-compute@developer.gserviceaccount.com"   # Cloud Run default runtime account
}
Invoke-Step "Let $sa read the secret" {
    gcloud secrets add-iam-policy-binding $Secret --project $Project --member "serviceAccount:$sa" --role roles/secretmanager.secretAccessor --condition None
}

Invoke-Step 'Wire the secret into Cloud Run and enable the export' {
    gcloud run services update $Service --region $Region --project $Project --update-secrets "GRAFANA_OTLP_AUTH=${Secret}:latest" --update-env-vars GRAFANA_OTLP_ENABLED=true
}

Write-Host "`nDone. Now deploy the new code with .\deploy.ps1" -ForegroundColor Green
