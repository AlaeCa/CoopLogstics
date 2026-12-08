package com.cooplogistics.ordercoop.messaging;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Profile("events")
public class OutboxPublisher {
    private final RabbitTemplate rabbit;
    private final JdbcTemplate db;
    public OutboxPublisher(RabbitTemplate rabbit,JdbcTemplate db){this.rabbit=rabbit;this.db=db;}
    private record Item(UUID id,String body){}
    @Scheduled(fixedDelayString="${order.events.poll-ms:500}") @Transactional
    public void publishNext(){
        var ready=db.query("""
            select event_id,payload::text from order_outbox where state='PENDING' and next_attempt<=now()
            order by next_attempt,created_at limit 1 for update skip locked
            """,(r,i)->new Item(r.getObject(1,UUID.class),r.getString(2)));
        if(ready.isEmpty())return;
        Item item=ready.getFirst();
        var correlation=new CorrelationData(UUID.randomUUID().toString());
        var msg=MessageBuilder.withBody(item.body().getBytes(StandardCharsets.UTF_8))
            .setContentType("application/json").setDeliveryMode(MessageDeliveryMode.PERSISTENT)
            .setMessageId(item.id().toString()).build();
        String error;
        try{
            rabbit.send(RabbitTopology.EVENTS,"order.created",msg,correlation);
            var confirm=correlation.getFuture().get(5,TimeUnit.SECONDS);
            error=!confirm.ack()?"NACK":correlation.getReturned()!=null?"UNROUTED":null;
        }catch(InterruptedException e){Thread.currentThread().interrupt();error="INTERRUPTED";}
        catch(Exception e){error="BROKER_UNAVAILABLE_OR_CONFIRM_TIMEOUT";}
        if(error==null){
            db.update("update order_outbox set state='PUBLISHED',attempts=attempts+1,published_at=clock_timestamp(),last_error=null where event_id=?",item.id());
        }else{
            db.update("""
                update order_outbox set attempts=attempts+1,last_error=?,
                 next_attempt=clock_timestamp()+least(300,power(2,least(attempts,9))) * interval '1 second'
                 where event_id=?
                """,error,item.id());
        }
    }
}
