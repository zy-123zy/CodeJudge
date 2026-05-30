Set-Location $PSScriptRoot
foreach($line in Get-Content .env) {
  if($line -match '^([A-Z_]+)=(.*)$') { [Environment]::SetEnvironmentVariable($Matches[1],$Matches[2],'Process') }
}
foreach($line in Get-Content oj-local.properties) {
  if($line -match '^spring\.datasource\.(url|username|password)=(.*)$') {
    [Environment]::SetEnvironmentVariable('SPRING_DATASOURCE_' + $Matches[1].ToUpper(), $Matches[2], 'Process')
  }
}
$env:SPRING_DATA_REDIS_HOST='127.0.0.1'
$env:SPRING_DATA_REDIS_PORT='16379'
$env:SPRING_DATA_REDIS_PASSWORD=$env:REDIS_PASSWORD
$env:SPRING_RABBITMQ_LISTENER_SIMPLE_ACKNOWLEDGE_MODE='manual'
$env:SPRING_RABBITMQ_HOST='127.0.0.1'
$env:SPRING_RABBITMQ_PORT='15673'
$env:SPRING_RABBITMQ_USERNAME=$env:RABBITMQ_USER
$env:SPRING_RABBITMQ_PASSWORD=$env:RABBITMQ_PASS
$env:SPRING_ELASTICSEARCH_URIS='http://127.0.0.1:19200'
$env:SERVER_ADDRESS='127.0.0.1'
$env:ALIYUN_OSS_ENDPOINT='http://127.0.0.1:19000'
$env:ALIYUN_OSS_ACCESS_KEY_ID='localplaceholder'
$env:ALIYUN_OSS_ACCESS_KEY_SECRET='localplaceholder'
$env:ALIYUN_OSS_BUCKET_NAME='hoj-local'
$env:OJ_SECURITY_INTERNAL_TOKEN=$env:JWT_SECRET




java -Xmx512m -jar oj-app/target/oj-app.jar
