---
name: facturitas-verify
description: >-
  Use this skill when building, starting, restarting, or smoke-testing the
  Facturitas v2.0 Spring Boot backend and React/Vite frontend on Windows
  (JDK 21, PostgreSQL, live API checks, bundle verification, and impeccable audit).
---

# Facturitas — Build, Run & Verification Runbook

## 1. Backend (Gradle 8.7 + JDK 21 + PostgreSQL)

Always set `JAVA_HOME` explicitly to JDK 21 before running Gradle or the boot JAR:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
cd d:\Proyectos\facturitas\backend
.\gradlew.bat test bootJar
```

Start the compiled JAR (PostgreSQL local: user `postgres`, password `postgres`, DB `factura_arca`, schema `model`, Flyway `V1`–`V8`):

```powershell
$jar = Get-ChildItem d:\Proyectos\facturitas\backend\build\libs\*.jar |
  Where-Object { $_.Name -notlike "*-plain.jar" } |
  Select-Object -First 1 -ExpandProperty FullName
& "C:\Program Files\Java\jdk-21.0.12.1\bin\java.exe" -jar $jar
```

## 2. Live API Smoke Checks (PowerShell 5.1)

Always pass `-UseBasicParsing` to `Invoke-WebRequest` in Windows PowerShell 5.1 to avoid hanging on IE DOM parsing, and chain commands with `;` (never `&&`).

```powershell
Invoke-WebRequest -UseBasicParsing http://localhost:8080/actuator/health
$login = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" `
  -Method Post -ContentType "application/json" `
  -Body '{"usuario":"admin","clave":"admin123"}'
$h = @{ Authorization = "Bearer $($login.token)" }
Invoke-RestMethod -Uri "http://localhost:8080/api/auditoria?size=5" -Headers $h
```

Seed accounts by role (`V2` + `V4`):
- `admin` / `admin123` (`ADMIN`)
- `encargado` / `facturador123` (`ENCARGADO`)
- `facturador` / `facturador123` (`FACTURADOR`)
- `contador` / `facturador123` (`CONTADOR`)

## 3. Frontend Build, Chunk Check & UI Audit

```powershell
cd d:\Proyectos\facturitas\frontend
npm run build
npx --yes impeccable detect src --json
```

Verification criteria:
- `npm run build` exits `0` with zero TypeScript errors and zero Vite large-chunk warnings (routes stay lazy-loaded via `React.lazy`).
- `impeccable detect src --json` returns `[]` (0 findings).
