# MPAZ PRO 1.º — EVA 3

## Descripción del proyecto

Este proyecto corresponde a la Evaluación 3 de Desarrollo de Aplicaciones Móviles

Continuamos la aplicación **MPAZ PRO 1.º**, basada en el caso de la Escuela Escritora Marcela Paz. En esta evaluación la conectamos a un backend con Spring Boot para que el material educativo lo carguen los docentes, lo autorice la Jefatura UTP y lo pueda usar cada estudiante, incluso sin internet

El backend está en otro repositorio: **Backend-App-Moviles**

## Qué se agregó en la EVA 3

- Inicio de sesión real contra el servidor, con un token JWT
- Tres perfiles con permisos distintos: Estudiante, Docente y Jefatura UTP
- Navegación segura: cada perfil solo puede abrir sus propias pantallas
- El docente carga material con alternativas y una imagen o audio
- La Jefatura UTP aprueba, rechaza (con motivo), publica y deshabilita el material, y también puede cargar material propio con archivo
- El estudiante ve solo el material publicado, tiene una barra de avance y responde evaluaciones que corrige el servidor
- El estudiante puede descargar los recursos para verlos sin conexión

## Tecnologías utilizadas

- **Kotlin** y **Jetpack Compose** para programar la app y crear las pantallas
- **Material Design 3** para los componentes
- **Navigation Compose** para moverse entre pantallas
- **ViewModel** para la lógica de cada pantalla
- **Retrofit y OkHttp** para comunicarse con el backend
- **Room (SQLite)** para guardar una copia de los contenidos en el teléfono

## Cómo funciona cada perfil

### Docente
Puede cargar material con título, explicación, pregunta, alternativas e imagen o audio. El material queda en revisión hasta que la Jefatura UTP lo autorice

### Jefatura UTP
Revisa el material que llega: puede aprobarlo, rechazarlo escribiendo el motivo, publicarlo o deshabilitarlo. También puede crear material propio con un archivo adjunto

### Estudiante
En **Mis contenidos** ve lo que está publicado. Puede descargar los recursos, responder la evaluación y ver su avance en una barra de progreso

## Funcionamiento sin conexión

Cuando el estudiante abre sus contenidos, la app los guarda en Room. Si después no hay internet, se muestra esa copia. Los archivos descargados quedan en el teléfono y se pueden abrir sin conexión

## Usuarios de prueba

La contraseña de los tres es `1234`

| Perfil | Correo |
|---|---|
| Estudiante | estudiante01@mpazpro.test |
| Docente | docente01@mpazpro.test |
| Jefatura UTP | utp01@mpazpro.test |

## Cómo ejecutar el proyecto

1. Descargar o clonar este repositorio y abrirlo en Android Studio
2. Arrancar el backend (ver el README de **Backend-App-Moviles**)
3. Conectar el emulador, o el teléfono por cable, y ejecutar en la terminal:

```powershell
adb reverse tcp:8080 tcp:8080
```

4. Presionar **Run** en Android Studio

La dirección del servidor está en `remote/ApiClient.kt`. Por defecto usa `localhost:8080`, que funciona con el comando anterior. Si se prueba en un teléfono por WiFi, hay que poner la IP del computador

La app necesita Android 7.0 (API 24) o superior

## Estructura del proyecto

```
app/src/main/java/cl/duoc/evaluacion2/
├── remote/       comunicación con el backend (Retrofit)
├── local/        base de datos del teléfono (Room)
├── session/      perfil de quien inició sesión y permisos de pantalla
├── navigation/   rutas de la aplicación
├── viewmodel/    lógica de cada pantalla
├── screens/      pantallas
└── ui/theme/     colores y tipografía
```

## Cosas que quedaron pendientes

- El avance del estudiante se guarda solo en el teléfono, no en el servidor
- Responder la evaluación necesita internet, porque la corrige el servidor
- El registro de nuevos estudiantes está desactivado, se usan los usuarios de prueba
- La conexión con el servidor es HTTP, pensada para pruebas
- Las actividades de la EVA 2 (por ejemplo Matemática) siguen en la aplicación

## Autor

Alejandro Salazar
