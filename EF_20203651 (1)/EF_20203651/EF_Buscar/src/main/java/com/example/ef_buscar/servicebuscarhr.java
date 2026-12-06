package com.example.ef_buscar;

import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "service-listar-hr")
public interface servicebuscarhr {
}
