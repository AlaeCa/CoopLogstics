package com.cooplogistic.tournee.client;

import com.cooplogistic.tournee.client.config.FeignClientConfiguration;
import com.cooplogistic.tournee.client.dto.AffectationVehiculeDTO;
import com.cooplogistic.tournee.client.dto.VehiculeDTO;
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

    @GetMapping("/api/affectations/{id}")
    AffectationVehiculeDTO getAffectationById(@PathVariable("id") Long id);
}
