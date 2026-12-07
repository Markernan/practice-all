# Apuntes EF 1TEL05: microservicios (26-1 y 25-1)

## 0. Orden de trabajo

1. Leer el enunciado y anotar **nombre, puerto y rutas** de cada servicio.
2. Cargar el `.sql` en MySQL.
3. Levantar Eureka (8761).
4. Servicio de datos → probar directo.
5. Servicio de lógica → probar directo.
6. Gateway → probar por el Gateway.

Buscar huecos con `Ctrl+Shift+F`: `xxx`, `Completar`, `modificar`, `....`
Ojo: no todos están marcados (en 26-1 faltaban `interface` y dependencias del `pom.xml`).

---

# EXAMEN 26-1 (empleados, base `hr`, archivos `.yml`)

| Servicio | Nombre | Puerto |
|---|---|---|
| Listar | `service-employee-hr` | 8074 |
| Buscar | `service-buscar-hr` | 8044 |
| Gateway | `api-gateway` | 8080 |

## Listar

**application.yml**: `username: root`, `password: root`, `port: 8074`

**EmployeeController.java**

| Dónde | Qué puse |
|---|---|
| Sobre la clase | `@RestController` y `@RequestMapping("/rh/empleado")` |
| Parámetro de ordenar | `@PathVariable("ordercolum") String ordercolum` |
| Return de ordenar | `employeeRepository.findAll(Sort.by(Sort.Direction.ASC, ordercolum))` |
| Return de listar todo | `employeeRepository.findAll()` |
| Parámetro de buscar por id | `@PathVariable("id") Integer id` |
| Return del POST | `HttpStatus.OK` (venía `CREATED`) |

## Buscar

**application.yml**: `port: 8044`

**ServiceBuscarClient.java**

```java
@FeignClient(name = "service-employee-hr")
public interface ServiceBuscarClient {

    @GetMapping("/rh/empleado/ordenarpor/{ordercolum}")
    String listar(@PathVariable("ordercolum") String ordercolum);
}
```

Faltaba la palabra `interface`.

**BuscarController.java**

```java
import java.util.Collections;                          // agregar

String listar = serviceBuscarClient.listar(item_b);    // llamada Feign

String letra = item_a.toLowerCase();                   // antes del for

// en los tres if (firstname, lastname, jobtitle):
if (employee.getFirstName().toLowerCase().indexOf(letra) == 0)

Collections.reverse(buscarempleado);                   // DESPUÉS del for
return gson.toJson(buscarempleado);
```

## Gateway

**pom.xml** (dentro de `<dependencies>`)

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-gateway-server-webmvc</artifactId>
</dependency>
```

Es `eureka-client`, **no** `eureka-server`. Después: Reload Maven.

**application.yml** (cuidar la indentación, con espacios)

```yaml
spring:
  cloud:
    gateway:
      server:
        webmvc:
          routes:
            - id: employee-list
              uri: lb://service-employee-hr
              predicates:
                - Path=/api/employee/**
                - Method=GET
              filters:
                - StripPrefix=2
                - PrefixPath=/rh/empleado
            - id: employee-post
              uri: lb://service-employee-hr
              predicates:
                - Path=/api/employee/**
                - Method=POST
              filters:
                - StripPrefix=2
                - PrefixPath=/rh/empleado
            - id: employee-list-order
              uri: lb://service-employee-hr
              predicates:
                - Path=/api/employee_plus/list_orderby/**
                - Method=GET
              filters:
                - StripPrefix=3
                - PrefixPath=/rh/empleado/ordenarpor
            - id: employee-filter
              uri: lb://service-buscar-hr
              predicates:
                - Path=/api/employee_plus/filter_word_and_orderby/**
                - Method=GET
              filters:
                - StripPrefix=3
                - PrefixPath=/rh/filtrarempleado
```

---

# EXAMEN 25-1 (productos, base `classicmodels`, archivos `.properties`)

| Servicio | Nombre | Puerto |
|---|---|---|
| Service_Products | `service-products` | 8072 |
| Search_Products | `service-search-products` | 8020 |
| Gateway | (ya venía) | 8090 |

## Service_Products

**application.properties**

```properties
spring.application.name=service-products
server.port=8072
```

**ProductController.java**

| Dónde | Qué puse |
|---|---|
| Sobre la clase | `@RestController` |
| Listar | `@GetMapping(value={"", "/"}, ...)` |
| Return por código | `productRepository.findById(code).get()` |
| Anotación del POST | `@PostMapping` |
| Cuerpo del POST | `productRepository.save(producto);` y `return "HTTP/1.1 201 Created";` |

La ruta del método se **suma** a la de la clase: no repetir `/tiendas/producto`.

## Search_Products

**application.properties**

```properties
spring.application.name=service-search-products
server.port=8020
```

**ServiceProductsClient.java**

```java
@FeignClient(name = "service-products")
public interface ServiceProductsClient {

    @GetMapping(value="/tiendas/producto/{code}", produces="application/json")
    public Product infoProducto(@PathVariable("code") String code);
}
```

**SearchProductsController.java**

```java
@PostMapping(value = {"/buscar", "/buscar/"},
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE)   // venía TEXT_PLAIN
public String buscarProducto(@RequestBody Operacion op)
{
    ArrayList<Product> lista = new ArrayList<>();
    for (String code : op.buscar) {
        Product producto = serviceProductsClient.infoProducto(code);
        lista.add(producto);
    }
    Gson gson = new Gson();
    return gson.toJson(lista);
}
```

## Gateway (application.properties)

```properties
spring.cloud.gateway.mvc.routes[0].id=product-get
spring.cloud.gateway.mvc.routes[0].uri=lb://service-products
spring.cloud.gateway.mvc.routes[0].predicates[0]=Path=/api/products/**
spring.cloud.gateway.mvc.routes[0].predicates[1]=Method=GET
spring.cloud.gateway.mvc.routes[0].filters[0]=StripPrefix=2
spring.cloud.gateway.mvc.routes[0].filters[1]=PrefixPath=/tiendas/producto

spring.cloud.gateway.mvc.routes[1].id=product-post
spring.cloud.gateway.mvc.routes[1].uri=lb://service-products
spring.cloud.gateway.mvc.routes[1].predicates[0]=Path=/api/products
spring.cloud.gateway.mvc.routes[1].predicates[1]=Method=POST
spring.cloud.gateway.mvc.routes[1].filters[0]=StripPrefix=2
spring.cloud.gateway.mvc.routes[1].filters[1]=PrefixPath=/tiendas/producto

spring.cloud.gateway.mvc.routes[2].id=product-buscar-post
spring.cloud.gateway.mvc.routes[2].uri=lb://service-search-products
spring.cloud.gateway.mvc.routes[2].predicates[0]=Path=/api/buscar/products/
spring.cloud.gateway.mvc.routes[2].predicates[1]=Method=POST
spring.cloud.gateway.mvc.routes[2].filters[0]=StripPrefix=3
spring.cloud.gateway.mvc.routes[2].filters[1]=PrefixPath=/buscar
```

---

# Cómo calcular una ruta del Gateway

```
Entrada:  /api/employee_plus/list_orderby/firstname
Destino:  /rh/empleado/ordenarpor/firstname

StripPrefix=3   quita api, employee_plus, list_orderby  →  /firstname
PrefixPath      pega /rh/empleado/ordenarpor
```

# Si algo falla

| Síntoma | Revisar |
|---|---|
| No cambia nada | `Ctrl+S` y reiniciar el servicio |
| Arranca y termina con `exit code 0` | Reload Maven |
| `release version 5 not supported` | `<java.version>17</java.version>` en el pom, Reload Maven y SDK 17 o 21 |
| Desaparece el triángulo verde | clic derecho en `pom.xml` → Add as Maven Project |
| `404` | ruta, `/**`, `lb://` |
| `503` o `no instance` | nombre distinto o aún no está en Eureka |
| `400` en POST | JSON o comillas |
| `500` | leer el `Caused by` de la consola |
