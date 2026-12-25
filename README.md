# YAHVÉ MUSIC

Aplicación Android cristiana en español. Proyecto original e independiente.

## Descargas

- **[Descargar APK para Android](https://github.com/juanpagr93-dot/yahve-music/releases/download/android-latest/app-debug.apk)** — enlace estable a la última compilación publicada automáticamente.
- **[Consultar disponibilidad para iOS](https://github.com/juanpagr93-dot/yahve-music):** todavía no existe una versión para iPhone ni un enlace de descarga de App Store/TestFlight.

Repositorio: https://github.com/juanpagr93-dot/yahve-music

## Estado actual — 1.0.0 (catálogo ampliado en desarrollo)

La aplicación está en fase de desarrollo. Incluye:

- Base Android con Kotlin y Jetpack Compose.
- Interfaz en español con identidad visual negro, dorado y blanco.
- Navegación entre Inicio, Explorar, Biblioteca, Podcasts, YouTube y Biblia.
- Sección YouTube conectada a YouTube Data API para buscar canciones y podcasts con miniaturas, título, canal y fecha.
- Los resultados se abren en el reproductor oficial de YouTube.
- La clave API se configura como secreto `YOUTUBE_API_KEY` en GitHub Actions; nunca debe escribirse directamente en el código.
- Sugerencias temáticas de adoración, alabanza, himnos, estudios bíblicos, teología y predicaciones.
- Apertura de resultados en la aplicación o sitio oficial de YouTube; no extrae ni descarga audio protegido.
- Sección Biblia con consulta de pasajes en Reina-Valera 1960 (RVR1960), mediante Bible Gateway.
- Búsqueda de referencias bíblicas y accesos rápidos a lecturas sugeridas.
- Motor Media3 (ExoPlayer) y servicio Android MediaSession.
- Interfaz conectada al servicio mediante MediaController.
- Buscador de podcasts mediante el directorio público de Apple Podcasts: consulta programas, autores, portadas y feeds RSS disponibles.
- Lector de feeds RSS de podcasts: permite seleccionar un feed encontrado o introducir una URL, consultar episodios y mostrar los que publican un enlace directo de audio.
- Reproducción de episodios RSS mediante ExoPlayer cuando el enlace de audio es accesible y compatible.
- Favoritos de episodios guardados localmente con SharedPreferences; permanecen al cerrar la aplicación.
- Biblioteca que muestra los episodios favoritos y permite reproducirlos o quitarlos.
- Listas de reproducción personalizadas: crear, eliminar y conservar listas localmente.
- Catálogo musical en Explorar con búsqueda por título o artista a través de Internet Archive.
- Filtro de resultados a grabaciones cuya ficha declara dominio público o licencias Creative Commons BY / BY-SA.
- Reproducción mediante ExoPlayer y opción de guardar resultados como favoritos.
- Opción para añadir los episodios favoritos a una lista y reproducir el primer episodio disponible.
- GitHub Actions configurado para compilar el APK y publicar la última compilación en una versión de GitHub Releases.

## Biblia RVR1960

La sección Biblia permite escribir una referencia (por ejemplo, Juan 3:16 o Romanos 8) y abrirla en Reina-Valera 1960. El texto se consulta en Bible Gateway. YAHVÉ MUSIC no incluye una copia local del texto completo de RVR1960; su disponibilidad y uso están sujetos a las condiciones del proveedor y a los derechos de la traducción.

## Límites actuales

- El catálogo es un buscador externo de grabaciones abiertas; no es un catálogo comercial ni garantiza que todas las grabaciones sean de música cristiana.
- La disponibilidad y reproducción dependen de Internet Archive y de la accesibilidad del archivo. La licencia se muestra para orientar la consulta; debe revisarse la ficha original antes de reutilizar una grabación.
- Las descargas musicales dentro de la aplicación y la sincronización de cuenta están pendientes.
- La reproducción depende de que el feed RSS y el servidor permitan el acceso directo al audio. La aplicación no descarga ni desbloquea contenido protegido.
- La lectura bíblica requiere conexión a Internet y se abre en un servicio externo.
- La aplicación iOS todavía no está desarrollada ni publicada.
- La compilación automática no sustituye las pruebas en dispositivos Android físicos.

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

Cada push a `main` ejecuta la compilación automática. Si termina correctamente, el APK se publica en el enlace estable de descargas de Android indicado arriba.

## Identidad

- Nombre: YAHVÉ MUSIC
- Application ID: `com.yahvemusic.app`
- Idioma inicial: español
- Diseño: negro, dorado y blanco
- Publicidad: ninguna

## iOS

La versión para iPhone está pendiente. Este proyecto actualmente contiene únicamente la aplicación Android; el enlace de iOS se publicará cuando exista una versión compilada, probada y distribuible.


### Configuración de YouTube Data API

1. Habilita YouTube Data API v3 en un proyecto de Google Cloud y crea una clave API.
2. En GitHub abre Settings → Secrets and variables → Actions → New repository secret.
3. Usa `YOUTUBE_API_KEY` como nombre y pega la clave como valor.
4. Ejecuta nuevamente el workflow Android. Sin ese secreto, la aplicación compila, pero la búsqueda en YouTube mostrará un aviso de configuración pendiente.

La API permite descubrir metadatos y enlaces; la reproducción se realiza en YouTube. La aplicación no descarga ni extrae audio.
