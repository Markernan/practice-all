package com.example.ef_listar.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Entity
@Table(name = "employees")
@Getter
@Setter
@JsonIgnoreProperties(value = {"hire_date","job_id","salary","commission_pct","manager_id","department_id"})
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "employee_id", nullable = false)
    private String employee_id;

    @Column(name = "first_name", nullable = false)
    private String first_name;

    @Column(name = "last_name", nullable = false)
    private String last_name;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "phone_number", nullable = false)
    private String phone_number;

    @Column(name = "hire_date")
    private Date hire_date;

    @Column(name = "job_id")
    private String job_id;

    @Column(name = "salary")
    private Double salary;

    @Column(name = "commission_pct")
    private Double commission_pct;

    @Column(name = "manager_id")
    private String manager_id ;

    @Column(name = "department_id")
    private int department_id;
}
