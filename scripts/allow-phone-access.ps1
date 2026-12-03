# Requires an elevated PowerShell. Opens the backend only to the trusted LAN.
# This script is optional and never changes the active Windows network profile.
#Requires -RunAsAdministrator

$ErrorActionPreference = "Stop"
$ruleName = "AprendoIAJugando-Backend-Private-LAN"
$ports = @(8761, 8081, 8082, 8083)

$existingRule = Get-NetFirewallRule -Name $ruleName -ErrorAction SilentlyContinue
if ($existingRule) {
    if ($existingRule.Enabled -contains "False") {
        $existingRule | Set-NetFirewallRule -Enabled True
    }
    Write-Host "La regla de acceso LAN del backend ya está instalada."
    exit 0
}

New-NetFirewallRule `
    -Name $ruleName `
    -DisplayName "Aprendo IA Jugando - backend en red privada" `
    -Description "Permite que teléfonos de la subred local alcancen Eureka y los microservicios durante desarrollo." `
    -Direction Inbound `
    -Action Allow `
    -Protocol TCP `
    -LocalPort $ports `
    -RemoteAddress LocalSubnet `
    -Profile Private | Out-Null

Write-Host "Acceso LAN habilitado para puertos $($ports -join ', ') en la subred local y perfil privado."
