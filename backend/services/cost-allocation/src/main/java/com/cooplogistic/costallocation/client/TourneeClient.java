package com.cooplogistic.costallocation.client;

import com.cooplogistic.costallocation.client.config.FeignClientConfiguration;
import com.cooplogistic.costallocation.client.dto.TourneeDetailDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "tournee",
        url = "${application.clients.tournee-service.url:}",
        configuration = FeignClientConfiguration.class
)
public interface TourneeClient {

    @GetMapping("/api/tournees/{id}")
    TourneeDetailDTO getTourneeById(@PathVariable("id") Long id);
}
