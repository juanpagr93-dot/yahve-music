# YAHVÉ MUSIC

Aplicación Android cristiana en español. Proyecto original e independiente.

## Estado actual — 0.2.0

La aplicación está en fase de prototipo técnico. Incluye:

- Base Android con Kotlin y Jetpack Compose.
- Navegación visual entre Inicio, Explorar, Biblioteca y Podcasts.
- Identidad visual negro, dorado y blanco.
- Dependencias Media3 (ExoPlayer y MediaSession).
- Servicio Android `PlaybackService` preparado para alojar la sesión de reproducción.
- Flujo de integración continua en GitHub Actions para compilar un APK de depuración.

**Importante:** la interfaz actual es demostrativa. El reproductor todavía no está conectado a controles de pantalla ni a un catálogo de audio. No hay canciones disponibles, descargas, persistencia de favoritos ni sincronización de cuenta. El servicio Media3 es la base técnica, no una función de reproducción ya terminada.

## Requisitos

- JDK 17
- Android SDK 35
- Gradle 8.9
- Android Gradle Plugin 8.7.3

## Compilar localmente

```bash
gradle assembleDebug
```

APK esperado: `app/build/outputs/apk/debug/app-debug.apk`.

Cada push a `main` y cada pull request ejecuta la compilación automática. El APK de depuración se publica como artefacto de GitHub Actions cuando el trabajo termina correctamente.

## Próximas etapas

1. Conectar la interfaz a `PlaybackService` mediante `MediaController`.
2. Añadir un catálogo con proveedores que autoricen la reproducción y el uso de sus metadatos.
3. Implementar podcasts RSS con gestión de errores y carga asíncrona.
4. Guardar favoritos y listas con Room o DataStore.
5. Añadir pruebas automatizadas, validar en dispositivo físico y preparar distribución.

## Identidad

- Nombre: YAHVÉ MUSIC
- Application ID: `com.yahvemusic.app`
- Idioma inicial: español
- Diseño: negro, dorado y blanco
- Publicidad: ninguna
