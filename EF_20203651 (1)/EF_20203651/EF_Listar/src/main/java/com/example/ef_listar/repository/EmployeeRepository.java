package com.example.ef_listar.repository;


import com.example.ef_listar.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Integer> {

    @Query(nativeQuery = true , value = "select * from employees \n" +
            "order by :order DESC")
    List<Employee> findAllOrderBy(@Param("order") String order);
}
