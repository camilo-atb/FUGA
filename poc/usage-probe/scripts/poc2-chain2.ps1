$s = "$PSScriptRoot\poc2.ps1"
foreach ($i in 1000,5000,10000,30000) { & $s -Mode Lat -Thresh 60000 -Interval $i -N 5 }
foreach ($i in 1000,5000,10000) { & $s -Mode Off -Interval $i -N 3 -OffSec 90 }
foreach ($i in 1000,5000,10000) { & $s -Mode Race -Thresh 15000 -Interval $i -N 5 }
"CHAIN2 DONE"
