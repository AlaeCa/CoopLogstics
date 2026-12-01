package com.cooplogistic.costallocation.client.config;

import com.cooplogistic.costallocation.exception.BusinessValidationException;
import com.cooplogistic.costallocation.exception.ResourceNotFoundException;
import feign.Logger;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class FeignClientConfiguration {

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    @Bean
    public ErrorDecoder errorDecoder() {
        return new CustomFeignErrorDecoder();
    }

    public static class CustomFeignErrorDecoder implements ErrorDecoder {
        private final ErrorDecoder defaultDecoder = new Default();

        @Override
        public Exception decode(String methodKey, Response response) {
            if (response.status() == 404) {
                return new ResourceNotFoundException("Ressource introuvable dans le service distant");
            }
            if (response.status() >= 500) {
                return new BusinessValidationException("Le service distant est temporairement indisponible");
            }
            return defaultDecoder.decode(methodKey, response);
        }
    }
}
