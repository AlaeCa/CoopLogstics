package com.cooplogistics.ordercoop.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.util.*;

@Configuration @Profile("events") @EnableScheduling
public class RabbitTopology {
    static final String EVENTS="cooplogistics.events", DLX="cooplogistics.dlx";
    static final String ROUTE="route.assigned", DELIVERY="delivery.status.changed";
    static final String ROUTE_QUEUE="order-coop-service.route-assigned", DELIVERY_QUEUE="order-coop-service.delivery-status";
    @Bean Declarables orderBindings(){
        var exchange=new TopicExchange(EVENTS);
        var dlx=new TopicExchange(DLX);
        List<Declarable> items=new ArrayList<>(List.of(exchange,dlx));
        subscription(items,exchange,dlx,ROUTE_QUEUE,ROUTE);
        subscription(items,exchange,dlx,DELIVERY_QUEUE,DELIVERY);
        return new Declarables(items);
    }
    private void subscription(List<Declarable> declarations,TopicExchange exchange,TopicExchange dlx,String name,String key){
        String deadKey=name+".dead";
        var queue=QueueBuilder.durable(name).deadLetterExchange(DLX).deadLetterRoutingKey(deadKey).build();
        var dead=QueueBuilder.durable(name+".dlq").build();
        declarations.addAll(List.of(queue,dead,BindingBuilder.bind(queue).to(exchange).with(key),BindingBuilder.bind(dead).to(dlx).with(deadKey)));
    }
}
