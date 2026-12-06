package com.example.eurekaserver_f_iot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer
public class EurekaServerFIoTApplication {

	public static void main(String[] args) {
		SpringApplication.run(EurekaServerFIoTApplication.class, args);
	}

}
