package com.cooplogistics.ordercoop.messaging;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.*;
import java.util.*;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service @Profile("events")
public class TrackingConsumer {
    private static final Set<String> STATES=Set.of("EN_ATTENTE","EN_COURS","LIVREE","ECHEC");
    private final JdbcTemplate db;
    private final ObjectMapper json;
    public TrackingConsumer(JdbcTemplate db,ObjectMapper json){this.db=db;this.json=json;}

    @RabbitListener(queues=RabbitTopology.ROUTE_QUEUE) @Transactional
    public void route(Message message){
        var event=parse(message,"RouteAssigned");
        if(!first(RabbitTopology.ROUTE_QUEUE,event))return;
        long route=id(event.get("tourneeId"));
        var ids=event.get("commandeIds");
        require(ids!=null && ids.isArray() && ids.size()>0 && ids.size()<=1000);
        SortedSet<Long> orders=new TreeSet<>();
        ids.forEach(n->orders.add(id(n)));
        OffsetDateTime time=time(event,false);
        for(long order:orders){
            var old=locked(order);
            if(old==null){insertRoute(order,route,time);continue;}
            if(time==null){require(route==old.route);continue;}
            if(old.routeTime!=null && time.isBefore(old.routeTime))continue;
            if(old.deliveryTime!=null && time.isBefore(old.deliveryTime) && old.route!=route)continue;
            if(old.route==route){
                db.update("update order_tracking set route_at=?, synced_at=clock_timestamp() where commande_id=?",time,order);
            }else{
                require(!time.isEqual(old.routeTime==null?OffsetDateTime.MIN:old.routeTime));
                require(old.deliveryTime==null || time.isAfter(old.deliveryTime));
                db.update("update order_tracking set tournee_id=?,route_at=?,livraison_id=null,statut_livraison=null,delivery_at=null,synced_at=clock_timestamp() where commande_id=?",route,time,order);
            }
        }
    }
    @RabbitListener(queues=RabbitTopology.DELIVERY_QUEUE) @Transactional
    public void delivery(Message message){
        var event=parse(message,"DeliveryStatusChanged");
        if(!first(RabbitTopology.DELIVERY_QUEUE,event))return;
        long order=id(event.get("commandeId")),route=id(event.get("tourneeId")),delivery=id(event.get("livraisonId"));
        String status=event.path("nouveauStatut").asString("");
        require(STATES.contains(status) && STATES.contains(event.path("ancienStatut").asString("")));
        var time=time(event,true);
        var old=locked(order);
        if(old==null)insertRoute(order,route,null);
        else{
            if(old.routeTime!=null && time.isBefore(old.routeTime) || old.deliveryTime!=null && time.isBefore(old.deliveryTime))return;
            require(old.route==route && (old.delivery==null || old.delivery==delivery));
            if("LIVREE".equals(old.status) || "ECHEC".equals(old.status))require(status.equals(old.status));
            if(old.deliveryTime!=null && time.isEqual(old.deliveryTime)){require(status.equals(old.status));return;}
        }
        db.update("update order_tracking set livraison_id=?,statut_livraison=?,delivery_at=?,synced_at=clock_timestamp() where commande_id=?",delivery,status,time,order);
    }
    private JsonNode parse(Message message,String type){
        require(message.getBody().length<=128*1024);
        JsonNode event=json.readTree(message.getBody());
        require(event!=null && event.isObject());
        if(event.has("eventType"))require(type.equals(event.get("eventType").asString("")));
        if(event.has("schemaVersion"))require(event.get("schemaVersion").isIntegralNumber() && event.get("schemaVersion").asInt()==1);
        return event;
    }
    private boolean first(String consumer,JsonNode event){
        var node=event.get("eventId");
        require(node!=null && node.isString() && !node.asString().isBlank() && node.asString().length()<=160);
        String id=node.asString();
        // PostgreSQL normalizes JSON object member order before hashing.
        String canonical=db.queryForObject("select ?::jsonb::text",String.class,event.toString());
        String hash;
        try{hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
        int inserted=db.update("insert into order_processed_event(consumer,event_id,fingerprint) values(?,?,?) on conflict do nothing",consumer,id,hash);
        if(inserted==0)require(hash.equals(db.queryForObject("select fingerprint from order_processed_event where consumer=? and event_id=?",String.class,consumer,id)));
        return inserted==1;
    }
    private record Snapshot(long route,OffsetDateTime routeTime,Long delivery,OffsetDateTime deliveryTime,String status){}
    private Snapshot locked(long order){
        require(!db.queryForList("select id from commande where id=? for update",Long.class,order).isEmpty());
        return db.query("select * from order_tracking where commande_id=?",(r,i)->new Snapshot(r.getLong("tournee_id"),
            r.getObject("route_at",OffsetDateTime.class),r.getObject("livraison_id",Long.class),
            r.getObject("delivery_at",OffsetDateTime.class),r.getString("statut_livraison")),order).stream().findFirst().orElse(null);
    }
    private void insertRoute(long order,long route,OffsetDateTime time){
        db.update("insert into order_tracking(commande_id,tournee_id,route_at) values(?,?,?)",order,route,time);
    }
    private static long id(JsonNode n){
        require(n!=null && (n.isString() || n.isIntegralNumber()));
        String value=n.asString();
        require(value.matches("[1-9][0-9]{0,18}"));
        return Long.parseLong(value);
    }
    private static OffsetDateTime time(JsonNode event,boolean mandatory){
        if(!event.has("occurredAt")){require(!mandatory);return null;}
        return Instant.parse(event.get("occurredAt").asString()).truncatedTo(java.time.temporal.ChronoUnit.MICROS).atOffset(ZoneOffset.UTC);
    }
    private static void require(boolean valid){if(!valid)throw new IllegalArgumentException("Inconsistent event");}
}
