package com.cooplogistc.client.config;

import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceNotFoundException;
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
                return new ResourceNotFoundException("Chauffeur introuvable dans le service Chauffeur");
            }
            if (response.status() >= 500) {
                return new BusinessValidationException("Le service Chauffeur est temporairement indisponible");
            }
            return defaultDecoder.decode(methodKey, response);
        }
    }
}
