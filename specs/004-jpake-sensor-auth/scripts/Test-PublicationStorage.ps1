param(
    [string]$AdbPath = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe",
    [string]$ApkPath = (Join-Path $PSScriptRoot "../../../app/build/outputs/apk/debug/app-debug.apk"),
    [string[]]$CaseFilter = @(),
    [string]$OutputPath = (Join-Path $PSScriptRoot "../evidence/storage-android.json")
)
$ErrorActionPreference = 'Stop'
$taskNamespace = [guid]::NewGuid().ToString()
$taskEvidence = [System.Collections.Generic.List[object]]::new()
$taskStarted = [System.Diagnostics.Stopwatch]::StartNew()
$taskMetadata = [ordered]@{ synthetic=$true; completed=$false; generatedAtUtc=[DateTime]::UtcNow.ToString('o'); target='dedicated-emulator'; freshNamespacePerRun=$true; fullMatrix=($CaseFilter.Count -eq 0); selectedCases=$CaseFilter; apkSha256=''; sdk=''; androidRelease=''; abi=''; checks=$taskEvidence }
function Invoke-ProbeAdb([string[]]$CommandArguments) {
    $taskOutput = @(& $AdbPath -e @CommandArguments 2>&1)
    if($LASTEXITCODE -ne 0) { throw "ADB no completó la operación de la sonda." }
    return $taskOutput
}
function Add-Check([string]$CaseName,[string]$CheckName,[bool]$Passed,$Value=$null) {
    $taskEvidence.Add([ordered]@{ case=$CaseName; check=$CheckName; passed=$Passed; value=$Value })
    Write-Output "$CaseName/$CheckName=$Passed"
    if(-not $Passed) { throw "Comprobación de sonda fallida: $CaseName/$CheckName" }
}
function Stop-ProbeApp {
    $null = Invoke-ProbeAdb @('shell','am','force-stop','com.example.wearg7')
    $taskRemaining = @(& $AdbPath -e shell pidof com.example.wearg7 2>$null)
    if(($taskRemaining -join '').Trim()) { throw 'El proceso anterior no terminó.' }
}
function Start-Probe([string]$Component,[string[]]$ExtraArguments) {
    Stop-ProbeApp
    $taskRun = [guid]::NewGuid().ToString()
    $taskArguments = @('shell','am','start','-W','-n',$Component,'--es','probe_run',$taskRun,'--es','probe_namespace',$taskNamespace) + $ExtraArguments
    $null = Invoke-ProbeAdb $taskArguments
    return $taskRun
}
function Read-Probe([string]$Run,[string]$Tag) {
    $taskLogs = @(Invoke-ProbeAdb @('logcat','-d','-v','raw','-s',"${Tag}:I",'*:S'))
    $taskPrefix = $Run + ':'
    return @($taskLogs | ForEach-Object {
        $taskLine = "$_".Trim()
        if($taskLine.StartsWith($taskPrefix)) { $taskLine.Substring($taskPrefix.Length) }
    })
}
function Wait-Probe([string]$Run,[string]$Tag,[string]$Expected) {
    $taskUntil = [System.Diagnostics.Stopwatch]::StartNew()
    while($taskUntil.Elapsed.TotalSeconds -lt 60) {
        $taskLines = @(Read-Probe $Run $Tag)
        if(@($taskLines | Where-Object { $_ -match '=FAIL$' }).Count -gt 0) {
            throw 'La sonda notificó FAIL; no se acepta un resultado anterior.'
        }
        if($taskLines -contains $Expected) { return $taskLines }
        Start-Sleep -Milliseconds 200
    }
    throw "Sin resultado nuevo de sonda: $Expected"
}
try {
    if(-not (Test-Path -LiteralPath $ApkPath)) { throw 'Falta APK debug.' }
    if(((Invoke-ProbeAdb @('shell','getprop','sys.boot_completed')) -join '').Trim() -ne '1') { throw 'El emulador no terminó de arrancar.' }
    $taskMetadata.apkSha256 = (Get-FileHash -LiteralPath $ApkPath -Algorithm SHA256).Hash.ToLowerInvariant()
    $taskMetadata.sdk = ((Invoke-ProbeAdb @('shell','getprop','ro.build.version.sdk')) -join '').Trim()
    $taskMetadata.androidRelease = ((Invoke-ProbeAdb @('shell','getprop','ro.build.version.release')) -join '').Trim()
    $taskMetadata.abi = ((Invoke-ProbeAdb @('shell','getprop','ro.product.cpu.abi')) -join '').Trim()
    $null = Invoke-ProbeAdb @('install','-r',(Resolve-Path -LiteralPath $ApkPath).Path)

    foreach($taskCase in @('positive','cancel','local','global','corrupt_new','corrupt_control','return_lost')) {
        if($CaseFilter.Count -gt 0 -and $taskCase -notin $CaseFilter) { continue }
        $taskRun = Start-Probe 'com.example.wearg7/.storage.CredentialStoreProbe' @('--es','publication_case',$taskCase)
        $taskEnd = switch($taskCase) {
            'positive' { 'B_positive_SEED=PASS' }
            'corrupt_new' { 'B_CORRUPT_NEW_PREPARED=PASS' }
            'corrupt_control' { 'B_CORRUPT_CONTROL_PREPARED=PASS' }
            default { "B_${taskCase}_RESOLUTION=PASS" }
        }
        $null = Wait-Probe $taskRun 'NEXT02_STORAGE_PROBE' $taskEnd
        Add-Check $taskCase 'real-encrypted-case' $true
        $taskRun = Start-Probe 'com.example.wearg7/.storage.CredentialStoreProbe' @('--es','publication_case',$taskCase,'--ez','publication_recover','true')
        $null = Wait-Probe $taskRun 'NEXT02_STORAGE_PROBE' "B_${taskCase}_NEW_PROCESS_RECOVERY=PASS"
        Add-Check $taskCase 'new-process-recovery' $true
    }

    foreach($taskCase in @('empty','legacy','cancel_before','disk_failure','wait_local','cancel_wait','before_commit','after_commit','during_write')) {
        if($CaseFilter.Count -gt 0 -and $taskCase -notin $CaseFilter) { continue }
        $taskRun = Start-Probe 'com.example.wearg7/.storage.CredentialPublicationFaultProbe' @('--es','fault_case',$taskCase)
        $taskEnd = switch($taskCase) {
            'empty' { 'empty_PREPARED_NOT_SELECTED=PASS' }
            'legacy' { 'legacy_LEGACY_NOT_ELEVATED=PASS' }
            'cancel_before' { 'cancel_before_NO_FINAL_WRITE=PASS' }
            'disk_failure' { 'disk_failure_PERMISSIONS_RESTORED=PASS' }
            'wait_local' { 'wait_local_LATE_HISTORICAL_ONLY=PASS' }
            'cancel_wait' { 'cancel_wait_LATE_HISTORICAL_ONLY=PASS' }
            'before_commit' { 'before_commit_BEFORE_NATIVE_COMMIT=PASS' }
            'after_commit' { 'after_commit_COMMITTED_BEFORE_RECEIPT=PASS' }
            'during_write' { 'during_write_STOP_REQUESTED=PASS' }
        }
        $taskLines = @(Wait-Probe $taskRun 'NEXT02_FAULT_PROBE' $taskEnd)
        if($taskCase -eq 'cancel_wait') {
            Add-Check $taskCase 'cancel-within-2s' ($taskLines -contains 'cancel_wait_CANCEL_WITHIN_2S=PASS')
        }
        if($taskCase -eq 'disk_failure') {
            Add-Check $taskCase 'pending-blocks-admission' ($taskLines -contains 'disk_failure_PENDING_BLOCKED=PASS')
            Add-Check $taskCase 'actual-android-commit-false' ($taskLines -contains 'disk_failure_ACTUAL_COMMIT_FALSE=PASS')
        }
        foreach($taskLine in $taskLines) {
            if($taskLine -cmatch '^([a-z_]+)_([A-Z_]+)=(\d+)$') {
                Add-Check $taskCase $Matches[2] $true ([long]$Matches[3])
            }
        }
        if($taskCase -eq 'during_write') {
            $taskProcessId = ((Invoke-ProbeAdb @('shell','pidof','com.example.wearg7')) -join '').Trim()
            if($taskProcessId -notmatch '^\d+$') { throw 'Proceso de prueba no identificable de forma única.' }
            $taskState = (Invoke-ProbeAdb @('shell','ps','-p',$taskProcessId,'-o','STAT')) -join [Environment]::NewLine
            Add-Check $taskCase 'kernel-process-stopped' ($taskState -cmatch '(?m)^T')
            $taskAndroidUser = ((Invoke-ProbeAdb @('shell','am','get-current-user')) -join '').Trim()
            if($taskAndroidUser -notmatch '^\d+$') { throw 'Usuario Android no válido.' }
            $taskXml = "/data/user_de/$taskAndroidUser/com.example.wearg7/shared_prefs/wearg7_next02_fault_${taskNamespace}_during_write_wearg7_publication_control.xml"
            $taskSize = [long](((Invoke-ProbeAdb @('shell','run-as','com.example.wearg7','stat','-c','%s',$taskXml)) -join '').Trim())
            Add-Check $taskCase 'partial-file-while-stopped' ($taskSize -gt 0 -and $taskSize -lt 32*1024*1024) $taskSize
            # Solo tras probar proceso parado Y fichero incompleto se termina.
        }
        Add-Check $taskCase 'frontier-observed' $true
        $taskRecoveryArguments = @('--es','fault_case',$taskCase,'--ez','recover','true')
        $taskRun = Start-Probe 'com.example.wearg7/.storage.CredentialPublicationFaultProbe' $taskRecoveryArguments
        $taskRecoveryLines = @(Wait-Probe $taskRun 'NEXT02_FAULT_PROBE' "${taskCase}_RESTART=PASS")
        Add-Check $taskCase 'new-process-recovery' $true
    }
    $taskMetadata.completed = $true
}
finally {
    $taskMetadata.elapsedMs = $taskStarted.ElapsedMilliseconds
    $taskResolvedOutput = [System.IO.Path]::GetFullPath($OutputPath)
    New-Item -ItemType Directory -Path ([System.IO.Path]::GetDirectoryName($taskResolvedOutput)) -Force | Out-Null
    $taskMetadata | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $taskResolvedOutput -Encoding utf8
    try { Stop-ProbeApp } catch { Write-Output 'PROBE_PROCESS_STOP_UNCONFIRMED' }
}
