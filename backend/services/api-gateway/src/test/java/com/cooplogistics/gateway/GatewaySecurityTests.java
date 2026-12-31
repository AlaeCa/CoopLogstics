package com.cooplogistics.gateway;

import java.net.URI;
import java.net.http.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.oauth2.jwt.*;
import reactor.core.publisher.Mono;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="eureka.client.enabled=false")
class GatewaySecurityTests {
    @LocalServerPort int port;
    @MockitoBean ReactiveJwtDecoder jwtDecoder;
    private HttpResponse<Void> call(String method,String path,String token) throws Exception {
        var req=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if(token!=null)req.header("Authorization","Bearer "+token);
        return HttpClient.newHttpClient().send(req.method(method,HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.discarding());
    }
    private void roles(String...roles){
        Jwt jwt=Jwt.withTokenValue("demo").header("alg","RS256").subject("demo").claim("realm_access",Map.of("roles",List.of(roles))).build();
        when(jwtDecoder.decode("demo")).thenReturn(Mono.just(jwt));
    }
    @Test void missingBearer() throws Exception {
        var res=call("GET","/api/commandes",null);
        assertThat(res.statusCode()).isEqualTo(401);
        assertThat(res.headers().firstValue("X-Correlation-ID")).isPresent();
    }
    @Test void platformCannotPublishPeerRoutesOrActuator() throws Exception {
        roles("PLATEFORME_ADMIN");
        assertThat(call("GET","/api/tournees","demo").statusCode()).isEqualTo(403);
        assertThat(call("GET","/actuator/env","demo").statusCode()).isEqualTo(403);
    }
    @Test void driverCannotReachOrderRoutesAndMemberCannotReachDeliveries() throws Exception {
        roles("CHAUFFEUR");
        assertThat(call("GET","/api/commandes","demo").statusCode()).isEqualTo(403);
        assertThat(call("PATCH","/deliveries/1/assignment","demo").statusCode()).isEqualTo(403);
        roles("MEMBRE_COOP");
        assertThat(call("GET","/deliveries","demo").statusCode()).isEqualTo(403);
    }
    @Test void serviceAccountCannotInheritMemberWriteAccess() throws Exception {
        roles("SERVICE_TECHNIQUE","MEMBRE_COOP");
        assertThat(call("POST","/api/imports/commandes","demo").statusCode()).isEqualTo(403);
    }
}
