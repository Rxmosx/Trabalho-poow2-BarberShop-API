package org.rest.apirest_barbershop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ApiRestBarbershopApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiRestBarbershopApplication.class, args);
    }

}
