# YAHVÉ MUSIC

Aplicación Android cristiana en español. Proyecto original e independiente.

## Estado actual — 0.6.0

La aplicación está en fase de desarrollo. Incluye:

- Base Android con Kotlin y Jetpack Compose.
- Interfaz en español con identidad visual negro, dorado y blanco.
- Navegación entre Inicio, Explorar, Biblioteca y Podcasts.
- Motor Media3 (ExoPlayer) y servicio Android MediaSession.
- Interfaz conectada al servicio mediante MediaController.
- Lector de feeds RSS de podcasts: permite introducir una URL, consultar episodios y mostrar los que publican un enlace directo de audio.
- Reproducción de episodios RSS mediante ExoPlayer cuando el enlace de audio es accesible y compatible.
- Favoritos de episodios guardados localmente con SharedPreferences; permanecen al cerrar la aplicación.
- Biblioteca que muestra los episodios favoritos y permite reproducirlos o quitarlos.
- Listas de reproducción personalizadas: crear, eliminar y conservar listas localmente.
- Catálogo musical en Explorar con búsqueda por título o artista a través de Internet Archive.
- Filtro de resultados a grabaciones cuya ficha declara dominio público o licencias Creative Commons BY / BY-SA.
- Reproducción mediante ExoPlayer y opción de guardar resultados como favoritos.
- Opción para añadir los episodios favoritos a una lista y reproducir el primer episodio disponible.
- GitHub Actions configurado para compilar un APK de depuración y publicarlo como artefacto.

## Límites actuales

- El catálogo es un buscador externo de grabaciones abiertas; no es un catálogo comercial ni garantiza que todas las grabaciones sean de música cristiana.
- La disponibilidad y reproducción dependen de Internet Archive y de la accesibilidad del archivo. La licencia se muestra para orientar la consulta; debe revisarse la ficha original antes de reutilizar una grabación.
- Las descargas y la sincronización de cuenta están pendientes.
- La reproducción depende de que el feed RSS y el servidor permitan el acceso directo al audio. La aplicación no descarga ni desbloquea contenido protegido.
- La compilación y las pruebas en un dispositivo Android deben confirmarse en cada versión.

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

1. Validar la compilación y corregir errores de integración.
2. Mejorar compatibilidad con variantes RSS/Atom y metadatos de episodios.
3. Ampliar las listas con edición individual de episodios y controles de reproducción.
4. Ampliar el catálogo con fuentes adicionales y mostrar atribución/licencia con mayor detalle.
5. Añadir pruebas automatizadas y validar reproducción en dispositivo físico.

## Identidad

- Nombre: YAHVÉ MUSIC
- Application ID: `com.yahvemusic.app`
- Idioma inicial: español
- Diseño: negro, dorado y blanco
- Publicidad: ninguna
