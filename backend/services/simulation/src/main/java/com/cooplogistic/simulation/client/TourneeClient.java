package com.cooplogistic.simulation.client;

import com.cooplogistic.simulation.client.config.FeignClientConfiguration;
import com.cooplogistic.simulation.client.dto.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(
        name = "tournee",
        url = "${application.clients.tournee-service.url:}",
        configuration = FeignClientConfiguration.class
)
public interface TourneeClient {

    @GetMapping("/api/tournees/{id}")
    TourneeDetailDTO getTourneeById(@PathVariable("id") Long id);

    @PostMapping("/api/tournees")
    TourneeSummaryDTO createTournee(@RequestBody TourneeCreateDTO request);

    @PostMapping("/api/tournees/{id}/arrets")
    TourneeArretDTO addArret(@PathVariable("id") Long id, @RequestBody TourneeArretDTO request);

    @PostMapping("/api/tournees/{id}/commandes")
    TourneeCommandeDTO addCommande(@PathVariable("id") Long id, @RequestBody TourneeCommandeDTO request);
}
