package com.cooplogistic.costallocation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

@SpringBootApplication
@EnableFeignClients(basePackages = "com.cooplogistic.costallocation.client")
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class CostAllocationApplication {

	public static void main(String[] args) {
		SpringApplication.run(CostAllocationApplication.class, args);
	}

}
