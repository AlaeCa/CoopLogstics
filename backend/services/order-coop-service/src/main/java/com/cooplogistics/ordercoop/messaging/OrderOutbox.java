package com.cooplogistics.ordercoop.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import tools.jackson.databind.ObjectMapper;

@Component
public class OrderOutbox {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    public OrderOutbox(JdbcTemplate db,ObjectMapper json){this.db=db;this.json=json;}

    @Transactional(propagation=Propagation.MANDATORY)
    public void created(long order,long coop,BigDecimal kg,BigDecimal volume){
        UUID id=UUID.randomUUID();
        String body=json.writeValueAsString(Map.of("eventId",id.toString(),"eventType","OrderCreated","schemaVersion",1,
            "occurredAt",Instant.now().toString(),"commandeId",Long.toString(order),"cooperativeId",Long.toString(coop),
            "poidsKg",kg.toPlainString(),"volumeM3",volume.toPlainString()));
        db.update("insert into order_outbox(event_id,event_type,aggregate_id,payload) values(?,'OrderCreated',?,?::jsonb)",id,order,body);
    }
}
