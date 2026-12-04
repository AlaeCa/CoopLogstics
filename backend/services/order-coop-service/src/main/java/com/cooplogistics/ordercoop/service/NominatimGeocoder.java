package com.cooplogistics.ordercoop.service;
import com.cooplogistics.ordercoop.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.math.BigDecimal;

@Component
public class NominatimGeocoder implements Geocoder {
    private final String endpoint;
    private final Duration timeout;
    private final HttpClient client;
    private final ObjectMapper json;
    public NominatimGeocoder(@Value("${order-coop.geo.endpoint:}") String endpoint,
            @Value("${order-coop.geo.timeout:PT3S}") Duration timeout,ObjectMapper json){
        this.endpoint=endpoint;this.timeout=timeout;this.json=json;
        this.client=HttpClient.newBuilder().connectTimeout(timeout).build();
    }
    public Coordinates search(String address){
        if(endpoint.isBlank())throw unavailable();
        var uri=URI.create(endpoint+"?format=jsonv2&limit=1&q="+URLEncoder.encode(address,StandardCharsets.UTF_8));
        if("nominatim.openstreetmap.org".equalsIgnoreCase(uri.getHost()))
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Configurer une instance privée pour les adresses clients");
        var request=HttpRequest.newBuilder(uri).timeout(timeout).header("User-Agent","CoopLogistics-Order/1").GET().build();
        try{
            var response=client.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()!=200)throw unavailable();
            var root=json.readTree(response.body());
            if(!root.isArray())throw unavailable();
            if(root.isEmpty()) throw ApiException.notFound("Coordonnées");
            var first=root.get(0);
            var lat=new BigDecimal(first.get("lat").asString());
            var lon=new BigDecimal(first.get("lon").asString());
            if(lat.abs().compareTo(BigDecimal.valueOf(90))>0 || lon.abs().compareTo(BigDecimal.valueOf(180))>0)throw unavailable();
            return new Coordinates(lat,lon);
        }catch(ApiException e){throw e;}catch(InterruptedException e){Thread.currentThread().interrupt();throw unavailable();}
        catch(Exception e){throw unavailable();}
    }
    private ApiException unavailable(){return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Géocodage indisponible");}
}
