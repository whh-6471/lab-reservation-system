$Host.UI.RawUI.WindowTitle = 'AI-LAB-TRAIN'
chcp 65001 > $null
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$py = $env:AI_PY
$ai = $env:AI_DIR
Write-Host ("HOST: " + $env:COMPUTERNAME + "    TIME: " + (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'))
Write-Host ""
& $py (Join-Path $ai 'train.py')
