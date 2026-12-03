param([string]$BaseUrl = 'http://127.0.0.1:8084')
$ErrorActionPreference = 'Stop'
function Invoke-JsonPost([string]$Path, $Value) {
    Invoke-RestMethod -Method Post -Uri ($BaseUrl + $Path) -ContentType 'application/json' -Body ($Value | ConvertTo-Json -Depth 8)
}
$demoTag = 'DEMO-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' + [guid]::NewGuid().ToString('N').Substring(0,6)
$coop = Invoke-JsonPost '/api/cooperatives' @{nom=$demoTag;ice=$demoTag;ville='Rabat';statut='DEMO'}
$origine = Invoke-JsonPost '/api/adresses' @{libelle=($demoTag + ' origine');ville='Rabat';latitude=34.020882;longitude=-6.841650}
$destination = Invoke-JsonPost '/api/adresses' @{libelle=($demoTag + ' destination');ville='Casablanca';latitude=33.573110;longitude=-7.589843}
$commande = Invoke-JsonPost '/api/commandes' @{
    cooperativeId=$coop.id;adresseOrigineId=$origine.id;adresseDestinationId=$destination.id
    colis=@(
        @{designation=($demoTag + ' colis A');poids=[decimal]'1.125';volume=[decimal]'0.100'},
        @{designation=($demoTag + ' colis B');poids=[decimal]'2.250';volume=[decimal]'0.025';fragile=$true}
    )
}
if ($commande.poidsTotal -ne [decimal]'3.375' -or $commande.volumeTotal -ne [decimal]'0.125') { throw 'Incorrect totals' }
$detail = Invoke-RestMethod -Uri ($BaseUrl + '/api/commandes/' + $commande.id + '?cooperativeId=' + $coop.id)
$simulation = Invoke-RestMethod -Uri ($BaseUrl + '/api/commandes/' + $commande.id + '/simulation?cooperativeId=' + $coop.id)
$health = Invoke-RestMethod -Uri ($BaseUrl + '/actuator/health')
$openapi = Invoke-RestMethod -Uri ($BaseUrl + '/v3/api-docs')
$swagger = Invoke-WebRequest -UseBasicParsing -Uri ($BaseUrl + '/swagger-ui/index.html')
[pscustomobject]@{demo=$demoTag;cooperativeId=$coop.id;commandeId=$commande.id;reference=$commande.reference;poidsTotal=$commande.poidsTotal;volumeTotal=$commande.volumeTotal;colis=$detail.colis.Count;health=$health.status;openapi=$openapi.openapi;swagger=$swagger.StatusCode;simulationCommandeId=$simulation.commandeId} | ConvertTo-Json
# Demo records are intentionally retained. No deletion or database reset.
