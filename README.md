# Aprendo IA Jugando en Santiago

**Nombre del proyecto:** Aprendo IA Jugando en Santiago  
**Integrantes:** Lorenzo Stephens y Autumn Arcos

## Funcionalidades

- Registro e inicio de sesión de estudiantes y staff con contraseñas BCrypt y JWT.
- Descubrimiento de servicios por Eureka.
- Administración de ubicaciones georreferenciadas y códigos QR.
- Asignación de dos temas de IA por estudiante y publicación de cápsulas.
- Registro idempotente de escaneos, videos y selfies, con premios, progreso e historial.
- Swagger/OpenAPI, validación de solicitudes y manejo uniforme de errores.
- Pruebas unitarias con cobertura JaCoCo mínima de 80% por microservicio.
- La app Android exige Eureka y los tres servicios antes de mostrar sus pantallas.
- No hay modo local: si falta Eureka o cualquiera de los microservicios, Android muestra un error bloqueante y no permite entrar al juego.
- Mapa de OpenStreetMap con marcadores QR y ubicación GPS.
- Clima de Santiago desde Open-Meteo, consultado por Retrofit aparte de SQLite y las APIs propias.

## Microservicios y puertos

| Componente | Puerto | Responsabilidad |
| --- | ---: | --- |
| Eureka Server | 8761 | Registro y descubrimiento |
| Identity Service | 8081 | Cuentas, autenticación y perfiles |
| Learning Service | 8082 | Temas, asignaciones y cápsulas |
| Exploration Service | 8083 | Lugares QR, visitas, premios y progreso |
| Shared Kernel | — | JWT, errores y respuestas compartidas |

Cada servicio de dominio usa su propia base H2 bajo data/. El lanzador inicia H2 por TCP local en el puerto 9092 para Identity. Exploration llama a Identity y Learning mediante OpenFeign y Eureka.

## Endpoints utilizados

### Eureka
- GET /actuator/health

### Identity Service (http://localhost:8081)
- GET /api/health
- POST /api/auth/register
- POST /api/auth/login
- GET /api/users/me
- GET /api/users/{id} (staff autorizado)

### Learning Service (http://localhost:8082)
- GET /api/health
- GET /api/learning/topics
- GET /api/learning/assignments/me
- PUT /api/learning/assignments/{studentId} (ADMIN o CONTENT_CREATOR)
- GET /api/learning/capsules?locationId={id}
- GET /api/learning/capsules/location/{locationId} (consulta interna)
- POST /api/learning/capsules (ADMIN o CONTENT_CREATOR)

### Exploration Service (http://localhost:8083)
- GET /api/health
- GET /api/locations
- POST /api/locations (ADMIN)
- POST /api/adventures/scans
- POST /api/adventures/selfies
- POST /api/adventures/videos/{locationId}
- GET /api/adventures/progress/me
- GET /api/adventures/history/me

### API externa

La app consume por un cliente Retrofit independiente:
- GET https://api.open-meteo.com/v1/forecast
- Parámetros: latitude=-33.4489, longitude=-70.6693, current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code y timezone=America/Santiago.
- No requiere API key para este uso. La respuesta solo alimenta la tarjeta del clima: no se guarda en Room ni se manda a los microservicios.

Leaflet dibuja el mapa usando mosaicos de OpenStreetMap; su atribución queda visible en el mapa.

### Swagger

- Eureka: http://localhost:8761/swagger-ui.html (HTTP Basic).
- Identity: http://localhost:8081/swagger-ui.html
- Learning: http://localhost:8082/swagger-ui.html
- Exploration: http://localhost:8083/swagger-ui.html

OpenAPI JSON: /v3/api-docs en cada microservicio.

## Pasos para ejecutar

### 1. Requisitos

JDK 21 o posterior, Maven 3.9.6 o posterior, Android Studio con Android SDK 36, emulador o teléfono e Internet para la primera compilación, el clima y los mosaicos. Se necesita un JDK completo (incluye `javac`), no basta con instalar solo Java Runtime.

### 2. Compilar y revisar cobertura

Desde la carpeta raíz del proyecto (por ejemplo, C:\JugandoEnSantiagoBackend), ejecuta en PowerShell:

    java -version
    javac -version
    mvn --version
    mvn -s .\maven-settings.xml clean verify

Verify ejecuta pruebas y valida 80% JaCoCo para Identity, Learning y Exploration. Reportes HTML: identity-service\target\site\jacoco, learning-service\target\site\jacoco y exploration-service\target\site\jacoco.

### 3. Levantar y detener

Desde la raíz del proyecto (por ejemplo, C:\JugandoEnSantiagoBackend):

    .\start-backend.cmd
    .\stop-backend.cmd

El lanzador comprueba un JDK 21 completo (Java y javac) y Maven 3.9.6, empaqueta los módulos, levanta H2 local en 9092, luego Eureka y los tres servicios como procesos ocultos, espera sus checks de salud y deja los logs en .runtime\logs. stop-backend.cmd detiene los servicios y H2 en orden inverso. En Windows busca el JDK en `JAVA_HOME` y en las ubicaciones comunes de instalación; así evita usar por accidente el lanzador `javapath` de Oracle que puede aparecer antes en `PATH`. Si instalaste el JDK en una ruta no estándar, define `JAVA_HOME` con la carpeta del JDK. Maven debe estar instalado y disponible en `PATH`. Las rutas del proyecto se calculan desde la ubicación del lanzador, incluso si la carpeta tiene espacios. Maven usa el repositorio estándar de cada usuario (~/.m2/repository), no una carpeta de otro computador. La primera compilación requiere Internet para descargar dependencias. El archivo .cmd invoca PowerShell para que la directiva local de ejecución de scripts no bloquee el inicio.

Si todos los servicios ya están activos, el lanzador lo detecta y no recompila los JAR que están en uso. Para reiniciar o reconstruir, ejecuta primero stop-backend.cmd. Si un puerto aparece ocupado, identifica el PID con `netstat -ano | findstr :8761` (repite con 8081, 8082, 8083 y 9092) y libera ese proceso antes de iniciar; ejecuta `stop-backend.cmd` solo si confirmas que corresponde a este backend. El lanzador también se detiene sin recompilar si Windows impide comprobar los puertos locales.

Para iniciar manualmente en terminales separadas, abre primero una terminal para H2, antes de arrancar Identity:

    $h2Dir = Get-ChildItem "$env:USERPROFILE\.m2\repository\com\h2database\h2" -Directory | Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
    $h2Jar = Join-Path $h2Dir.FullName "h2-$($h2Dir.Name).jar"
    java -cp $h2Jar org.h2.tools.Server -tcp -tcpPort 9092 -baseDir .\data -ifNotExists

Luego, en otras terminales, ejecuta en este orden: 

    mvn -s .\maven-settings.xml -pl eureka-server spring-boot:run
    mvn -s .\maven-settings.xml -pl identity-service spring-boot:run
    mvn -s .\maven-settings.xml -pl learning-service spring-boot:run
    mvn -s .\maven-settings.xml -pl exploration-service spring-boot:run

### 4. Probar con Postman

Importa postman\AprendoIAJugando.postman_collection.json. Para editar URLs, importa también postman\AprendoIAJugando.local.postman_environment.json. Ejecuta en orden: registra estudiante, inicia sesión staff, carga temas y ubicación, asigna temas, publica cápsula y prueba escaneo, selfie, video, progreso e historial.

Cuentas de desarrollo:
- ADMIN: admin@jugandoensantiago.cl / Admin1234!
- CONTENT_CREATOR: gencont@jugandoensantiago.cl / GenCont123!

Se pueden cambiar con DEMO_ADMIN_EMAIL, DEMO_ADMIN_PASSWORD, DEMO_CREATOR_EMAIL y DEMO_CREATOR_PASSWORD. Desactiva las cuentas en producción con DEMO_USERS_ENABLED=false. Cambia APP_JWT_SECRET por un secreto aleatorio de al menos 32 bytes.

### 5. Abrir Android Studio

1. Abre la carpeta del frontend, por ejemplo C:\JugandoEnSantiago.
2. Ejecuta primero Eureka y los tres microservicios.
3. Espera el mensaje Backend listo. Si algún servicio falta, la pantalla de error bloquea el acceso; usa Reintentar conexión después de levantarlo.
4. En el emulador Android, `10.0.2.2` apunta al PC. Ese host no sirve en un teléfono físico.
5. Para un teléfono físico, conecta el teléfono y el PC del backend a la misma Wi-Fi (no una red de invitados). En el PC ejecuta `ipconfig` y copia la IPv4 del adaptador Wi-Fi conectado (no uses `127.0.0.1`). En el `local.properties` del frontend conserva `sdk.dir` y agrega `backendHost=<IPv4-del-PC>`, por ejemplo `backendHost=192.168.1.25`. Este archivo es local y está excluido de Git. Spring Boot escucha en todas las interfaces de red por defecto; `SERVER_ADDRESS` permite personalizar esa dirección.
6. Sincroniza Gradle y vuelve a instalar/ejecutar la app desde Android Studio. También puedes compilar con `-PbackendHost=<IPv4-del-PC>`; esa opción tiene prioridad sobre `local.properties`. Un APK compilado antes conserva la dirección antigua y debe reinstalarse.
7. En el PC del backend comprueba primero `http://localhost:8081/api/health`. Después prueba desde el teléfono `http://<IPv4-del-PC>:8081/api/health`; debe responder JSON con `"status":"UP"`. `localhost` en el teléfono apunta al propio teléfono, no al PC.
8. Si funciona en el PC pero no en el teléfono, abre PowerShell como administrador en el PC del backend y ejecuta `.\scripts\allow-phone-access.ps1`. El script agrega una regla entrante solo para el perfil de red privada, limitada a la subred local y a los puertos 8761, 8081, 8082 y 8083. No abras estos puertos en redes públicas. Si sigue sin responder, confirma que el teléfono no está en una red Wi-Fi de invitados con aislamiento de dispositivos.
9. Autoriza cámara y ubicación cuando Android las solicite. En un emulador sin cámara QR, usa el campo manual con los códigos de `GET /api/locations`.

### 6. Pruebas Android

Desde C:\JugandoEnSantiago:

    .\gradlew.bat testDebugUnitTest jacocoDebugCoverageVerification

La regla de cobertura al 80% se aplica a las reglas compartidas de com.ejemplos.bars.domain. La prueba instrumental genera un QR y lo decodifica con ML Kit, el mismo decoder de CameraX:

    .\gradlew.bat connectedDebugAndroidTest

## Seguridad y límites de desarrollo

- Las APIs requieren Bearer JWT, excepto registro, inicio, salud y documentación.
- Identity usa BCrypt; Eureka protege consola y registro con HTTP Basic.
- H2, cuentas sembradas y secretos predeterminados son solo de desarrollo.
- La app usa HTTP sin TLS para el emulador local. Para redes reales, termina HTTPS en un proxy y cambia los secretos.
- La ubicación solo se pide al tocar el botón GPS; Android puede entregar una posición aproximada según el permiso elegido.

## Firma de APK

‎En el Frontend del proyecto, el archivo.jks está en la carpeta "almacen de claves", llamado "almacen"; la key tiene el alias "jugando" y contraseña "duoc1234", nombre y apellido "Autumn Arcos", unidad organizacional "Informática y Telecomunicaciones", organización "Duoc UC", ciudad "Santiago", estado o provincia "Región Metropolitana", y código de país "CL"; el APK quedó en la carpeta "app\release", llamado "app-release.apk"
