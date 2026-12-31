$ErrorActionPreference='Stop'
$root=(Get-Location).Path; $local=Join-Path $root '.local'; New-Item -ItemType Directory -Path $local -Force|Out-Null
$names=@('KEYCLOAK_DEMO_ADMIN_PASSWORD','KEYCLOAK_DEMO_USER_A_PASSWORD','KEYCLOAK_DEMO_USER_B_PASSWORD','KEYCLOAK_DEMO_DRIVER_PASSWORD','KEYCLOAK_BOOTSTRAP_PASSWORD')
function Get-LocalCredential([string]$name){$file=Join-Path $local ($name+'.clixml');if(Test-Path $file){try{return Import-Clixml -LiteralPath $file}catch{}};$random=[guid]::NewGuid().ToString('N')+[guid]::NewGuid().ToString('N');$credential=[pscredential]::new($name,(ConvertTo-SecureString $random -AsPlainText -Force));$credential|Export-Clixml -LiteralPath $file;$random=$null;return $credential}
foreach($name in $names){$null=Get-LocalCredential $name}
$template=Get-Content (Join-Path $root 'keycloak/realm-cooplogistics.template.json') -Raw
foreach($name in $names[0..3]){$cred=Get-LocalCredential $name;$plain=[Net.NetworkCredential]::new('', $cred.Password).Password;$json=ConvertTo-Json -InputObject $plain -Compress;$template=$template.Replace('${'+$name+'}',$json);$plain=$null;$cred=$null}
$realm=Join-Path $local 'realm-cooplogistics.json';[IO.File]::WriteAllText($realm,$template,[Text.UTF8Encoding]::new($false));$template=$null
$boot=Get-LocalCredential 'KEYCLOAK_BOOTSTRAP_PASSWORD';$plain=[Net.NetworkCredential]::new('', $boot.Password).Password
$image='quay.io/keycloak/keycloak:26.4.7';$images=docker image ls --format '{{.Repository}}:{{.Tag}}';if($images -notcontains $image){docker pull $image;if($LASTEXITCODE -ne 0){throw 'Keycloak image pull failed'}}
$existing=docker ps -a --filter 'name=cooplogistics-keycloak' --format '{{.Names}}';if($existing -notcontains 'cooplogistics-keycloak'){$realmMount=(Join-Path $local 'realm-cooplogistics.json').Replace('\','/');docker run -d --name cooplogistics-keycloak --restart unless-stopped -p 127.0.0.1:8180:8080 -e KC_BOOTSTRAP_ADMIN_USERNAME=kcadmin -e "KC_BOOTSTRAP_ADMIN_PASSWORD=$plain" --mount "type=bind,source=$realmMount,target=/opt/keycloak/data/import/realm-cooplogistics.json,readonly" $image start-dev --import-realm;if($LASTEXITCODE -ne 0){throw 'Keycloak start failed'}}else{$running=docker ps --filter 'name=cooplogistics-keycloak' --format '{{.Names}}';if($running -notcontains 'cooplogistics-keycloak'){$null=docker start cooplogistics-keycloak;if($LASTEXITCODE -ne 0){throw 'Keycloak start failed'}}}
$ready=$false;for($i=0;$i -lt 60;$i++){try{$null=Invoke-RestMethod -Uri 'http://127.0.0.1:8180/realms/cooplogistics/.well-known/openid-configuration' -TimeoutSec 3;$ready=$true;break}catch{Start-Sleep -Seconds 2}};if(!$ready){throw 'Keycloak realm did not become ready'}
$admin=Invoke-RestMethod -Method Post -Uri 'http://127.0.0.1:8180/realms/master/protocol/openid-connect/token' -Body @{grant_type='password';client_id='admin-cli';username='kcadmin';password=$plain}
$headers=@{Authorization='Bearer '+$admin.access_token}
# The public client must include the authenticated subject in its access token.
$realmAdmin='http://127.0.0.1:8180/admin/realms/cooplogistics'
$frontend=(Invoke-RestMethod -Headers $headers -Uri "$realmAdmin/clients?clientId=cooplogistics-frontend")[0]
$mapperUrl="$realmAdmin/clients/$($frontend.id)/protocol-mappers/models"
$mappers=Invoke-RestMethod -Headers $headers -Uri $mapperUrl
if ($mappers.protocolMapper -notcontains 'oidc-sub-mapper') {
    $subjectMapper=@{name='order-member-subject';protocol='openid-connect';protocolMapper='oidc-sub-mapper';config=@{'access.token.claim'='true'}} | ConvertTo-Json
    $null=Invoke-RestMethod -Method Post -Headers $headers -Uri $mapperUrl -ContentType 'application/json' -Body $subjectMapper
}
$serviceClient=(Invoke-RestMethod -Headers $headers -Uri 'http://127.0.0.1:8180/admin/realms/cooplogistics/clients?clientId=cooplogistics-service' | Select-Object -First 1)
$serviceAccount=Invoke-RestMethod -Headers $headers -Uri "http://127.0.0.1:8180/admin/realms/cooplogistics/clients/$($serviceClient.id)/service-account-user"
$role=Invoke-RestMethod -Headers $headers -Uri 'http://127.0.0.1:8180/admin/realms/cooplogistics/roles/SERVICE_TECHNIQUE'
$assigned=Invoke-RestMethod -Headers $headers -Uri "http://127.0.0.1:8180/admin/realms/cooplogistics/users/$($serviceAccount.id)/role-mappings/realm"
if($assigned.name -notcontains 'SERVICE_TECHNIQUE'){$roleJson=ConvertTo-Json -InputObject @($role) -Depth 5 -Compress;$null=Invoke-RestMethod -Method Post -Headers $headers -ContentType 'application/json' -Body $roleJson -Uri "http://127.0.0.1:8180/admin/realms/cooplogistics/users/$($serviceAccount.id)/role-mappings/realm";$roleJson=$null}
$mapped=Invoke-RestMethod -Headers $headers -Uri "http://127.0.0.1:8180/admin/realms/cooplogistics/clients/$($serviceClient.id)/scope-mappings/realm"
if($mapped.name -notcontains 'SERVICE_TECHNIQUE'){$roleJson=ConvertTo-Json -InputObject @($role) -Depth 5 -Compress;$null=Invoke-RestMethod -Method Post -Headers $headers -ContentType 'application/json' -Body $roleJson -Uri "http://127.0.0.1:8180/admin/realms/cooplogistics/clients/$($serviceClient.id)/scope-mappings/realm";$roleJson=$null}
$plain=$null;$boot=$null;$admin=$null;$headers=$null
Write-Output 'Keycloak running on loopback port 8180. Credentials remain local and are not printed.'
