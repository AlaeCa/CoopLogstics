package com.cooplogistics.gateway;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.*;
import reactor.core.publisher.Mono;
import java.io.IOException;

@Component @Order(-2)
class UpstreamErrors implements WebExceptionHandler {
    public Mono<Void> handle(ServerWebExchange exchange,Throwable error){
        if(exchange.getResponse().isCommitted())return Mono.error(error);
        for(Throwable cause=error;cause!=null;cause=cause.getCause()){
            HttpStatus status;
            if(cause instanceof java.util.concurrent.TimeoutException || cause instanceof io.netty.handler.timeout.TimeoutException)
                status=HttpStatus.GATEWAY_TIMEOUT;
            else if(cause instanceof IOException)status=HttpStatus.SERVICE_UNAVAILABLE;
            else continue;
            exchange.getResponse().setStatusCode(status);
            return exchange.getResponse().setComplete();
        }
        return Mono.error(error);
    }
}
