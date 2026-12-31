param([ValidateSet('baseline','auto','maximum')]$variant='baseline', $round=1)
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
if ($env:MC_EULA -ne 'true'){throw 'Set MC_EULA=true after reviewing the Minecraft EULA'}
$originalLocation=Get-Location
try {
foreach($mc in '26.1.2','26.2','26.3','26.4.1'){
 Set-Location "$PSScriptRoot/build/$mc"
 $cp=@("META-INF/versions/$mc/server-$mc.jar")+(Get-ChildItem META-INF/libraries -Recurse -Filter *.jar).FullName + (Get-ChildItem fabric-loader*.jar,sponge*.jar).FullName
 javac -proc:none -cp ($cp -join [IO.Path]::PathSeparator) -d bench ../../bench/Bench.java
 Copy-Item ../../bench/*.json bench
 jar cf bench.jar -C bench .
 $dir=New-Item -ItemType Directory "bench-$variant-$round"
 Copy-Item server.jar,fabric.jar,bench.jar $dir
 if(Test-Path .fabric/server){Copy-Item .fabric $dir -Recurse}
 if(Test-Path libraries){Copy-Item libraries $dir -Recurse}
 Set-Location $dir
 New-Item -ItemType Directory mods,config | Out-Null
 if($variant -eq 'baseline'){Copy-Item "../../verify/Villager_Lullaby_2.0.0_MC$mc.jar" mods}
 else {Copy-Item "../mods/Villager_Lullaby_2.1.0_MC$mc.jar" mods}
 if($variant -eq 'maximum'){'adaptive_mode=maximum' | Set-Content config/villager-lullaby.properties}
 'eula=true' | Set-Content eula.txt
 @'
server-ip=127.0.0.1
server-port=0
level-seed=54617
level-type=minecraft:flat
generator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:grass_block","height":2}],"biome":"minecraft:plains"}
generate-structures=false
view-distance=3
simulation-distance=3
pause-when-empty-seconds=-1
'@ | Set-Content server.properties
 java -Xmx2G -XX:ActiveProcessorCount=4 '-Dfabric.addMods=bench.jar' -jar fabric.jar nogui | Tee-Object console.log | Select-String 'VLRESULT|ERROR|Exception'
 if((Select-String VLRESULT console.log).Count -ne 4){throw "Failed $mc"}
}
} finally {Set-Location $originalLocation}
