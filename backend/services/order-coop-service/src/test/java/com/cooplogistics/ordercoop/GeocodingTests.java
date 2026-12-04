package com.cooplogistics.ordercoop;
import com.cooplogistics.ordercoop.service.NominatimGeocoder;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.net.InetSocketAddress;
import java.time.Duration;
import static org.assertj.core.api.Assertions.*;
class GeocodingTests {
    @Test void providerCoordinatesAndUnavailableResponse() throws Exception {
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        var status=new java.util.concurrent.atomic.AtomicInteger(200);
        server.createContext("/search",exchange->{
            byte[] data="[{\"lat\":\"34.01\",\"lon\":\"-6.8\"}]".getBytes();
            exchange.sendResponseHeaders(status.get(),data.length);
            try(var stream=exchange.getResponseBody()){stream.write(data);}
        });
        server.start();
        try{
            var geo=new NominatimGeocoder("http://127.0.0.1:"+server.getAddress().getPort()+"/search",Duration.ofSeconds(2),JsonMapper.builder().build());
            assertThat(geo.search("Rabat").latitude()).isEqualByComparingTo("34.01");
            status.set(503);
            assertThatThrownBy(()->geo.search("Rabat")).isInstanceOfSatisfying(ApiException.class,e->assertThat(e.status().value()).isEqualTo(503));
        }finally{server.stop(0);}
    }
}
