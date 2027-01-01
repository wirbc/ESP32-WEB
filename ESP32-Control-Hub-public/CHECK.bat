@echo off
cd /d "%~dp0"
:upload
python -m platformio run -d esp32\firmware -t upload
if not errorlevel 1 goto monitor
echo.
echo UPLOAD FAILED. Unplug the USB cable, plug it in again, close other serial programs.
echo If it stops at Connecting... hold the BOOT button.
python -m platformio device list
echo Press any key to try again.
pause >nul
goto upload
:monitor
echo.
echo UPLOAD OK. Press the EN button once, then wait for: [CLOUD] connected
timeout /t 3 >nul
python -m platformio device monitor -b 115200 --dtr 0 --rts 0
pause
