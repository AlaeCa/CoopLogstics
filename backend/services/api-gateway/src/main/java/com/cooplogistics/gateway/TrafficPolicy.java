package com.cooplogistics.gateway;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.*;
import org.springframework.context.annotation.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.*;
import reactor.core.publisher.Mono;

@Configuration
class TrafficPolicy {
    private static final RedisScript<Long> COUNTER=RedisScript.of("""
        local n=redis.call('INCR',KEYS[1])
        if n==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]) end
        if n>tonumber(ARGV[2]) then return redis.call('TTL',KEYS[1]) end
        return -1
        """,Long.class);

    @Bean @Order(Ordered.HIGHEST_PRECEDENCE)
    WebFilter correlation(){
        return (exchange,chain)->{
            String id=exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");
            if(id==null || !id.matches("[A-Za-z0-9._-]{1,64}")) id=UUID.randomUUID().toString();
            String value=id;
            exchange.getResponse().getHeaders().set("X-Correlation-ID",value);
            var request=exchange.getRequest().mutate().headers(h->h.set("X-Correlation-ID",value)).build();
            return chain.filter(exchange.mutate().request(request).build());
        };
    }

    @Bean
    GlobalFilter quota(ReactiveStringRedisTemplate redis,@Value("${gateway.quota}") int limit,
                       @Value("${gateway.window-seconds}") int seconds){
        if(limit<1 || seconds<1)throw new IllegalArgumentException("Quota et fenêtre doivent être positifs");
        return (exchange,chain)->exchange.getPrincipal().cast(JwtAuthenticationToken.class)
            .flatMap(auth->redis.execute(COUNTER,List.of("cooplogistics:gateway:v1:"+auth.getToken().getSubject()),
                List.of(Integer.toString(seconds),Integer.toString(limit))).single()
                .timeout(Duration.ofSeconds(2)).onErrorReturn(-2L))
            .defaultIfEmpty(-2L)
            .flatMap(ttl->{
                if(ttl==-1)return chain.filter(exchange);
                if(ttl>=0)exchange.getResponse().getHeaders().set("Retry-After",Long.toString(Math.max(ttl,1)));
                exchange.getResponse().setStatusCode(ttl>=0?HttpStatus.TOO_MANY_REQUESTS:HttpStatus.SERVICE_UNAVAILABLE);
                return exchange.getResponse().setComplete();
            });
    }
}
