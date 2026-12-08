package com.cooplogistics.ordercoop.service;
import com.sun.net.httpserver.HttpServer;
import com.cooplogistics.ordercoop.exception.ApiException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeliveryDocumentsTests {
    @Test void readsProofsOnlyForMatchingOrderAndRoute() throws Exception {
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/deliveries/5",exchange->{
            String data=exchange.getRequestURI().getPath().endsWith("/proofs")?"[{\"livraisonId\":5}]":"{\"commandeId\":\"3\",\"tourneeId\":\"2\"}";
            byte[] bytes=data.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200,bytes.length);
            try(var out=exchange.getResponseBody()){out.write(bytes);}
        });server.start();
        try{
            var dossier=mock(CooperativeDossier.class);
            var tracking=new CooperativeDossier.Tracking(3,"REF","EN_COURS",null,2L,"LIVREE",5L,null);
            when(dossier.tracking(1L,3)).thenReturn(tracking);
            when(dossier.tracking(1L,4)).thenReturn(tracking);
            var service=new DeliveryDocuments(dossier,JsonMapper.builder().build(),URI.create("http://127.0.0.1:"+server.getAddress().getPort()));
            assertThat(service.proofs(1L,3).size()).isOne();
            assertThatThrownBy(()->service.proofs(1L,4)).isInstanceOfSatisfying(ApiException.class,e->assertThat(e.status().value()).isEqualTo(409));
        }finally{server.stop(0);}
    }
}
