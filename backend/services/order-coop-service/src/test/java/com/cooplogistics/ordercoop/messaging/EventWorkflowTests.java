package com.cooplogistics.ordercoop.messaging;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.*;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static java.util.concurrent.TimeUnit.SECONDS;

@SpringBootTest(properties="order.events.poll-ms=150")
@ActiveProfiles({"test","events"}) @Testcontainers
@org.springframework.test.annotation.DirtiesContext
class EventWorkflowTests {
    @Container static final PostgreSQLContainer POSTGRES=new PostgreSQLContainer("postgres:17.7");
    @Container static final GenericContainer<?> BROKER=new GenericContainer<>("rabbitmq:4.1.4-management")
        .withEnv("RABBITMQ_DEFAULT_USER","integration").withEnv("RABBITMQ_DEFAULT_PASS","ephemeral-only")
        .withExposedPorts(5672).waitingFor(Wait.forLogMessage(".*Server startup complete.*",1));
    @DynamicPropertySource static void config(DynamicPropertyRegistry p){
        p.add("spring.datasource.url",POSTGRES::getJdbcUrl);p.add("spring.datasource.username",POSTGRES::getUsername);
        p.add("spring.datasource.password",POSTGRES::getPassword);p.add("spring.rabbitmq.host",BROKER::getHost);
        p.add("spring.rabbitmq.port",()->BROKER.getMappedPort(5672));p.add("spring.rabbitmq.username",()->"integration");
        p.add("spring.rabbitmq.password",()->"ephemeral-only");
    }
    @Autowired OrderOutbox outbox;
    @Autowired JdbcTemplate db;
    @Autowired TransactionTemplate tx;
    @Autowired RabbitTemplate rabbit;
    @Autowired AmqpAdmin admin;
    private void emit(String key,String json){
        rabbit.send(RabbitTopology.EVENTS,key,MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8)).setContentType("application/json").build());
    }
    private void capture(long id){tx.executeWithoutResult(s->outbox.created(id,1L,BigDecimal.ONE,BigDecimal.ZERO));}
    private void waitFor(String sql,String expected){
        await().atMost(50,SECONDS).untilAsserted(()->assertThat(db.queryForObject(sql,String.class)).isEqualTo(expected));
    }
    @Test void confirmsReturnsAndRecoversFromBrokerOutage() throws Exception {
        capture(101);
        waitFor("select last_error from order_outbox where aggregate_id=101","UNROUTED");
        var queue=QueueBuilder.durable("test.simulation").build();admin.declareQueue(queue);
        admin.declareBinding(BindingBuilder.bind(queue).to(new TopicExchange(RabbitTopology.EVENTS)).with("order.created"));
        waitFor("select state from order_outbox where aggregate_id=101","PUBLISHED");
        assertThat(rabbit.receive(queue.getName(),3000)).isNotNull();
        try{
            assertThat(BROKER.execInContainer("rabbitmqctl","stop_app").getExitCode()).isZero();
            capture(102);
            waitFor("select last_error from order_outbox where aggregate_id=102","BROKER_UNAVAILABLE_OR_CONFIRM_TIMEOUT");
        }finally{assertThat(BROKER.execInContainer("rabbitmqctl","start_app").getExitCode()).isZero();}
        waitFor("select state from order_outbox where aggregate_id=102","PUBLISHED");
        assertThat(rabbit.receive(queue.getName(),3000)).isNotNull();
    }
    @Test void projectsCompatibleEventsOnceAndDeadLettersInvalidEvents() {
        db.update("insert into cooperative(id,nom,ice,statut) values(10,'DEMO','test10','ACTIVE')");
        db.update("insert into adresse(id,libelle,ville) values(10,'DEMO','Demo')");
        db.update("insert into commande(id,reference,cooperative_id,adresse_origine_id,adresse_destination_id,statut,poids_total,volume_total) values(10,'test10',10,10,10,'EN_ATTENTE',1,0)");
        String route="{\"eventId\":\"route-test\",\"tourneeId\":\"9\",\"commandeIds\":[\"10\"]}";
        // A sequence survives rollback, so only the first database attempt fails.
        db.execute("create sequence test_consumer_attempt");
        db.execute("""
            create function test_retry_once() returns trigger language plpgsql as $$
            begin
              if new.event_id='route-test' and nextval('test_consumer_attempt')=1 then
                raise exception 'test temporary failure';
              end if;
              return new;
            end $$
            """);
        db.execute("create trigger test_transient before insert on order_processed_event for each row execute function test_retry_once()");
        emit(RabbitTopology.ROUTE,route);
        waitFor("select count(*) from order_tracking where commande_id=10 and tournee_id=9","1");
        waitFor("select last_value from test_consumer_attempt","2");
        emit(RabbitTopology.ROUTE,route);
        String status="""
            {"eventId":"status-test","occurredAt":"2026-12-05T10:00:00Z","commandeId":"10","tourneeId":"9",
             "livraisonId":11,"ancienStatut":"EN_COURS","nouveauStatut":"LIVREE"}
            """;
        emit(RabbitTopology.DELIVERY,status);emit(RabbitTopology.DELIVERY,status);
        emit(RabbitTopology.DELIVERY,status.replace("status-test","old-test").replace("10:00:00","09:00:00").replace("LIVREE","EN_COURS"));
        waitFor("select count(*) from order_processed_event","3");
        waitFor("select statut_livraison from order_tracking where commande_id=10","LIVREE");
        emit(RabbitTopology.DELIVERY,"{}");
        assertThat(rabbit.receive(RabbitTopology.DELIVERY_QUEUE+".dlq",15000)).isNotNull();
        waitFor("select count(*) from order_processed_event","3");
        emit(RabbitTopology.DELIVERY,status.replace("status-test","late-regression").replace("10:00:00","11:00:00").replace("LIVREE","EN_COURS"));
        assertThat(rabbit.receive(RabbitTopology.DELIVERY_QUEUE+".dlq",15000)).isNotNull();
        waitFor("select statut_livraison from order_tracking where commande_id=10","LIVREE");
        emit(RabbitTopology.ROUTE,"{\"eventId\":\"new-route\",\"tourneeId\":12,\"commandeIds\":[10],\"occurredAt\":\"2026-12-05T12:00:00Z\"}");
        waitFor("select count(*) from order_tracking where commande_id=10 and tournee_id=12 and livraison_id is null","1");
    }
}
