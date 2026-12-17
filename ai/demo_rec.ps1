$Host.UI.RawUI.WindowTitle = 'AI-LAB-REC'
chcp 65001 > $null
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$py = $env:AI_PY
$ai = $env:AI_DIR
Write-Host ("HOST: " + $env:COMPUTERNAME + "    TIME: " + (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'))
Write-Host ""
& $py (Join-Path $ai 'recommend.py') 2026-12-18
