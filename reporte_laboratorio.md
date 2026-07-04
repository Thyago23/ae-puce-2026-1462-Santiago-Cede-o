# Reporte de Laboratorio Cedeño Santiago: Microservicio de Eventos con Spring Boot y AWS Cognito

Este documento resume el trabajo realizado y los problemas solucionados durante el desarrollo de la API de reservas de eventos, cumpliendo con la estructura de capas, la integración de Spring Data JPA, y la seguridad con AWS Cognito.

## 1. Configuración de Seguridad y Solución de Errores 401

Uno de los principales retos fue asegurar los endpoints privados y evitar el error **401 Unauthorized**.
Para ello, el proyecto se configuró como un **OAuth2 Resource Server** que valida los JWT generados por un User Pool de prueba de AWS Cognito. 

Se implementó el archivo `SecurityConfig.kt` que establece las reglas de acceso:

```kotlin
@Configuration
class SecurityConfig {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // Catálogo de eventos público
                    .requestMatchers(HttpMethod.GET, "/api/events", "/api/events/**").permitAll()
                    // Endpoints privados requieren autenticación
                    .anyRequest().authenticated()
            }
            .oauth2ResourceServer { oauth2 -> oauth2.jwt { } }
        return http.build()
    }
}
```

Adicionalmente, se apuntó el `issuer-uri` al User Pool de Cognito en el `application.yml` para que Spring valide automáticamente las firmas de los tokens:
```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: https://cognito-idp.us-east-1.amazonaws.com/us-east-1_yzwNALI2A
```

Con estas configuraciones y enviando un `access_token` válido en Postman por medio de la cabecera `Authorization: Bearer <token>`, logramos resolver exitosamente el problema de autorización (401).

## 2. Resolución del Error 400 Bad Request en Postman

Al realizar peticiones `POST`, nos topamos con un error **400 Bad Request**. Este error fue provocado porque el motor de deserialización (Jackson) no lograba mapear el JSON enviado en Postman hacia los Data Classes (DTOs) de Kotlin de forma correcta, ya sea por uso de claves (nombres de variable) incorrectas o tipos de datos erróneos.

Para solucionarlo, definimos las siguientes estructuras JSON exactas que se mapean de manera transparente a sus respectivos DTOs:

### A. Creación de Asistentes (`AttendeeRequest`)
Atributos requeridos: `name` y `email`.
```json
{
    "name": "María Pérez",
    "email": "maria.perez@example.com"
}
```

### B. Creación de Eventos (`EventRequest`)
Atributos requeridos: `name`, `venue` (lugar) y `totalTickets`.
```json
{
    "name": "Conferencia Magistral",
    "venue": "Auditorio Central PUCE",
    "totalTickets": 150
}
```

### C. Creación de Reservas (`ReservationRequest`)
Atributos requeridos: `attendeeId` y `eventId`.
```json
{
    "attendeeId": 1,
    "eventId": 1
}
```

## 3. Manejo de Errores con GlobalExceptionHandler (404 Not Found)

Durante las pruebas, al tratar de realizar una reserva con IDs inexistentes en la base de datos (por ejemplo, IDs aleatorios o datos no inicializados), era crucial prevenir que la aplicación arrojara errores internos genéricos.

El servicio `ReservationService` comprueba primero la existencia del Asistente y del Evento mediante los Repositorios de Spring Data JPA. Si no encuentra los datos, lanza sus respectivas excepciones personalizadas (`AttendeeNotFoundException` o `EventNotFoundException`).

El sistema maneja esto de forma unificada gracias al `GlobalExceptionHandler`, que usa la anotación `@RestControllerAdvice` para capturar dichas excepciones antes de que lleguen al cliente:

```kotlin
@ExceptionHandler(AttendeeNotFoundException::class, EventNotFoundException::class, ReservationNotFoundException::class)
fun handleNotFound(ex: RuntimeException): ResponseEntity<ExceptionResponse> {
    return ResponseEntity(ExceptionResponse(ex.message ?: "Error", "ReservationService"), HttpStatus.NOT_FOUND)
}
```

Gracias a este patrón, cuando enviamos en Postman una petición apuntando a un `attendeeId: 999` (inexistente), el API no sufrió ninguna rotura ni devolvió un *Internal Server Error (500)*. En lugar de eso, la excepción de negocio fue capturada y transformada limpiamente en un estado HTTP **404 Not Found** acompañado del mensaje descriptivo de la clase `ExceptionResponse`, demostrando una arquitectura confiable y tolerante a fallos.
