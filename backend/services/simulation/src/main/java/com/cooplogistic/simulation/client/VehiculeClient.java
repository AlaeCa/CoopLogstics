package com.cooplogistic.simulation.client;

import com.cooplogistic.simulation.client.config.FeignClientConfiguration;
import com.cooplogistic.simulation.client.dto.VehiculeDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "vehicule",
        url = "${application.clients.vehicule-service.url:}",
        configuration = FeignClientConfiguration.class
)
public interface VehiculeClient {

    @GetMapping("/api/vehicules/{id}")
    VehiculeDTO getVehiculeById(@PathVariable("id") Long id);
}
