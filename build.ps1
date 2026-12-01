param([switch]$SkipTests)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$javacPath = (Get-Command javac -ErrorAction Stop).Source
$ErrorActionPreference = 'Continue'
$javaHomeLine = & java -XshowSettings:properties -version 2>&1 | Select-String 'java.home ='
$ErrorActionPreference = 'Stop'
$jdkRoot = ($javaHomeLine.ToString() -split '=',2)[1].Trim()
$javacPath = Join-Path $jdkRoot 'bin/javac.exe'
$jarPath = Join-Path $jdkRoot 'bin/jar.exe'
$javadocPath = Join-Path $jdkRoot 'bin/javadoc.exe'
New-Item -ItemType Directory -Force bin,build/test-classes,dist,docs/api,lib,resources | Out-Null
$sources = @(Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object FullName)
& $javacPath --release 17 -encoding UTF-8 -cp "lib/*" -d bin $sources
if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed' }
Copy-Item -Path (Join-Path $PSScriptRoot 'resources/*') -Destination bin -Recurse -Force
& $jarPath --create --file dist/UnivDash.jar --main-class univdash.Main -C bin .
if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed' }
$apiOptions = @()
if (Test-Path -LiteralPath 'docs/api-overview.html') {
    $apiOptions = @('-overview','docs/api-overview.html','--add-stylesheet','docs/api-style.css','-windowtitle','UnivDash API')
}
& $javadocPath -quiet -encoding UTF-8 -charset UTF-8 -docencoding UTF-8 '-Xdoclint:all,-missing' -notimestamp @apiOptions -d docs/api $sources
if ($LASTEXITCODE -ne 0) { throw 'Javadoc failed' }
if ((-not $SkipTests) -and (Test-Path -LiteralPath 'src/test/java')) {
    $tests = @(Get-ChildItem src/test/java -Recurse -Filter *.java | ForEach-Object FullName)
    & $javacPath --release 17 -encoding UTF-8 -cp bin -d build/test-classes $tests
    if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
    & java -ea -cp 'bin;build/test-classes' univdash.RegressionTests
    if ($LASTEXITCODE -ne 0) { throw 'Tests failed' }
}
Write-Host 'Build complete: dist/UnivDash.jar'
