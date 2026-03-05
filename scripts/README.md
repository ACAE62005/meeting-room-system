# Startup Scripts

## One-click startup

```powershell
cd d:\Project\scripts
.\start-all.ps1
```

## Options

- Skip npm install check:

```powershell
.\start-all.ps1 -SkipInstall
```

- Force backend to use Maven Wrapper (mvnw.cmd):

```powershell
.\start-all.ps1 -UseMavenWrapper
```

## Start separately

```powershell
.\start-backend.ps1
.\start-frontend.ps1
```
