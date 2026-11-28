package com.raices;

import com.raices.config.RaicesProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(RaicesProperties.class)
public class RaicesBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(RaicesBackendApplication.class, args);
	}

}
