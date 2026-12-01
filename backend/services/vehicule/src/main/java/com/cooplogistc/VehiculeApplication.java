package com.cooplogistc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.cooplogistc.client")
public class VehiculeApplication {

    public static void main(String[] args) {
        SpringApplication.run(VehiculeApplication.class, args);
    }

}
