$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$apk = "C:\Users\rahul\OneDrive\Desktop\TRACE-BlackBox.apk"

Write-Host "Waiting for physical Android device to connect..."
$found = $false
for ($i = 0; $i -lt 30; $i++) {
    $devices = & $adb devices
    $physicalDevice = $devices | Where-Object { $_ -match "\bdevice\b" -and $_ -notmatch "emulator" }
    if ($physicalDevice) {
        $devId = ($physicalDevice.Trim() -split "\s+")[0]
        Write-Host "Detected physical device: $devId"
        Write-Host "Installing TRACE ($apk)..."
        & $adb -s $devId install -r $apk
        Write-Host "Launching TRACE on device..."
        & $adb -s $devId shell am start -n com.trace.blackbox/.presentation.MainActivity
        $found = $true
        break
    }
    Start-Sleep -Seconds 2
}

if (-not $found) {
    Write-Host "Timeout waiting for physical device."
}

