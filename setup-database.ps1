<#
.SYNOPSIS
    Crée la base PostgreSQL colisflow_db et vérifie les identifiants du backend ColisFlow.
.EXAMPLE
    .\setup-database.ps1 -DbPassword "votre_mot_de_passe_postgres"
.EXAMPLE
    $env:DB_PASSWORD = "votre_mot_de_passe_postgres"; .\setup-database.ps1
#>
param(
    [string] $DbHost = '127.0.0.1',
    [string] $DbPort = '5432',
    [string] $DbUser = 'postgres',
    [string] $DbName = 'colisflow_db',
    [string] $DbPassword = $env:DB_PASSWORD
)

$ErrorActionPreference = 'Stop'

if (-not $DbPassword) {
    $secure = Read-Host "Mot de passe PostgreSQL pour l'utilisateur '$DbUser'" -AsSecureString
    $DbPassword = [System.Net.NetworkCredential]::new('', $secure).Password
}

$psql = (Get-Command psql -ErrorAction SilentlyContinue).Source
if (-not $psql) {
    $candidate = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
    if (Test-Path $candidate) { $psql = $candidate }
}
if (-not $psql) {
    throw "psql introuvable. Installez PostgreSQL 18 ou ajoutez son dossier 'bin' au PATH."
}

$env:PGPASSWORD = $DbPassword
try {
    $test = & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -tAc 'SELECT 1' 2>&1
    if ($LASTEXITCODE -ne 0 -or $test -ne '1') {
        throw "Connexion impossible à PostgreSQL ($DbUser@$DbHost`:$DbPort) : $test"
    }

    $exists = & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$DbName'"
    if ($exists -eq '1') {
        Write-Host "La base '$DbName' existe déjà." -ForegroundColor Green
    } else {
        & $psql -h $DbHost -p $DbPort -U $DbUser -d postgres -c "CREATE DATABASE $DbName;" | Out-Null
        Write-Host "Base '$DbName' créée." -ForegroundColor Green
    }

    Write-Host ''
    Write-Host 'Configurez maintenant le mot de passe pour le backend :' -ForegroundColor Cyan
    Write-Host "  `$env:DB_PASSWORD = '$($DbPassword -replace "'","''")'" -ForegroundColor White
    Write-Host '  cd backend; .\mvnw.cmd spring-boot:run' -ForegroundColor White
    Write-Host ''
    Write-Host 'Flyway appliquera automatiquement V1__init_schema.sql et V2__seed_data.sql.' -ForegroundColor DarkGray
}
finally {
    Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}
