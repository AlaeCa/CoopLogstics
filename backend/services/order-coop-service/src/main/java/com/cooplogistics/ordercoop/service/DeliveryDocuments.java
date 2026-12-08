package com.cooplogistics.ordercoop.service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import com.cooplogistics.ordercoop.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class DeliveryDocuments {
    private final CooperativeDossier dossier;
    private final ObjectMapper json;
    private final URI base;
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    public DeliveryDocuments(CooperativeDossier dossier,ObjectMapper json,@Value("${delivery.internal-uri:http://127.0.0.1:8094}") URI base){
        this.dossier=dossier;this.json=json;this.base=base;
    }
    public JsonNode proofs(Long coop,long order){
        var tracking=dossier.tracking(coop,order);
        if(tracking.livraisonId()==null)throw ApiException.notFound("Livraison synchronisée");
        String path="/deliveries/"+tracking.livraisonId();
        JsonNode d=get(path);
        if(!Long.toString(order).equals(d.path("commandeId").asString("")) ||
           !tracking.tourneeId().toString().equals(d.path("tourneeId").asString("")))throw ApiException.conflict("Livraison incohérente");
        JsonNode result=get(path+"/proofs");
        if(!result.isArray())throw unavailable();
        for(JsonNode p:result)if(p.path("livraisonId").asLong(-1)!=tracking.livraisonId())throw ApiException.conflict("Preuve incohérente");
        return result;
    }
    private JsonNode get(String path){
        try{
            var request=HttpRequest.newBuilder(base.resolve(path)).timeout(Duration.ofSeconds(4)).GET().build();
            var response=client.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()==404)throw ApiException.notFound("Document Delivery");
            if(response.statusCode()!=200)throw unavailable();
            return json.readTree(response.body());
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw unavailable();}
        catch(java.io.IOException|tools.jackson.core.JacksonException e){throw unavailable();}
    }
    private ApiException unavailable(){return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"Documents Delivery indisponibles");}
}
