package com.cooplogistic.simulation.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "application.simulation")
@Getter
@Setter
public class SimulationProperties {

    private BigDecimal defaultFuelPricePerLiter = new BigDecimal("12.50");
    private BigDecimal defaultCostPerKm = new BigDecimal("4.50");
    private BigDecimal defaultFixedCostPerTrip = new BigDecimal("150.00");
    private BigDecimal roadTortuosityFactor = new BigDecimal("1.20");
}
