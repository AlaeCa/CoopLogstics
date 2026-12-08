package com.cooplogistics.ordercoop;

import com.cooplogistics.ordercoop.service.ReferenceGenerator;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import com.cooplogistics.ordercoop.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
class OrderCoopApiTests {
    @Container static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17.7")
            .withDatabaseName("order_coop_api_test").withUsername("test").withPassword("ephemeral-test-only");
    @DynamicPropertySource static void database(DynamicPropertyRegistry p) {
        p.add("spring.datasource.url",POSTGRES::getJdbcUrl);
        p.add("spring.datasource.username",POSTGRES::getUsername);
        p.add("spring.datasource.password",POSTGRES::getPassword);
    }
    @LocalServerPort int port;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean ReferenceGenerator references;
    @MockitoSpyBean CooperativeAuthorizationService access;
    @MockitoBean JwtDecoder jwtDecoder;
    String testSubject;
    final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    final JsonMapper json=JsonMapper.builder().build();
    long cooperativeId;
    long adresseId;
    String ice;

    record Result(int status, JsonNode body, String raw, String location, String contentType) {}
    Result request(String method, String path, String body) throws Exception {
        return requestAs(testSubject,method,path,body);
    }
    Result requestAs(String token, String method, String path, String body) throws Exception {
        var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(Duration.ofSeconds(30));
        builder.header("Content-Type","application/json");
        builder.header("Authorization","Bearer "+token);
        builder.method(method,body==null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        var response=http.send(builder.build(),HttpResponse.BodyHandlers.ofString());
        String contentType=response.headers().firstValue("content-type").orElse("");
        JsonNode parsed=contentType.contains("json") ? json.readTree(response.body()) : null;
        return new Result(response.statusCode(),parsed,response.body(),response.headers().firstValue("location").orElse(""),contentType);
    }
    @BeforeEach void fixture() throws Exception {
        String adminSubject="test-admin-"+UUID.randomUUID();
        testSubject=adminSubject+".PLATEFORME_ADMIN";
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String raw=invocation.getArgument(0); String[] parts=raw.split("\\.",2); String subject=parts[0];
            java.util.List<String> roles=parts.length==1 || parts[1].isBlank()?java.util.List.of():java.util.Arrays.asList(parts[1].split(","));
            return Jwt.withTokenValue(subject).header("alg","none").issuer("http://localhost:8180/realms/cooplogistics")
                    .subject(subject).audience(java.util.List.of("order-coop-api")).issuedAt(java.time.Instant.now().minusSeconds(30))
                    .expiresAt(java.time.Instant.now().plusSeconds(300)).claim("realm_access",java.util.Map.of("roles",roles)).build();
        });
        jdbc.update("insert into utilisateur (keycloak_id, cooperative_id, nom, email, role, actif) values (?, null, 'Demo', ?, 'PLATEFORME_ADMIN', true)",adminSubject,adminSubject+"@test.invalid");
        ice="DEMO-"+UUID.randomUUID().toString().substring(0,20);
        Result coop=request("POST","/api/cooperatives",cooperativeBody(ice));
        assertThat(coop.status()).isEqualTo(201);
        cooperativeId=coop.body().get("id").asLong();
        Result address=request("POST","/api/adresses", """
                {"libelle":"DEMO depot", "ville":"Rabat", "latitude":34.020882, "longitude":-6.841650}
                """);
        assertThat(address.status()).isEqualTo(201);
        adresseId=address.body().get("id").asLong();
    }
    String cooperativeBody(String identity) {
        return "{\"nom\":\"DEMO cooperative\",\"ice\":\""+identity+"\",\"statut\":\"DEMO\"}";
    }
    String order(long coop, String parcels) {
        return "{\"cooperativeId\":"+coop+",\"adresseOrigineId\":"+adresseId+
                ",\"adresseDestinationId\":"+adresseId+",\"colis\":"+parcels+"}";
    }
    String parcels() { return """
            [{"designation":"DEMO colis 1","poids":1.125,"volume":0.100},
             {"designation":"DEMO colis 2","poids":2.250,"volume":0.025,"fragile":true}]
            """; }
    Result create() throws Exception { return request("POST","/api/commandes",order(cooperativeId,parcels())); }
    long count(String table) { return jdbc.queryForObject("select count(*) from "+table,Long.class); }

    private String member(long coop) {
        String subject="p6-"+UUID.randomUUID();
        jdbc.update("insert into utilisateur(keycloak_id,cooperative_id,nom,email,role) values(?,?,'Demo','test@example.invalid','MEMBRE_COOP')",subject,coop);
        return subject+".MEMBRE_COOP";
    }
    private HttpResponse<String> upload(String token,String format,byte[] bytes) throws Exception {
        return multipart(token,format,bytes,"/api/imports/commandes?format="+format);
    }
    private HttpResponse<String> multipart(String token,String format,byte[] bytes,String path) throws Exception {
        String b="p6-"+UUID.randomUUID();
        var out=new java.io.ByteArrayOutputStream();
        out.write(("--"+b+"\r\nContent-Disposition: form-data; name=\"fichier\"; filename=\"orders."+format+"\"\r\nContent-Type: application/octet-stream\r\n\r\n").getBytes());
        out.write(bytes);out.write(("\r\n--"+b+"--\r\n").getBytes());
        var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path))
            .header("Authorization","Bearer "+token).header("Content-Type","multipart/form-data; boundary="+b)
            .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray())).build();
        return http.send(req,HttpResponse.BodyHandlers.ofString());
    }
    private byte[] file(String format,String... lines) throws Exception {
        var rows=new java.util.ArrayList<String>();
        rows.add(String.join(",",com.cooplogistics.ordercoop.service.OrderImportReader.HEADER));rows.addAll(java.util.List.of(lines));
        if(format.equals("csv")) return String.join("\n",rows).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        try(var book=new org.apache.poi.xssf.usermodel.XSSFWorkbook();var out=new java.io.ByteArrayOutputStream()){
            var sheet=book.createSheet("Commandes");
            for(int i=0;i<rows.size();i++){
                var row=sheet.createRow(i);var cols=rows.get(i).split(",");
                for(int j=0;j<cols.length;j++)row.createCell(j).setCellValue(cols[j]);
            }
            book.write(out);return out.toByteArray();
        }
    }
    @ParameterizedTest @ValueSource(strings={"csv","xlsx"})
    void importsAreAtomicAndIdempotent(String format) throws Exception {
        String token=member(cooperativeId);
        String row="A,P1,"+adresseId+","+adresseId+",Carton,2.5,0.4,true,false";
        long eventsBefore=count("order_outbox");
        long before=count("commande");
        var bad=upload(token,format,file(format,row,row.replace("A,P1","B,P2").replace("2.5","-1")));
        assertThat(bad.statusCode()).isEqualTo(400);assertThat(bad.body()).contains("Ligne 3");
        assertThat(count("order_outbox")).isEqualTo(eventsBefore);
        assertThat(count("commande")).isEqualTo(before);
        assertThat(upload(token,format,file(format,row,row)).statusCode()).isEqualTo(400);
        byte[] valid=file(format,row,row.replace("P1","P2"));
        var first=upload(token,format,valid);assertThat(first.statusCode()).as(first.body()).isEqualTo(200);
        assertThat(json.readTree(first.body()).get(0).get("created").asBoolean()).isTrue();
        assertThat(json.readTree(upload(token,format,valid).body()).get(0).get("created").asBoolean()).isFalse();
        assertThat(upload(token,format,file(format,row.replace("0.4","1.2"))).statusCode()).isEqualTo(409);
        assertThat(count("commande")).isEqualTo(before+1);
        assertThat(count("order_outbox")).isEqualTo(eventsBefore+1);
        assertThat(upload(token,format,new byte[]{1,2,3}).statusCode()).isEqualTo(400);
    }
    @Test void claimsInvoicesAndWindowsRespectOwnership() throws Exception {
        long id=create().body().get("id").asLong();
        String token=member(cooperativeId);
        long other=request("POST","/api/cooperatives",cooperativeBody("P6-"+UUID.randomUUID().toString().substring(0,10))).body().get("id").asLong();
        String foreign=member(other);
        String payload="{\"commandeId\":"+id+",\"type\":\"CASSE\",\"description\":\"Carton endommage\"}";
        assertThat(requestAs(foreign,"POST","/api/reclamations",payload).status()).isEqualTo(404);
        var opened=requestAs(token,"POST","/api/reclamations",payload);
        assertThat(opened.status()).isEqualTo(201);
        String claim="/api/reclamations/"+opened.body().get("id").asLong();
        assertThat(requestAs(foreign,"GET",claim,null).status()).isEqualTo(404);
        assertThat(requestAs(token,"GET",claim,null).status()).isEqualTo(200);
        assertThat(requestAs(token,"GET","/api/reclamations?statut=OUVERTE",null).body().get("totalElements").asLong()).isEqualTo(1);
        String decision="{\"statut\":\"RESOLUE\"}";
        assertThat(requestAs(token,"PATCH",claim+"/statut",decision).status()).isEqualTo(403);
        assertThat(request("PATCH",claim+"/statut?cooperativeId="+cooperativeId,decision).status()).isEqualTo(200);
        Long bill=jdbc.queryForObject("insert into facture(commande_id,cooperative_id,numero,date_emission,montant_total,statut_paiement) values(?,?,?,current_date,10,'TEST') returning id",Long.class,id,cooperativeId,UUID.randomUUID().toString());
        assertThat(requestAs(token,"GET","/api/factures/"+bill,null).status()).isEqualTo(200);
        assertThat(requestAs(foreign,"GET","/api/factures/"+bill,null).status()).isEqualTo(404);
        assertThat(requestAs(token,"GET",claim+"/decision",null).body().get("statut").asString()).isEqualTo("RESOLUE");
        assertThat(requestAs(token,"GET","/api/factures/"+bill+"/document",null).status()).isEqualTo(200);
        assertThat(requestAs(foreign,"GET","/api/factures/"+bill+"/document",null).status()).isEqualTo(404);
        jdbc.update("insert into order_tracking(commande_id,tournee_id) values(?,?)",id,id);
        jdbc.update("insert into order_finalized_share values(?,1,?,?,10,'MAD',?,now())","test-"+id,id,cooperativeId,UUID.randomUUID());
        assertThat(requestAs(token,"GET","/api/factures/ventilation/"+id,null).status()).isEqualTo(409);
        String window="{\"collecteDebut\":\"2026-12-10T09:00:00+01:00\",\"collecteFin\":\"2026-12-10T10:00:00+01:00\",\"livraisonDebut\":\"2026-12-10T11:00:00Z\",\"livraisonFin\":\"2026-12-10T12:00:00Z\"}";
        String path="/api/commandes/"+id;
        assertThat(requestAs(token,"PUT",path+"/creneaux",window.replace("12:00:00Z","08:00:00Z")).status()).isEqualTo(400);
        assertThat(requestAs(token,"PUT",path+"/creneaux",window).status()).isEqualTo(200);
        assertThat(requestAs(token,"GET",path+"/suivi",null).body().get("creneaux").isObject()).isTrue();
    }
    @Test void privateDocumentsAreAtomic() throws Exception {
        long order=create().body().get("id").asLong();
        String token=member(cooperativeId);
        long other=request("POST","/api/cooperatives",cooperativeBody("P9-"+UUID.randomUUID().toString().substring(0,10))).body().get("id").asLong();
        String foreign=member(other);
        var claim=requestAs(token,"POST","/api/reclamations","{\"commandeId\":"+order+",\"type\":\"TEST\",\"description\":\"DEMO phase 9\"}");
        String base="/api/reclamations/"+claim.body().get("id").asLong()+"/justificatifs";
        var out=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(1,1,1),"png",out);
        byte[] data=out.toByteArray();
        assertThat(multipart(token,"png",new byte[]{1,2,3},base).statusCode()).isEqualTo(400);
        assertThat(multipart(foreign,"png",data,base).statusCode()).isEqualTo(404);
        var saved=multipart(token,"png",data,base);
        assertThat(saved.statusCode()).as(saved.body()).isEqualTo(201);
        String path=base+"/"+json.readTree(saved.body()).get("id").asString();
        var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).header("Authorization","Bearer "+token).build();
        assertThat(http.send(req,HttpResponse.BodyHandlers.ofByteArray()).body()).isEqualTo(data);
        assertThat(requestAs(foreign,"GET",path,null).status()).isEqualTo(404);
        long before=count("justificatif");
        jdbc.execute("create function fail_p9() returns trigger language plpgsql as $$ begin raise exception 'test'; end $$");
        jdbc.execute("create trigger fail_p9 before insert on justificatif_objet for each row execute function fail_p9()");
        try{
            assertThat(multipart(token,"png",data,base).statusCode()).isEqualTo(500);
            assertThat(count("justificatif")).isEqualTo(before);
        }finally{jdbc.execute("drop trigger fail_p9 on justificatif_objet");jdbc.execute("drop function fail_p9()");}
    }
    @Test void createsDetailsAndExactServerTotals() throws Exception {
        Result result=create();
        assertThat(result.status()).as(result.raw()).isEqualTo(201);
        assertThat(result.body().get("poidsTotal").decimalValue()).isEqualByComparingTo("3.375");
        assertThat(result.body().get("volumeTotal").decimalValue()).isEqualByComparingTo("0.125");
        assertThat(result.body().get("statut").asText()).isEqualTo("EN_ATTENTE");
        assertThat(result.body().get("colis").size()).isEqualTo(2);
        assertThat(result.body().get("reference").asText()).startsWith("CMD-");
        assertThat(result.body().get("colis").get(0).get("codeSuivi").asText()).startsWith("COL-");
        Result detail=request("GET",result.location(),null);
        assertThat(detail.status()).isEqualTo(200);
        assertThat(detail.body().get("colis").size()).isEqualTo(2);
        assertThat(detail.body().get("adresseOrigine").get("id").asLong()).isEqualTo(adresseId);
    }
    @Test void generatesDistinctReferencesAndTrackingCodes() throws Exception {
        Result one=create(), two=create();
        assertThat(one.status()).isEqualTo(201); assertThat(two.status()).isEqualTo(201);
        assertThat(one.body().get("reference")).isNotEqualTo(two.body().get("reference"));
        assertThat(one.body().get("colis").get(0).get("codeSuivi")).isNotEqualTo(one.body().get("colis").get(1).get("codeSuivi"));
        assertThat(one.body().get("colis").get(0).get("codeSuivi")).isNotEqualTo(two.body().get("colis").get(0).get("codeSuivi"));
    }
    @ParameterizedTest @ValueSource(strings={"[]", "null", "[null]",
            "[{\"designation\":\"bad\",\"poids\":0,\"volume\":0}]",
            "[{\"designation\":\"bad\",\"poids\":1.1234,\"volume\":0}]",
            "[{\"designation\":\"\",\"poids\":1,\"volume\":0}]"})
    void invalidParcelsLeaveNoWrites(String body) throws Exception {
        long orders=count("commande"), packages=count("colis");
        Result result=request("POST","/api/commandes",order(cooperativeId,body));
        assertThat(result.status()).isEqualTo(400);
        assertThat(result.contentType()).contains("application/problem+json");
        assertThat(count("commande")).isEqualTo(orders);
        assertThat(count("colis")).isEqualTo(packages);
    }
    @Test void databaseFailureAfterOrderInsertRollsBackOrderAndFirstParcel() throws Exception {
        String duplicate="DEMO-DUP-"+UUID.randomUUID();
        doReturn(duplicate).when(references).colis();
        long orders=count("commande"), packages=count("colis");
        Result result=create(); // Second parcel violates UNIQUE after the first insert.
        assertThat(result.status()).isEqualTo(409);
        assertThat(count("commande")).isEqualTo(orders);
        assertThat(count("colis")).isEqualTo(packages);
        assertThat(result.raw()).doesNotContain("SQLException","insert into","stackTrace",duplicate);
    }
    @Test void missingCooperativeReturns404() throws Exception {
        long before=count("commande");
        assertThat(request("POST","/api/commandes",order(Long.MAX_VALUE,parcels())).status()).isEqualTo(404);
        assertThat(count("commande")).isEqualTo(before);
    }
    @Test void filtersPaginationAndDetailsByCooperative() throws Exception {
        Result first=create(); create();
        Result other=request("POST","/api/cooperatives",cooperativeBody("DEMO-"+UUID.randomUUID().toString().substring(0,20)));
        long otherId=other.body().get("id").asLong();
        assertThat(request("POST","/api/commandes",order(otherId,parcels())).status()).isEqualTo(201);
        Result page=request("GET","/api/commandes?cooperativeId="+cooperativeId+"&size=1&page=0",null);
        assertThat(page.status()).isEqualTo(200);
        assertThat(page.body().get("totalElements").asLong()).isEqualTo(2);
        assertThat(page.body().get("content").size()).isEqualTo(1);
        assertThat(page.body().get("content").get(0).get("cooperativeId").asLong()).isEqualTo(cooperativeId);
        long id=first.body().get("id").asLong();
        assertThat(request("GET","/api/commandes/"+id+"?cooperativeId="+otherId,null).status()).isEqualTo(404);
        assertThat(request("PATCH","/api/commandes/"+id+"/statut?cooperativeId="+otherId,"{\"statut\":\"ANNULEE\"}").status()).isEqualTo(404);
        assertThat(request("GET","/api/commandes?cooperativeId="+cooperativeId+"&statut=LIVREE",null).body().get("totalElements").asLong()).isZero();
    }
    @Test void acceptsAllowedTransitionsRejectsSkippedAndTerminalTransitions() throws Exception {
        Result created=create(); String path="/api/commandes/"+created.body().get("id").asLong()+"/statut?cooperativeId="+cooperativeId;
        assertThat(request("PATCH",path,"{\"statut\":\"LIVREE\"}").status()).isEqualTo(409);
        assertThat(request("PATCH",path,"{\"statut\":\"EN_COURS\"}").status()).isEqualTo(200);
        assertThat(request("PATCH",path,"{\"statut\":\"EN_COURS\"}").status()).isEqualTo(200);
        assertThat(request("PATCH",path,"{\"statut\":\"LIVREE\"}").status()).isEqualTo(200);
        assertThat(request("PATCH",path,"{\"statut\":\"ANNULEE\"}").status()).isEqualTo(409);
        assertThat(request("PATCH",path,"{\"statut\":\"UNKNOWN\"}").status()).isEqualTo(400);
    }
    @Test void exportsExactSimulationContract() throws Exception {
        Result created=create();
        Result result=request("GET","/api/commandes/"+created.body().get("id").asLong()+"/simulation?cooperativeId="+cooperativeId,null);
        assertThat(result.status()).isEqualTo(200);
        assertThat(result.body().get("commandeId")).isEqualTo(created.body().get("id"));
        assertThat(result.body().get("poidsCharge").decimalValue()).isEqualByComparingTo("3.375");
        assertThat(result.body().get("origineLatitude").decimalValue()).isEqualByComparingTo("34.020882");
        assertThat(result.body().get("destinationLongitude").decimalValue()).isEqualByComparingTo("-6.841650");
    }
    @Test void rejectsDuplicateIceAndSupportsCooperativeUpdate() throws Exception {
        assertThat(request("POST","/api/cooperatives",cooperativeBody(ice)).status()).isEqualTo(409);
        Result updated=request("PUT","/api/cooperatives/"+cooperativeId,cooperativeBody(ice).replace("DEMO cooperative","DEMO modifiee"));
        assertThat(updated.status()).isEqualTo(200);
        assertThat(request("GET","/api/cooperatives/"+cooperativeId,null).body().get("nom").asText()).isEqualTo("DEMO modifiee");
        assertThat(request("GET","/api/cooperatives?size=1",null).body().get("content").size()).isEqualTo(1);
    }
    @Test void invalidCoordinatesAndPaginationReturn400() throws Exception {
        assertThat(request("POST","/api/adresses","{\"libelle\":\"DEMO\",\"ville\":\"Rabat\",\"latitude\":91,\"longitude\":0}").status()).isEqualTo(400);
        assertThat(request("POST","/api/adresses","{\"libelle\":\"DEMO\",\"ville\":\"Rabat\",\"latitude\":34}").status()).isEqualTo(400);
        assertThat(request("GET","/api/commandes?cooperativeId="+cooperativeId+"&size=101",null).status()).isEqualTo(400);
        assertThat(request("GET","/api/commandes?cooperativeId="+cooperativeId+"&page=-1",null).status()).isEqualTo(400);
        assertThat(request("GET","/api/commandes",null).status()).isEqualTo(400);
        assertThat(request("POST","/api/commandes","{bad-json").status()).isEqualTo(400);
    }
    @Test void hidesUnexpectedExceptionDetails() throws Exception {
        doThrow(new IllegalStateException("SECRET-sentinel-do-not-expose")).when(references).commande();
        Result result=create();
        assertThat(result.status()).isEqualTo(500);
        assertThat(result.body().get("incidentId").asText()).isNotBlank();
        assertThat(result.raw()).doesNotContain("SECRET","IllegalStateException","stackTrace");
    }
    @Test void rejectsClientOwnedTotalsAndReferences() throws Exception {
        String body=order(cooperativeId,parcels());
        body=body.substring(0,body.length()-1)+",\"poidsTotal\":999,\"reference\":\"CLIENT\"}";
        long before=count("commande");
        assertThat(request("POST","/api/commandes",body).status()).isEqualTo(400);
        assertThat(count("commande")).isEqualTo(before);
    }
    @Test void validThenInvalidParcelLeavesNoPartialOrder() throws Exception {
        long before=count("commande"), packages=count("colis");
        String items="[{\"designation\":\"valid\",\"poids\":1,\"volume\":0},{\"designation\":\"invalid\",\"poids\":-1,\"volume\":0}]";
        assertThat(request("POST","/api/commandes",order(cooperativeId,items)).status()).isEqualTo(400);
        assertThat(count("commande")).isEqualTo(before);
        assertThat(count("colis")).isEqualTo(packages);
    }
    @Test void centralAccessPolicyCanDenyHttpRequestsIndependentlyOfClientId() throws Exception {
        doThrow(new ApiException(HttpStatus.FORBIDDEN,"Access denied")).when(access).requireCooperative(cooperativeId);
        assertThat(create().status()).isEqualTo(403);
        assertThat(request("GET","/api/commandes?cooperativeId="+cooperativeId,null).status()).isEqualTo(403);
    }
    @Test void missingAddressAndUnavailableCoordinatesAreReported() throws Exception {
        String body=order(cooperativeId,parcels()).replace("\"adresseDestinationId\":"+adresseId,"\"adresseDestinationId\":"+Long.MAX_VALUE);
        assertThat(request("POST","/api/commandes",body).status()).isEqualTo(404);
        Result noGps=request("POST","/api/adresses","{\"libelle\":\"DEMO sans GPS\",\"ville\":\"Rabat\"}");
        long original=adresseId;
        adresseId=noGps.body().get("id").asLong();
        Result created=create();
        assertThat(created.status()).isEqualTo(201);
        assertThat(request("GET","/api/commandes/"+created.body().get("id").asLong()+"/simulation?cooperativeId="+cooperativeId,null).status()).isEqualTo(409);
        adresseId=original;
    }
    @Test void actuatorOpenApiAndSwaggerWorkOverHttp() throws Exception {
        assertThat(request("GET","/actuator/health",null).body().get("status").asText()).isEqualTo("UP");
        Result api=request("GET","/v3/api-docs",null);
        assertThat(api.status()).isEqualTo(200);
        assertThat(api.body().get("paths").has("/api/commandes")).isTrue();
        assertThat(api.body().get("components").get("schemas").has("CommandeRequest")).isTrue();
        assertThat(request("GET","/swagger-ui/index.html",null).status()).isEqualTo(200);
    }

    @Test void rejectsRequestsWithoutBearerToken() throws Exception {
        var response=http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/commandes")).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(401);
    }
    @Test void rejectsInvalidTokenAndInsufficientRole() throws Exception {
        when(jwtDecoder.decode("invalid-token")).thenThrow(new org.springframework.security.oauth2.jwt.JwtException("invalid"));
        assertThat(requestAs("invalid-token","GET","/api/commandes",null).status()).isEqualTo(401);
        assertThat(requestAs("no-role-user.","GET","/api/commandes",null).status()).isEqualTo(403);
        assertThat(requestAs("no-role-user.","POST","/api/cooperatives",cooperativeBody("DEMO-UNAUTH-"+UUID.randomUUID())).status()).isEqualTo(403);
        assertThat(requestAs("no-role-user.","PUT","/api/cooperatives/"+cooperativeId,cooperativeBody("DEMO-UNAUTH-UPDATE")).status()).isEqualTo(403);
    }
    @Test void membershipIsResolvedFromSubjectAndPagedQueriesStayInsideItsCooperative() throws Exception {
        long secondCooperative=requestAs(testSubject,"POST","/api/cooperatives",cooperativeBody("DEMO-"+UUID.randomUUID().toString().substring(0,20))).body().get("id").asLong();
        String memberA="member-a-"+UUID.randomUUID(), memberB="member-b-"+UUID.randomUUID();
        jdbc.update("insert into utilisateur (keycloak_id, cooperative_id, nom, email, role, actif) values (?, ?, 'A', ?, 'MEMBRE_COOP', true)",memberA,cooperativeId,memberA+"@test.invalid");
        jdbc.update("insert into utilisateur (keycloak_id, cooperative_id, nom, email, role, actif) values (?, ?, 'B', ?, 'MEMBRE_COOP', true)",memberB,secondCooperative,memberB+"@test.invalid");
        String machine="machine-"+UUID.randomUUID();
        jdbc.update("insert into utilisateur (keycloak_id, cooperative_id, nom, email, role, actif) values (?, ?, 'Machine', ?, 'SERVICE_TECHNIQUE', true)",machine,cooperativeId,machine+"@test.invalid");
        Result own=requestAs(memberA+".MEMBRE_COOP","POST","/api/commandes",order(cooperativeId,parcels()));
        assertThat(own.status()).isEqualTo(201);
        assertThat(own.body().get("cooperativeId").asLong()).isEqualTo(cooperativeId);
        assertThat(requestAs(memberA+".MEMBRE_COOP","POST","/api/commandes",order(secondCooperative,parcels())).status()).isEqualTo(403);
        assertThat(requestAs(memberA+".MEMBRE_COOP","POST","/api/cooperatives",cooperativeBody("DEMO-MEMBER-"+UUID.randomUUID())).status()).isEqualTo(403);
        assertThat(requestAs(memberA+".MEMBRE_COOP","PUT","/api/cooperatives/"+cooperativeId,cooperativeBody("DEMO-MEMBER-UPDATE")).status()).isEqualTo(403);
        assertThat(requestAs(machine+".SERVICE_TECHNIQUE","GET","/api/cooperatives/"+cooperativeId,null).status()).isEqualTo(200);
        assertThat(requestAs(machine+".SERVICE_TECHNIQUE","PUT","/api/cooperatives/"+cooperativeId,cooperativeBody("DEMO-MACHINE-UPDATE")).status()).isEqualTo(403);
        assertThat(requestAs(machine+".SERVICE_TECHNIQUE","POST","/api/cooperatives",cooperativeBody("DEMO-MACHINE-CREATE")).status()).isEqualTo(403);
        assertThat(requestAs(memberA+".MEMBRE_COOP","GET","/api/commandes?cooperativeId="+secondCooperative,null).status()).isEqualTo(403);
        Result page=requestAs(memberA+".MEMBRE_COOP","GET","/api/commandes?cooperativeId="+cooperativeId+"&page=0&size=10",null);
        assertThat(page.status()).isEqualTo(200);
        assertThat(page.body().get("content")).allSatisfy(item -> assertThat(item.get("cooperativeId").asLong()).isEqualTo(cooperativeId));
        String inactive="inactive-"+UUID.randomUUID();
        jdbc.update("insert into utilisateur (keycloak_id, cooperative_id, nom, email, role, actif) values (?, ?, 'Off', ?, 'MEMBRE_COOP', false)",inactive,cooperativeId,inactive+"@test.invalid");
        assertThat(requestAs(inactive+".MEMBRE_COOP","GET","/api/cooperatives/"+cooperativeId,null).status()).isEqualTo(403);
        assertThat(requestAs(memberA+".MEMBRE_COOP","GET","/api/commandes/"+own.body().get("id").asLong()+"?cooperativeId="+cooperativeId,null).status()).isEqualTo(200);
        assertThat(requestAs(memberA+".MEMBRE_COOP","GET","/api/commandes/"+own.body().get("id").asLong()+"/simulation?cooperativeId="+cooperativeId,null).status()).isEqualTo(200);
        assertThat(requestAs(memberB+".MEMBRE_COOP","GET","/api/commandes/"+own.body().get("id").asLong()+"?cooperativeId="+secondCooperative,null).status()).isEqualTo(404);
        assertThat(requestAs(memberB+".MEMBRE_COOP","GET","/api/commandes/"+own.body().get("id").asLong()+"/simulation?cooperativeId="+secondCooperative,null).status()).isEqualTo(404);
    }
}
