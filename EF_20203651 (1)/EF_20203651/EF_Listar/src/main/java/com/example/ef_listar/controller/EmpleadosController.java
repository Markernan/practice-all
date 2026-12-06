package com.example.ef_listar.controller;


import com.example.ef_listar.entity.Employee;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.ef_listar.repository.EmployeeRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/rh/empleado/orderby")
public class EmpleadosController {
    final EmployeeRepository employeeRepository;

    public EmpleadosController(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @GetMapping(value = "/{order}")
    public ResponseEntity<HashMap<String, Object>> listarEmpleado(@PathVariable("order") String order) {


        try {
            List<Employee> byOrder = employeeRepository.findAllOrderBy(order);

            HashMap<String, Object> respuesta = new HashMap<>();

            if (!byOrder.isEmpty()) {
                respuesta.put("Respuesta", "OK");
                respuesta.put("empleados", byOrder);
            } else {
                respuesta.put("result", "no existe");
            }
            return ResponseEntity.ok(respuesta);
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
}
