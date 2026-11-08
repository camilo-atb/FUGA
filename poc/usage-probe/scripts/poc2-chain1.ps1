$s = "$PSScriptRoot\poc2.ps1"
foreach ($i in 250,1000,2000,5000,10000,15000,30000,60000) { & $s -Mode Lat -Thresh 15000 -Interval $i -N 10 }
"CHAIN1 DONE"
