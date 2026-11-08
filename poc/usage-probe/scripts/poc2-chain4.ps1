$s = "$PSScriptRoot\poc2.ps1"
foreach ($i in 1000,5000,10000) { & $s -Mode Lat -Thresh 60000 -Interval $i -N 5 }
foreach ($i in 1000,5000) { & $s -Mode Off -Interval $i -N 3 -OffSec 90 }
foreach ($i in 1000,5000,10000) { & $s -Mode Race -Thresh 15000 -Interval $i -N 5 }
& $s -Mode Lat -Thresh 15000 -Interval 60000 -N 5
& $s -Mode Long -Thresh 900000 -Interval 5000
"CHAIN4 DONE"
