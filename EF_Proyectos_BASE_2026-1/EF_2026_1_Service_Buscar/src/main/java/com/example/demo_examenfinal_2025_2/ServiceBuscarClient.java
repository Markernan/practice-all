package com.example.demo_examenfinal_2025_2;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = )
public  ServiceBuscarClient {

    @GetMapping("")
    String listar();

}
