# DeliFast App (Android)

App móvil de **DeliFast** para los clientes: buscar negocios de su localidad, ver la carta,
hacer pedidos, seguir su estado en tiempo real, consultar el historial y comunicar incidencias.

## Tecnologías

- Kotlin y Jetpack Compose (Material 3)
- Gradle con Kotlin DSL y catálogo de versiones (`gradle/libs.versions.toml`)
- Previstas: Retrofit (API REST de `DeliFast_Backend`), supabase-kt (login y Realtime), Coil (imágenes), osmdroid (mapas)

| Dato | Valor |
|---|---|
| Paquete / applicationId | `dev.carlosmoran.delifast` |
| minSdk / targetSdk | 26 (Android 8.0) / 36 |
| JDK | 17 o superior (el que trae Android Studio) |

## Puesta en marcha

1. Abrir la carpeta `DeliFast_App` con **Android Studio** (*File → Open*).
2. Esperar a que termine el *Gradle sync*. Si Android Studio propone actualizar el plugin de Android (AGP) o Kotlin, se puede aceptar con el *AGP Upgrade Assistant*.
3. Crear o elegir un emulador (*Device Manager*) y pulsar *Run*.

Desde la terminal:

```bash
./gradlew assembleDebug      # genera app/build/outputs/apk/debug/app-debug.apk
./gradlew test               # tests unitarios
```

La URL de la API está en `app/build.gradle.kts` (`API_URL`). Por defecto apunta a `http://10.0.2.2:8080`,
que desde el emulador es el `localhost` del ordenador donde corre el backend.

## Estructura

```
app/src/main/java/dev/carlosmoran/delifast/
├── MainActivity.kt   punto de entrada (pantalla provisional)
└── ui/theme/         colores, tipografía y tema de DeliFast
```

Se irá organizando por capas (`data/`, `domain/`, `ui/<pantalla>/`) al implementar las pantallas del prototipo de Figma.

## Autor

Carlos Morán · Proyecto final del CFGS Desarrollo de Aplicaciones Multiplataforma.
