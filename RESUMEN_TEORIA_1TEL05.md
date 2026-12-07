# Resumen teórico 1TEL05 (2026-2)

**Prioridad:** ★★★ casi seguro · ★★ probable · ★ repaso rápido

> En el final 25-1 hubo "Cuestionario en Paideia" (2 pts), código de microservicios (4 pts) y presentación de proyecto (14 pts).
> El código sale de las diapositivas del curso, a veces abreviado. La teoría de 3.1, 3.2 y NoSQL viene del texto de las clases.

---

# PARTE 1: MICROSERVICIOS ★★★

## 1.1 Conceptos (Clase 12)

**Microservicios:** componentes pequeños y autónomos que colaboran para realizar una tarea grande. Se opone a la arquitectura **monolítica** (todo en una sola aplicación).

**Características:** función única, independientes, registro y autodescubrimiento, autoescalado, tolerancia a fallos, balanceo de carga, configuración centralizada.

| Componente | Para qué | Herramienta |
|---|---|---|
| Registro / descubrimiento | saber dónde está cada servicio | **Eureka** (otros: Zookeeper, etcd) |
| Servidor perimetral | punto de entrada externo | **Spring Cloud Gateway** (antes Zuul) |
| Tolerancia a fallos | evitar fallos en cascada | **Resilience4j** (antes Hystrix) |
| Balanceador | repartir carga | Ribbon |
| Configuración | configuración central | Spring Cloud Config |
| Logs | explotar trazas | Turbine |

## 1.2 REST

**6 restricciones:** Client-Server, Stateless (sin sesión), Cacheable, Uniform Interface, Layered System, Code-on-demand (**la única opcional**).
Cumple las 5 primeras → **RESTful**.

| Método | Uso |
|---|---|
| GET | obtener |
| POST | crear |
| PUT | actualizar |
| DELETE | borrar |

`RestController` **brinda** servicios; `RestTemplate` **consume** servicios.

## 1.3 Eureka (Clase 12)

Eureka Server = **Discovery Server**. Hace tres cosas: **registro** (IP y puerto), **descubrimiento** y **monitoreo** (activos o caídos).

**Flujo:** el servicio arranca y se registra → Eureka mantiene la lista → el consumidor consulta la ubicación → se comunica **directamente** con el proveedor.

Una app que no es Java también puede registrarse (API REST de Eureka).

**Eureka Server** (dependencia `spring-cloud-starter-netflix-eureka-server`)

```java
@SpringBootApplication
@EnableEurekaServer
public class Clase12EurekaServerApplication { ... }
```

```yaml
spring:
  application:
    name: Clase12_EurekaServer
server:
  port: 8761
eureka:
  client:
    register-with-eureka: false   # no se registra a sí mismo
    fetch-registry: false
```

**Cliente Hello** (`eureka-client`, `actuator`, `data-rest`; puerto 8001)

```java
@Autowired
@Lazy
private EurekaClient eurekaClient;

@Value("${spring.application.name}")
private String appName;

@GetMapping("/greeting")
public String greeting() {
    return String.format("Hello from '%s'!", eurekaClient.getApplication(appName).getName());
}
```

Propiedades que usa en los clientes:

```yaml
eureka:
  instance:
    prefer-ip-address: true
    instance-id: ${spring.cloud.client.hostname}:${spring.application.name}:${random.int}
management:
  endpoints:
    web:
      exposure:
        include: health,beans,loggers,info
  info:
    env:
      enabled: true
    java:
      enabled: true
```

## 1.4 OpenFeign (Clase 12: Calculator llama a Addition)

**Cliente REST declarativo:** escribes una interfaz y Spring implementa la llamada. Nació en Netflix.

**El servicio llamado** (`Clase12-EurekaClient-Addition`, puerto 8010):

```java
@RestController
public class AdditionServiceController {
    @GetMapping("/addition/{item_a}/{item_b}")
    public String addition(@PathVariable("item_a") int a, @PathVariable("item_b") int b) {
        return "(" + Integer.toString(a) + " + " + Integer.toString(b) + ") = " + Integer.toString(a+b);
    }
}
```

**El que llama** (dependencia `spring-cloud-starter-openfeign`):

```java
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class ... { }

@FeignClient(name = "Clase12-EurekaClient-Addition")   // nombre en Eureka, sin IP ni puerto
public interface ServiceAdditionClient {
    @GetMapping("/addition/{item_a}/{item_b}")
    String addition(@PathVariable("item_a") int a, @PathVariable("item_b") int b);
}

// en CalculatorController
@Autowired
private ServiceAdditionClient serviceAdditionClient;

@GetMapping("/addcalculator/{item_a}/{item_b}")
public String addCalculator(@PathVariable("item_a") int item_a, @PathVariable("item_b") int item_b) {
    return "Calculator : " + serviceAdditionClient.addition(item_a,item_b);
}
```

## 1.5 Anotaciones de Spring ★★★

| Anotación | Qué hace |
|---|---|
| `@RestController` | la clase responde datos (JSON/texto) |
| `@RequestMapping("/x")` | prefijo común de la clase |
| `@GetMapping`, `@PostMapping` | método HTTP y ruta |
| `@PathVariable("id")` | valor dentro de la URL `/x/{id}` |
| `@RequestBody` | cuerpo JSON → objeto Java |
| `@Autowired` | inyecta un objeto |
| `@Value("${...}")` | lee una propiedad |
| `@Entity`, `@Table`, `@Id`, `@Column` | mapeo JPA a la tabla |
| `@Repository` + `JpaRepository<Entidad, TipoId>` | acceso a datos |
| `@ManyToOne`, `@JoinColumn` | relación entre tablas |

`produces` = tipo que responde; `consumes` = tipo que recibe.

## 1.6 Gateway (Clase 13) ★★★

**Balanceador de carga:** distribuye tráfico; da distribución, alta disponibilidad, escalabilidad y manejo de sesiones.

**Gateway:** punto de entrada. Funciones: **autenticación y autorización, enrutamiento, transformación de protocolo, monitoreo y logging, balanceo de carga**.

Versiones: `< 2.4` → Zuul; `>= 2.4` → Spring Cloud Gateway.

Dependencias: `spring-cloud-starter-gateway-server-webmvc` y `eureka-client`.

```yaml
server:
  port: 8090
spring:
  application:
    name: api-gateway
  cloud:
    gateway:
      server:
        webmvc:
          routes:
            - id: service-addition
              uri: lb://service-addition
              predicates:
                - Path=/api/addition/**
              filters:
                - StripPrefix=1
            - id: service-calculator-get
              uri: lb://service-calculator
              predicates:
                - Path=/api/calculator/**
                - Method=GET
              filters:
                - StripPrefix=2
                - PrefixPath=/addcalculator
```

| Parte de la ruta | Qué es |
|---|---|
| `id` | nombre **único** |
| `uri: lb://nombre` | destino; `lb` = balanceado vía Eureka |
| `predicates` | **condiciones**: `Path`, `Method` |
| `filters` | **transformaciones**: `StripPrefix`, `PrefixPath`, `RewritePath` |

Rutas específicas **antes** que genéricas. En una nota la diapositiva muestra también la clave `spring.cloud.gateway.mvc.routes` (la antigua).

| Entra | Responde |
|---|---|
| GET `/api/addition/1/2` | `(1 + 2) = 3` |
| GET `/api/calculator/1/2` | `Calculator : (1 + 2) = 3` |
| POST `/api/calculator/` con `{"a":2,"b":10}` | `Calculator Post : (2 + 10) = 12` |

## 1.7 Resiliencia y Circuit Breaker ★★★

La comunicación puede fallar por: demora, excepción o servicio no disponible.
**Resilience4j** implementa el patrón **Circuit Breaker**; usa lambdas y anotaciones; reemplaza a Hystrix.

```
          fallas >= umbral                  pasa la espera
CERRADO ───────────────────► ABIERTO ───────────────► SEMIABIERTO
   ▲                            ▲                          │
   │                            └──── las pruebas fallan ──┤
   └─────────────────── las pruebas salen bien ────────────┘
```

- **Cerrado:** funciona normal (estado por defecto).
- **Abierto:** no se hacen las llamadas.
- **Semiabierto:** prueba unas cuantas.

Dependencia: `spring-cloud-starter-circuitbreaker-resilience4j`

```java
final CircuitBreakerFactory circuitBreakerFactory;

public CalculatorController(CircuitBreakerFactory circuitBreakerFactory) {
    this.circuitBreakerFactory = circuitBreakerFactory;
}

@GetMapping("/addcalculator/{item_a}/{item_b}")
public String addCalculator(...) {
    CircuitBreaker breaker = circuitBreakerFactory.create("addcalculator");
    return breaker.run(() -> {
        return "Calculator : " + serviceAdditionClient.addition(item_a,item_b);
    }, throwable -> {
        return "Calculator : Wait";          // respaldo (fallback)
    });
}
```

```yaml
management:
  health:
    circuitbreakers:
      enabled: true
  endpoint:
    health:
      show-details: always
resilience4j:
  circuitbreaker:
    metrics:
      enabled: true
    instances:
      addcalculator:                 # mismo nombre que en create(...)
        sliding-window-type: COUNT_BASED
        sliding-window-size: 10
        minimum-number-of-calls: 5
        failure-rate-threshold: 50
        wait-duration-in-open-state: 10s
        permitted-number-of-calls-in-half-open-state: 3
        automatic-transition-from-open-to-half-open-enabled: true
        register-health-indicator: true
  timelimiter:
    configs:
      defaults:
        timeout-duration: 5s
```

**No confundir** los valores por defecto con los del ejemplo:

| Parámetro | Por defecto | Ejemplo de clase |
|---|---|---|
| `slidingWindowSize` | 100 | 10 |
| `failureRateThreshold` | 50 % | 50 % |
| `waitDurationInOpenState` | 60000 ms | 10 s |
| `permittedNumberOfCallsInHalfOpenState` | 10 | 3 |
| `minimumNumberOfCalls` | mínimo antes de calcular | 5 |

Otros por defecto: `slowCallRateThreshold` 100 %, `slowCallDurationThreshold` 60000 ms.

Estado (`CLOSED`, `OPEN`, `HALF_OPEN`) en `http://localhost:8020/actuator/health`.

## 1.8 Documentación de API (Swagger) ★★

Opciones: **Swagger/OpenAPI**, Redoc, GraphiQL.
**Swagger UI:** interfaz web con la lista de endpoints, botón "Try it out" y códigos de respuesta; se genera desde el código.

Dependencia, en el **Gateway y en los servicios**: `org.springdoc` : `springdoc-openapi-starter-webmvc-ui` : `3.0.3`

```java
@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("Addition Service API").version("1.0.0"))
                .servers(List.of(new Server().url("/api")));
    }
}
```

En el `application.yml` del Gateway:

```yaml
spring:
  cloud:
    gateway:
      server:
        webmvc:
          routes:
            - id: addition-docs
              uri: lb://service-addition
              predicates:
                - Path=/addition-docs/v3/api-docs
              filters:
                - RewritePath=/addition-docs/v3/api-docs, /v3/api-docs
      globalcors:
        add-to-simple-url-handler-mapping: true
        cors-configurations:
          '[/**]':
            allowedOriginPatterns: "*"
            allowedMethods:
              - GET
              - POST
              - PUT
              - DELETE
              - OPTIONS
            allowedHeaders: "*"
```

URL: `http://localhost:8090/swagger-ui/index.html` ("Select a definition").

## 1.9 Formato YML ★★

- Indentación con **espacios, nunca tabs** (2 por nivel).
- `clave: valor`; listas con `-`.
- Variable de entorno: `${VARIABLE:valor_por_defecto}`, p. ej. `port: ${SERVER_PORT:8080}`
- `|` respeta saltos de línea; `>` une las líneas.

## 1.10 Despliegue con Docker (Clase 14) ★★

**Docker Hub:** registro de imágenes (similares: Google Artifact Registry, AWS ECR).
**Dockerfile → imagen → contenedor.**

Dockerfile del profesor (el del Gateway):

```dockerfile
FROM eclipse-temurin:17
EXPOSE 8090
COPY "target/Clase13_APIGateway-0.0.1-SNAPSHOT.jar" /tmp
WORKDIR /tmp
ENTRYPOINT ["java","-jar","Clase13_APIGateway-0.0.1-SNAPSHOT.jar","--eureka.client.service-url.defaultZone=http://eureka-server:8761/eureka"]
```

Para los demás servicios cambia el puerto de `EXPOSE` y el nombre del `.jar`.

```bash
docker network create springcloud     # red bridge para que se comuniquen
docker network ls
docker build -t eureka-server:v1 .    # crear imagen
docker run -p 8761:8761 --name eureka-server --network springcloud eureka-server:v1
docker run -p 8020:8020 --name service-calculator --network springcloud service-calculator:v1
docker run -p 8090:8090 --name api-gateway --network springcloud api-gateway:v1
# segunda instancia del mismo servicio (balanceo):
docker run -p 8011:8011 -e server.port=8011 --name service-addition-1 --network springcloud service-addition:v1
```

- `-p host:contenedor` publica el puerto
- `-t` pone nombre y etiqueta
- `-e` variable de entorno
- `--network` red; dentro de ella los contenedores se llaman por su `--name` (por eso `eureka-server:8761`)

---

# PARTE 2: FIREBASE Y NOSQL ★★

## 2.1 NoSQL y MongoDB

**NoSQL:** base de datos no relacional. MongoDB guarda **documentos** tipo JSON en **colecciones**; la estructura es flexible. Puerto **27017**.

| Relacional | MongoDB |
|---|---|
| Tabla | Colección |
| Fila | Documento |
| Columna | Campo |
| Join | Documento embebido |
| Primary key | `_id` |

- Operaciones: `insertOne`, `find`, `findOne`, `updateOne`, `updateMany`, `deleteOne`, `deleteMany`
- Operadores: `$eq`, `$ne`, `$gt`, `$lt`, `$and` (implícito), `$or`, `$not`, `$set`
- Orden: `1` ascendente, `-1` descendente
- Modelos: **embebido** (todo en un documento) y **normalizado** (referencias)

## 2.2 Firebase

**BaaS** (Backend as a Service) de Google: el desarrollador hace el frontend y delega el backend. Plan gratuito: **Spark**.
Servicios: bases de datos, Authentication, Hosting, Storage, Cloud Messaging, ML, Test Lab.

Configuración: `google-services.json` en `app/`, plugin `com.google.gms.google-services` y `firebase-bom` (así no se indican versiones).

| | Cloud Firestore | Realtime Database |
|---|---|---|
| Antigüedad | más nueva | original |
| Consultas | más ricas y escalables | baja latencia |

## 2.3 Firestore (Clase 9.2)

**Colección → documento → campos** (puede haber subcolecciones). Esquema serverless, tiempo real.
Tipos: null, boolean, número, fecha, texto, bytes, referencia, punto geográfico, array, map.

```groovy
// build.gradle (Project)
plugins {
    id 'com.android.application' version '8.6.0' apply false
    id 'com.google.gms.google-services' version '4.4.2' apply false
}
// build.gradle (Module): plugin id 'com.google.gms.google-services'
implementation platform('com.google.firebase:firebase-bom:34.8.0')
implementation 'com.google.firebase:firebase-firestore'
```

**Guardar** (HashMap o una clase como `UsuarioDto`)

```java
db = FirebaseFirestore.getInstance();

db.collection("usuarios")
        .document("12345678")          // ID propio
        .set(usuario)
        .addOnSuccessListener(unused -> Log.d("msg-test","Data guardada exitosamente"))
        .addOnFailureListener(e -> e.printStackTrace());

db.collection("usuarios")
        .add(usuario);                 // ID autogenerado
```

**Leer un documento una vez**

```java
db.collection("usuarios").document("4eBr0Rr1SuUFavkn1Udn")
        .get()
        .addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                if (document.exists()) {
                    UsuarioDto usuario = document.toObject(UsuarioDto.class);
                }
            }
        });
```

**Leer una colección una vez**

```java
db.collection("usuarios").get()
        .addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                for (QueryDocumentSnapshot document : task.getResult()) {
                    UsuarioDto usuario = document.toObject(UsuarioDto.class);
                }
            }
        });
```

**Tiempo real**

```java
db.collection("usuarios")
        .addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.w("msg-test", "Listen failed.", error);
                return;
            }
            for (QueryDocumentSnapshot doc : snapshot) {
                String id = doc.getId();                 // la llave del documento
                UsuarioDto usuario = doc.toObject(UsuarioDto.class);
            }
        });
```

Ordenar y limitar: `.orderBy("nombre", Query.Direction.ASCENDING).limit(3)`

- Por defecto las reglas bloquean a quien no esté autenticado; el "modo de prueba" abre todo por **30 días**.
- El listener sigue activo en background: desregistrarlo en `onPause`/`onStop` y retomarlo en `onResume`.

## 2.4 Authentication (Clase 10)

Métodos: correo/contraseña, teléfono, Google, Facebook, Twitter. Usa **OAuth 2.0** y OpenID Connect.
**SDK** (tú diseñas las pantallas) frente a **FirebaseUI** (pantallas ya hechas).
Google Sign-In necesita la huella **SHA1 o SHA256** (`signingReport`).

```groovy
implementation platform('com.google.firebase:firebase-bom:34.13.0')
implementation 'com.google.firebase:firebase-firestore'
implementation 'com.google.firebase:firebase-auth'
```

**Recibir el resultado del login**

```java
ActivityResultLauncher<Intent> signInLauncher = registerForActivityResult(
        new FirebaseAuthUIActivityResultContract(),
        result -> {
            if (result.getResultCode() == RESULT_OK) {
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                Log.d("msg-test", "Firebase uid: " + user.getUid());
            } else {
                Log.d("msg-test", "Canceló el Log-in");
            }
        }
);
```

**Usuario ya logueado o lanzar el login**

```java
FirebaseAuth auth = FirebaseAuth.getInstance();
if (auth.getCurrentUser() != null) {
    // auth.getCurrentUser().getUid(), getDisplayName(), getEmail()
} else {
    Intent signInIntent = AuthUI.getInstance()
            .createSignInIntentBuilder()
            .setAvailableProviders(Arrays.asList(
                    new AuthUI.IdpConfig.EmailBuilder().build(),
                    new AuthUI.IdpConfig.GoogleBuilder().build()
            ))
            .setIsSmartLockEnabled(false)
            .build();
    signInLauncher.launch(signInIntent);
}
```

**Verificación de correo.** Con Google, Facebook, etc. el usuario ya sale verificado; con correo y contraseña, no hasta que confirme. `reload()` es **asíncrono**.

```java
auth.getCurrentUser().reload().addOnCompleteListener(task -> {
    if (auth.getCurrentUser().isEmailVerified()) {
        Log.d("msg", "correo autenticado");
    } else {
        auth.getCurrentUser().sendEmailVerification()
                .addOnCompleteListener(task2 -> Log.d("msg", "correo enviado"));
    }
});

auth.setLanguageCode("es-419");     // idioma del correo
```

**Layout propio y cerrar sesión**

```java
AuthMethodPickerLayout customLayout =
        new AuthMethodPickerLayout.Builder(R.layout.mipaginalogin)
        .setEmailButtonId(R.id.btnEmail)
        .setGoogleButtonId(R.id.btnGoogle)
        .build();
// en el builder del intent: .setAuthMethodPickerLayout(customLayout)

AuthUI.getInstance()
        .signOut(this)
        .addOnCompleteListener(task -> Log.d("infoApp", "logout exitoso"));
```

La sesión se mantiene aunque se cierre la app. Si falla el login por correo, la diapositiva indica desactivar la **protección de enumeración de correo**.

## 2.5 Storage (Clase 11)

Guarda archivos. El almacén se llama **bucket**. **No se guarda en la raíz**: se usa una ruta hija.

| Subir | Bajar |
|---|---|
| `putBytes()`, `putFile()`, `putStream()` | `getFile()` (al dispositivo), `getBytes()` (a memoria) |

**Referencia y subida con progreso**

```java
FirebaseStorage storage = FirebaseStorage.getInstance();
StorageReference storageRef = storage.getReference();
StorageReference imageRef = storageRef.child("img/" + "doc.pdf");

imageRef.putFile(uri)
        .addOnSuccessListener(taskSnapshot -> Log.d("msg", "archivo subido exitosamente"))
        .addOnFailureListener(e -> Log.d("msg", "error", e.getCause()))
        .addOnProgressListener(snapshot -> {
            long bytesTransferidos = snapshot.getBytesTransferred();
            long bytesTotales = snapshot.getTotalByteCount();
            double progreso = (100.0 * bytesTransferidos) / bytesTotales;
        });
```

El `uri` se obtiene con un intent `Intent.ACTION_OPEN_DOCUMENT` y `intent.setType("application/pdf")`.

**Metadata** (`getMetadata` también sirve para saber si el archivo existe)

```java
StorageMetadata metadata = new StorageMetadata.Builder()
        .setCustomMetadata("Autor", "Oscar Díaz")
        .setCustomMetadata("Curso", "1TEL05")
        .build();
UploadTask uploadTask = imagesRef.putFile(uri, metadata);

imageRef.getMetadata()
        .addOnSuccessListener(m -> Log.d("msg", "existe el archivo"))
        .addOnFailureListener(e -> Log.d("msg", "no existe el archivo"));
```

**Descargar al dispositivo** (validando el permiso `WRITE_EXTERNAL_STORAGE`)

```java
File directorio = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
File localFile = new File(directorio, "archivo.pdf");
docRef.getFile(localFile)
        .addOnSuccessListener(taskSnapshot -> Log.d("msg", "archivo descargado"));
```

**Mostrar imagen con Glide + FirebaseUI**

```java
@GlideModule
public class GlideConfig extends AppGlideModule {
    @Override
    public void registerComponents(Context context, Glide glide, Registry registry) {
        registry.append(StorageReference.class, InputStream.class,
                new FirebaseImageLoader.Factory());
    }
}

Glide.with(this).load(imageRef).into(imageView);
```

**Listar** (`listAll()` guarda todo en memoria: con listas muy grandes puede dar overflow)

```java
storageRef.child("img").listAll().addOnSuccessListener(listResult -> {
    for (StorageReference item : listResult.getItems()) {
        Log.d("infoAppArchivo", item.getName());
    }
});
```

**Reglas: cada usuario solo accede a su carpeta** (se sube a `uid + "/" + fileName`)

```
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /{uid}/{allPaths=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

---

# PARTE 3: ANDROID ★ (★★ en Intents, ciclo de vida, hilos y Retrofit)

## 3.1 IoT

Red de objetos físicos con sensores y software que intercambian datos por Internet.
**Edge computing:** procesar cerca del dispositivo → menos latencia, menos ancho de banda, menor costo.
**Seguridad:** actualizar firmware, validar en front y back, **OAuth2** (preferido) o JWT, cifrar comunicación y datos locales.
Apps: web móvil, híbridas (web view) y nativas (Java, Kotlin, C/C++ con NDK).

## 3.2 Arquitectura Android (de abajo a arriba)

1. Linux Kernel · 2. HAL · 3. Librerías nativas C/C++ y Android Runtime · 4. Java API Framework · 5. Apps

**ART** usa AOT (compila antes) y reemplazó a **Dalvik** (JIT).
`AndroidManifest.xml` declara actividades y permisos. `MAIN` = por dónde arranca; `LAUNCHER` = ícono visible.

## 3.3 Eventos, Intents y ciclo de vida ★★

**Evento onClick**, de dos formas: en XML (`android:onClick="incrementarContador"` + método `public void incrementarContador(View view)`) o en Java dentro de `onCreate` con `button.setOnClickListener(...)`.

- **Intent explícito:** abre una Activity concreta. **Implícito:** pide una acción al sistema.
- Un Intent puede iniciar un Activity, un Service o lanzar un Broadcast.

```java
Intent intent = new Intent(this, Main2Activity.class);
intent.setData(Uri.parse("https://www.pucp.edu.pe"));   // Data: un solo valor
intent.putExtra("nombre", "Juan");                      // Extras: llave-valor
intent.putExtra("edad", 20);
intent.putExtra("curso", new Curso("TEL306"));          // la clase debe ser Serializable
startActivity(intent);

// destino
Intent intent = getIntent();
Uri data = intent.getData();
String nombre = intent.getStringExtra("nombre");
int edad = intent.getIntExtra("edad", 0);
Curso curso = (Curso) intent.getSerializableExtra("curso");
```

```java
Intent intent = new Intent(Intent.ACTION_WEB_SEARCH);   // implícito
intent.putExtra(SearchManager.QUERY, "https://www.pucp.edu.pe");
if (intent.resolveActivity(getPackageManager()) != null) {
    startActivity(intent);
}
```

Desde **API 30** hay que declarar `<queries>` en el manifiesto.

```
onCreate → onStart → onResume → onPause → onStop → onDestroy
                                          onStop → onRestart → onStart
```

| Callback | Cuándo |
|---|---|
| `onCreate` | se crea (una sola vez) |
| `onStart` | está por ser visible |
| `onResume` | empieza la interacción |
| `onPause` | parcialmente visible; código corto y rápido |
| `onStop` | ya no es visible |
| `onDestroy` | antes de destruirse |

**Rotar la pantalla** (o cambiar idioma, multiventana): onPause → onStop → onDestroy → onCreate → onStart → onResume.

```java
@Override
protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    outState.putString("texto", texto);
}
// en onCreate
if (savedInstanceState != null) {
    String text = savedInstanceState.getString("texto");
}
```

Si la app se cierra del todo, `savedInstanceState` es null. Back stack = pila **LIFO**.

## 3.4 UI

- Todo es un **View**; un contenedor es un **ViewGroup**.
- **ConstraintLayout** (por defecto; cada elemento con sus 4 constraints), **LinearLayout**, **ScrollView** (un solo hijo).
- Medidas: **dp** para vistas, **sp** para texto (no px).

**View Binding** (reemplaza `findViewById`): `buildFeatures { viewBinding true }`; `activity_main` → `ActivityMainBinding`.

```java
binding = ActivityMainBinding.inflate(getLayoutInflater());
setContentView(binding.getRoot());
binding.buttonRegistrar.setOnClickListener(view -> { });
```

**Controles:** EditText (`setError`), SeekBar (`max`, `progress`, empieza en 0), CheckBox (`isChecked()`), RadioButton dentro de RadioGroup (excluyentes), Switch (`setOnCheckedChangeListener`), Spinner (`setOnItemSelectedListener`), FAB.

```java
ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
        android.R.layout.simple_spinner_dropdown_item, lista);
spinner.setAdapter(adapter);

AlertDialog.Builder alertDialog = new AlertDialog.Builder(this);
alertDialog.setTitle("Título de la alerta");
alertDialog.setMessage("Mensaje de la alerta");
alertDialog.setPositiveButton("AGREE", (dialog, which) -> { });
alertDialog.setNegativeButton("DISAGREE", (dialog, which) -> { });
alertDialog.show();                     // lista: builder.setItems(lista, ...)
```

**Menús** (XML en `res/menu`)

| Menú | Código |
|---|---|
| App bar | `onCreateOptionsMenu` (inflar) y `onOptionsItemSelected` |
| Context (pulsación larga) | `registerForContextMenu`, `onCreateContextMenu`, `onContextItemSelected` |
| Contextual action bar | `startActionMode`: `onCreateActionMode`, `onPrepareActionMode`, `onActionItemClicked`, `onDestroyActionMode` |
| Popup | `new PopupMenu(this, view)`, `setOnMenuItemClickListener`, `show()` |

```java
getMenuInflater().inflate(R.menu.menu_4main, menu);
```

**Internacionalización:** cada idioma tiene su `strings.xml` en otra carpeta (`values-en`).

## 3.5 RecyclerView (Clase 5.1)

Partes: **Data, Item layout, Adapter, ViewHolder, RecyclerView**. Solo mantiene en pantalla lo visible (a diferencia de ListView).

```java
public class ListaEmpleadosAdapter
        extends RecyclerView.Adapter<ListaEmpleadosAdapter.EmpleadoViewHolder> {

    @Override
    public EmpleadoViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_rv, parent, false);
        return new EmpleadoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(EmpleadoViewHolder holder, int position) {
        Empleado e = listaEmpleados.get(position);
        holder.empleado = e;
        TextView tv = holder.itemView.findViewById(R.id.textViewRv1);
        tv.setText(e.getFirstName());
    }

    @Override
    public int getItemCount() { return listaEmpleados.size(); }
}

binding.recyclerView.setAdapter(adapter);
binding.recyclerView.setLayoutManager(new LinearLayoutManager(MainActivity.this));
adapter.notifyDataSetChanged();       // tras cambiar la lista
```

Los clics de un item se gestionan en el **constructor del ViewHolder**.

## 3.6 Fragmentos y Navigation (Clases 6.1 y 6.2)

Fragmento: UI y ciclo de vida propios, siempre ligado a una Activity. Mínimo `onCreateView()`.

```java
binding = FragmentBlankBinding.inflate(inflater, container, false);
return binding.getRoot();

// agregar desde la Activity (validar para no duplicar)
if (savedInstanceState == null) {
    getSupportFragmentManager().beginTransaction()
            .setReorderingAllowed(true)
            .addToBackStack(null)                 // opcional: Back lo deshace
            .add(R.id.fragmentContainerView, BlankFragment.class, bundle)
            .commit();
}
// en el fragmento
int edad = requireArguments().getInt("edad");
```

Datos grandes: `new ViewModelProvider(requireActivity())` y `observe(getViewLifecycleOwner(), ...)`.

**Navigation:** **Navigation graph** (XML con destinos), **NavHost** (contenedor) y **NavController** (quien navega). Arquitectura *Single Activity*.

```java
NavController navController = NavHostFragment.findNavController(FragmentA.this);
navController.navigate(R.id.action_fragmentA_to_fragmentB);
```

`app:popUpTo` saca destinos de la pila hasta el indicado; `app:popUpToInclusive="true"` saca también ese.
Animaciones: `enterAnim`, `exitAnim`, `popEnterAnim`, `popExitAnim`.

## 3.7 Hilos ★★ (Clase 4.1)

- Dos reglas del **UI thread**: no bloquearlo y solo él toca la UI.
- Un cuadro debe tardar ≤ **16 ms** (60 fps). 5 s bloqueado → **ANR**.
- Asíncrono: **ViewModel + Java concurrency**. Persistente: **Workers**. `AsyncTask` está obsoleto.

```java
public class ApplicationThreads extends Application {    // registrar en el Manifest
    public ExecutorService executorService = Executors.newFixedThreadPool(4);
}

public class ContadorViewModel extends ViewModel {
    private final MutableLiveData<Integer> contador = new MutableLiveData<>();
    public MutableLiveData<Integer> getContador() { return contador; }
}

ContadorViewModel vm = new ViewModelProvider(MainActivity.this).get(ContadorViewModel.class);
vm.getContador().observe(this, contador ->
        binding.contadorTextView.setText(String.valueOf(contador)));
executorService.execute(() -> vm.getContador().postValue(i));
```

`setValue()` en el hilo principal; `postValue()` fuera de él.

**WorkManager** (sobrevive reinicios). Tipos: inmediato, larga ejecución (más de 10 min), aplazable.

```java
public class ContadorWorker extends Worker {
    public ContadorWorker(Context context, WorkerParameters params) { super(context, params); }

    @Override
    public Result doWork() {
        int n = getInputData().getInt("numero", 0);
        setProgressAsync(new Data.Builder().putInt("contador", n).build());  // parcial
        return Result.success();            // o Result.failure()
    }
}

WorkRequest workRequest = new OneTimeWorkRequest.Builder(ContadorWorker.class)
        .setId(uuid)
        .setInputData(data)
        .build();
WorkManager.getInstance(context).enqueue(workRequest);

WorkManager.getInstance(context).getWorkInfoByIdLiveData(uuid)
        .observe(this, workInfo -> { });   // getState(), getProgress(), getOutputData()
```

Estados: ENQUEUED → RUNNING → SUCCEEDED / FAILED / CANCELLED.

## 3.8 Internet y Retrofit ★★ (Clase 4.2)

Permisos `INTERNET` y `ACCESS_NETWORK_STATE` (normales: no se piden en ejecución).
HTTP sin TLS: `android:usesCleartextTraffic="true"`.
Estado de red: `ConnectivityManager` + `NetworkCapabilities.hasTransport(TRANSPORT_WIFI / CELLULAR / ETHERNET)`.
Emulador: la diapositiva da `10.0.2.1` al emulador y **`10.0.2.2` a la PC** (usar este, no `localhost`).

```groovy
implementation 'com.squareup.retrofit2:retrofit:2.9.0'
implementation 'com.google.code.gson:gson:2.10'
implementation 'com.squareup.retrofit2:converter-gson:2.9.0'
```

```java
public interface TypicodeService {
    @GET("/typicode/demo/profile")
    Call<Profile> getProfile();
}

TypicodeService service = new Retrofit.Builder()
        .baseUrl("https://my-json-server.typicode.com")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(TypicodeService.class);

service.getProfile().enqueue(new Callback<Profile>() {
    @Override
    public void onResponse(Call<Profile> call, Response<Profile> response) {
        if (response.isSuccessful()) { Profile profile = response.body(); }
    }
    @Override
    public void onFailure(Call<Profile> call, Throwable t) { t.printStackTrace(); }
});
```

- `enqueue` = asíncrono; `execute` = síncrono.
- GET con parámetros: `@Query("date") String date`
- POST: `@FormUrlEncoded` + `@POST` + `@Field("username")`
- Nombre JSON distinto: `@SerializedName("bd")`

## 3.9 Sensores y ubicación (Clase 5.2)

- Categorías: **movimiento**, **ambientales**, **posición**.
- Cámara, micrófono y GPS **no** cuentan como sensores del framework.
- `SensorManager`, `Sensor`, `SensorEvent`, `SensorEventListener`.
- Pasos: ver si existe → registrar listener → leer datos → desregistrar.

```java
SensorManager mSensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
Sensor acc = mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);   // null = no tiene

// onResume
mSensorManager.registerListener(listener, acc, SensorManager.SENSOR_DELAY_UI);
// onStop
mSensorManager.unregisterListener(listener);

public void onSensorChanged(SensorEvent e) {
    float x = e.values[0], y = e.values[1], z = e.values[2];
}
```

| Delay | Valor |
|---|---|
| `NORMAL` | 200 ms |
| `UI` | 60 ms |
| `GAME` | 20 ms |
| `FASTEST` | 0 ms |

Menos delay = más batería. Si la app depende del sensor: `<uses-feature ... android:required="true"/>`.

**Ubicación:** permisos `ACCESS_FINE_LOCATION` (precisa) y `ACCESS_COARSE_LOCATION` (aproximada).

```java
FusedLocationProviderClient client = LocationServices.getFusedLocationProviderClient(this);
client.getLastLocation().addOnSuccessListener(this, location -> {
    if (location != null) { location.getLatitude(); location.getLongitude(); }
});
```

Permisos en ejecución: `registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), ...)`.

## 3.10 Almacenamiento (Clase 7)

| Tipo | Se borra al desinstalar |
|---|---|
| Específico de la app (interno / externo) | sí |
| Compartido (MediaStore, Storage Access Framework) | **no** |
| SharedPreferences (llave-valor) | sí |
| Base de datos SQLite / Room | sí |

El interno **no necesita permisos**.

```java
openFileOutput(nombre, Context.MODE_PRIVATE)   // escribir (interno)
openFileInput(nombre)                          // leer
fileList();  deleteFile(nombre);
getFilesDir()  /  getExternalFilesDir(null)
Environment.MEDIA_MOUNTED                      // hay almacenamiento externo
Intent.ACTION_CREATE_DOCUMENT                  // el usuario elige dónde guardar
```

```java
SharedPreferences sp = getSharedPreferences("archivoConfiguraciones", MODE_PRIVATE); // compartidas
// getPreferences(MODE_PRIVATE) = solo de esa Activity
SharedPreferences.Editor edit = sp.edit();
edit.putString("nombre", "Pedro");
edit.apply();          // asíncrono (commit() = síncrono)
String n = sp.getString("nombre", "no presente");
```

`DownloadManager`: permiso `WRITE_EXTERNAL_STORAGE` solo hasta API 28.

**Room**

```java
@Entity(tableName = "job")
public class Trabajo implements Serializable {
    @PrimaryKey @NonNull private String jobId;
    private String jobTitle;
}

@Dao
public interface TrabajoDao {
    @Insert void insert(Trabajo trabajo);
    @Update void update(Trabajo trabajo);
    @Query("select * from job") List<Trabajo> listarTrabajos();
}

@Database(entities = {Trabajo.class}, version = 1)
public abstract class TrabajoDatabase extends RoomDatabase {   // singleton
    public abstract TrabajoDao trabajoDao();
}

Room.databaseBuilder(context.getApplicationContext(), TrabajoDatabase.class, "hr").build();
```

No se accede a la base de datos desde el UI thread.

## 3.11 Notificaciones (Clase 8.1)

Pasos: crear **canal** (obligatorio desde API 26) → crear la notificación → lanzarla.
Desde **Android 13** (API 33): permiso `POST_NOTIFICATIONS`.

```java
NotificationChannel channel = new NotificationChannel(channelId,
        "Canal notificaciones default", NotificationManager.IMPORTANCE_DEFAULT);
getSystemService(NotificationManager.class).createNotificationChannel(channel);

Intent intent = new Intent(this, MainActivity4.class);
PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
        PendingIntent.FLAG_IMMUTABLE);

NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
        .setSmallIcon(R.drawable.baseline_3p_24)
        .setContentTitle("Mi primera notificación")
        .setContentText("Esta es mi primera notificación en Android :D")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true);

NotificationManagerCompat.from(this).notify(1, builder.build());   // tras validar el permiso
```

Importancia: HIGH (sonido y emergente), DEFAULT (sonido), LOW (silencioso), MIN (solo en el panel).

---

# PARTE 4: PREGUNTAS DE PRÁCTICA

Responde sin mirar.

1. ¿Qué componente permite que un servicio encuentre a otro sin saber su IP?
2. ¿Cuál es la única restricción opcional de REST?
3. ¿Qué significa `lb://` en una ruta del Gateway?
4. Diferencia entre `predicates` y `filters`.
5. Con `StripPrefix=2` y `PrefixPath=/rh/empleado`, ¿a dónde llega `/api/employee/101`?
6. ¿En qué estado del Circuit Breaker no se hacen llamadas?
7. ¿Cuánto espera por defecto antes de pasar a semiabierto?
8. ¿Cuál es el umbral de fallas por defecto?
9. ¿Qué anotación activa los clientes Feign?
10. ¿Qué comando crea una imagen Docker?
11. En Firestore, ¿diferencia entre `set()` y `add()`?
12. ¿Cómo se sabe si hay un usuario logueado?
13. ¿Qué IP usa el emulador para llegar a tu PC?
14. ¿Qué método de `MutableLiveData` se usa desde un hilo secundario?
15. ¿Qué callbacks se ejecutan al rotar la pantalla?
16. ¿Qué almacenamiento sobrevive a desinstalar la app?
17. En MongoDB, ¿a qué equivale una tabla?
18. ¿Qué anotación convierte el JSON del cuerpo en un objeto?

## Respuestas

1. Eureka Server (discovery)
2. Code-on-demand
3. Destino por nombre en Eureka, con balanceo de carga
4. Predicates: cuándo aplica. Filters: cómo se modifica
5. `/rh/empleado/101`
6. Abierto
7. 60 segundos
8. 50 %
9. `@EnableFeignClients`
10. `docker build -t nombre:tag .`
11. `set` usa el ID que indicas; `add` lo genera
12. `FirebaseAuth.getInstance().getCurrentUser() != null`
13. `10.0.2.2`
14. `postValue()`
15. onPause, onStop, onDestroy, onCreate, onStart, onResume
16. El compartido
17. Colección
18. `@RequestBody`
