package com.cooplogistic.tournee;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.cooplogistic.tournee.client")
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class TourneeApplication {

	public static void main(String[] args) {
		SpringApplication.run(TourneeApplication.class, args);
	}

}
