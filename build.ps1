param([ValidateSet('26.1.2','26.2','26.3','26.4.1')]$mc='26.4.1')
$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
Set-Location (New-Item -ItemType Directory "$PSScriptRoot/build/$mc" -Force)
if(Test-Path 'mods/Villager_Lullaby_2.0.0_*.jar'){throw 'Use a fresh build directory'}
$manifest=Invoke-RestMethod https://piston-meta.mojang.com/mc/game/version_manifest_v2.json
$info=Invoke-RestMethod ($manifest.versions | Where-Object id -eq $mc).url
Invoke-WebRequest $info.downloads.server.url -OutFile server.jar
if((Get-FileHash server.jar -Algorithm SHA1).Hash -ne $info.downloads.server.sha1){throw 'Server checksum mismatch'}
Invoke-WebRequest "https://meta.fabricmc.net/v2/versions/loader/$mc/0.20.1/2.0.1/server/jar" -OutFile fabric.jar
jar xf server.jar META-INF/versions META-INF/libraries
foreach($dep in 'fabric-loader/0.20.1/fabric-loader-0.20.1.jar','sponge-mixin/0.17.5+mixin.0.8.7/sponge-mixin-0.17.5+mixin.0.8.7.jar'){
 Invoke-WebRequest "https://maven.fabricmc.net/net/fabricmc/$dep" -OutFile (Split-Path $dep -Leaf)
}
$cp=@("META-INF/versions/$mc/server-$mc.jar")+(Get-ChildItem META-INF/libraries -Recurse -Filter *.jar).FullName + (Get-ChildItem fabric-loader*.jar,sponge*.jar).FullName
$src=(Get-ChildItem ../../src -Recurse -Filter *.java).FullName
if($mc -eq '26.4.1'){$src=@($src | Where-Object {$_ -notlike '*CommandManagerMixin.java'}) + '../../mc264/CommandManagerMixin.java'}
$sep=[IO.Path]::PathSeparator
$d=New-Item -ItemType Directory ([guid]::NewGuid().ToString())
javac -proc:none -encoding UTF-8 -cp ($cp -join $sep) -d $d.FullName $src
Copy-Item ../../src/main/resources/* $d
(Get-Content "$d/fabric.mod.json" -Raw).Replace('26.4.1',$mc) | Set-Content "$d/fabric.mod.json" -Encoding utf8NoBOM
New-Item -ItemType Directory mods -Force | Out-Null
jar cf "mods/Villager_Lullaby_2.1.0_MC$mc.jar" -C $d.FullName .
javac -proc:none -cp (($cp + $d.FullName) -join $sep) -d probe ../../probe/Probe.java
Copy-Item ../../probe/*.json probe
jar cf probe.jar -C probe .
