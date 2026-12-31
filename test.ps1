param($mc)
if ($env:MC_EULA -ne 'true') {throw 'Review the Minecraft EULA before setting MC_EULA=true'}
$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/build/$mc"
$worldName="test-$([guid]::NewGuid())"
'eula=true' | Set-Content eula.txt
@'
server-ip=127.0.0.1
server-port=0
level-type=minecraft:flat
generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:grass_block","height":2}],"biome":"minecraft:plains"}
generate-structures=false
view-distance=3
simulation-distance=3
pause-when-empty-seconds=-1
'@ | Set-Content server.properties
"level-name=$worldName" | Add-Content server.properties
function Invoke-TestServer($stage){
 $info=[Diagnostics.ProcessStartInfo]::new((Get-Command java).Source)
 $info.WorkingDirectory=(Get-Location).Path
 $info.UseShellExecute=$false
 $info.RedirectStandardInput=$true
 $info.CreateNoWindow=$true
 $extra=if($stage -eq 2){'-Dfabric.addMods=probe.jar'}
 $info.Arguments="-Xmx1400M -XX:ActiveProcessorCount=4 $extra -jar fabric.jar nogui"
 $p=[Diagnostics.Process]::Start($info)
 try {
  Start-Sleep -Seconds 3
  for($i=0;$i -lt 75;$i++){
   if($p.HasExited){throw "failed startup $mc"}
   if((Test-Path logs/latest.log) -and (Select-String 'Done \(' logs/latest.log -Quiet)){break}
   Start-Sleep -Seconds 1
  }
  if($i -eq 75){throw 'Startup timed out'}
  $writer=$p.StandardInput
  $writer.AutoFlush=$true
  $writer.WriteLine('villagerlullaby status')
  $writer.WriteLine('villagerlullaby reload')
  if($stage -eq 1){
   $writer.WriteLine('forceload add 0 0')
   Start-Sleep -Seconds 2
   $writer.WriteLine('fill 0 99 0 15 99 15 emerald_block')
   $i=0
   foreach($type in 'snow','desert','plains','taiga','savanna','jungle','swamp'){
    $x=1.5+2*$i++
    foreach($z in 3,7,12){
     $writer.WriteLine("summon villager $x 100 $z.5 {VillagerData:{type:'minecraft:$type',profession:'minecraft:librarian',level:2},Xp:10}")
    }
   }
  }
  if($stage -eq 2){
   Start-Sleep -Seconds 7
   $writer.WriteLine('fill 0 99 0 15 99 15 emerald_block')
  }
  Start-Sleep -Seconds 2
  $writer.WriteLine('villagerlullaby performance')
  $writer.WriteLine('villagerlullaby hotspots')
  $writer.WriteLine('villagerlullaby adaptive maximum')
  $writer.WriteLine('villagerlullaby adaptive auto')
  $writer.WriteLine('villagerlullaby stats')
  $writer.WriteLine('execute positioned 1 100 3 run villagerlullaby inspect')
  if($stage -eq 3){
   $writer.WriteLine('summon villager 5.5 100 1.5 {Tags:["pushcheck"],Motion:[0.25d,0d,0d]}')
   Start-Sleep -Seconds 1
   $writer.WriteLine('data get entity @e[tag=pushcheck,limit=1] Pos')
   $writer.WriteLine('execute at @e[tag=pushcheck] run villagerlullaby inspect')
  }
  $writer.WriteLine('stop')
  if(!$p.WaitForExit(30000)){throw 'shutdown'}
  Copy-Item logs/latest.log "stage$stage.log"
  foreach($pattern in @('emerald stasis: 21','AI rate: suspended','Configuration reloaded','AI skipped','total 21','MAXIMUM','Villager Lullaby 2.1.0')){
   if(!(Select-String $pattern logs/latest.log -Quiet)){throw "$mc missing $pattern"}
  }
  if($stage -eq 3 -and !(Select-String 'Position: 6, 100, 1' logs/latest.log -Quiet)){throw 'motion'}
  if($stage -eq 2 -and (Select-String 'PASS ' logs/latest.log).Count -ne 4){throw 'probe'}
  if(Select-String '/ERROR|AssertionError' logs/latest.log -Quiet){throw 'server error'}
 } finally {if(!$p.HasExited){$p.StandardInput.WriteLine('stop')}}
}
1..3 | ForEach-Object {Invoke-TestServer $_}
"PASS $mc"
