@echo off
setlocal
cd /d "%~dp0"
git rev-parse --show-toplevel >nul 2>&1 || (echo Put this BAT inside the Kotoba repository first.& goto end)
for /f "delims=" %%i in ('git rev-parse --show-toplevel') do cd /d "%%i"
for /f "delims=" %%i in ('git status --porcelain --untracked-files=no') do (echo Commit or stash tracked local changes first.& goto end)
git remote get-url origin || goto end
echo This script fetches the existing UI branch and applies its changes locally without committing or pushing.
choice /C YN /M "Continue"
if errorlevel 2 goto end
git fetch origin fix/ui-consistency-foundation || goto end
git fetch origin develop || goto end
git switch develop || goto end
git merge --ff-only origin/develop || goto end
git switch -c local/ui-polish || goto end
rem Use the explicitly fetched UI branch, not FETCH_HEAD from develop.
git fetch origin fix/ui-consistency-foundation || goto end
for /f %%i in ('git merge-base HEAD FETCH_HEAD') do set BASE=%%i
git diff --binary %BASE% FETCH_HEAD > "%TEMP%\kotoba-ui.patch" || goto end
git apply --check "%TEMP%\kotoba-ui.patch" || goto end
git apply "%TEMP%\kotoba-ui.patch" || goto end
git status --short
echo Local changes ready. Review and build in Android Studio. No commit or push performed.
:end
pause
