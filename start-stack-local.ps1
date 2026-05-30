Set-Location $PSScriptRoot
mvn -B -pl oj-app -am package '-Dmaven.test.skip=true'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
& "$PSScriptRoot/start-app-local.ps1"
