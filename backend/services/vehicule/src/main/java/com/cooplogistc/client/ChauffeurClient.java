package com.cooplogistc.client;

import com.cooplogistc.client.config.FeignClientConfiguration;
import com.cooplogistc.client.dto.ChauffeurDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "chauffeur-service",
        url = "${application.clients.chauffeur-service.url:}",
        path = "/api/chauffeurs",
        configuration = FeignClientConfiguration.class
)
public interface ChauffeurClient {

    @GetMapping("/{id}")
    ChauffeurDTO getChauffeurById(@PathVariable("id") Long id);
}
