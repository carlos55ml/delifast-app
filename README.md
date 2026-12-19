# DeliFast App (Android)

App móvil de **DeliFast** para los clientes: buscar negocios de su localidad, ver la carta,
hacer pedidos, seguir su estado en tiempo real, consultar el historial y comunicar incidencias.

## Tecnologías

- Kotlin y Jetpack Compose (Material 3)
- Gradle con Kotlin DSL y catálogo de versiones (`gradle/libs.versions.toml`)
- Arquitectura MVVM: pantallas de Compose + ViewModel + repositorios
- Navigation Compose con rutas tipadas (`@Serializable`)
- Hilt para la inyección de dependencias
- Retrofit + kotlinx.serialization para la API REST de `DeliFast_Backend`
- supabase-kt (Auth) para el inicio de sesión
- Coil para las imágenes
- Previstos: Supabase Realtime (seguimiento) y osmdroid (mapa del repartidor)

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

## Datos simulados o reales

Igual que la web, la app puede funcionar **sin backend ni Supabase**, con datos de ejemplo. Se
controla con `secrets.properties` en la raíz (copiar de `secrets.properties.example`; no se sube a git):

| Clave | Por defecto | Qué hace |
|---|---|---|
| `API_MOCK` | `true` | `true`: negocios, carta y pedidos de ejemplo (`data/mock`). `false`: llama a `API_URL`. |
| `API_URL` | `https://api.delifast.es` | Backend desplegado en Railway. Para uno local, `http://10.0.2.2:8080` (`10.0.2.2` es el `localhost` del ordenador visto desde el emulador). |
| `AUTH_MOCK` | `true` | `true`: entra con cualquier email y una contraseña de 6+ caracteres. `false`: Supabase Auth. |
| `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY` | vacías | Solo con `AUTH_MOCK=false`. |

En modo simulado, al hacer un pedido el seguimiento avanza solo de estado cada 8 segundos.

La app sigue el contrato `DeliFast_Backend/docs/api/openapi.yaml` (v0.8.0). Los endpoints que usa
y las reglas que copia el simulador están en [`docs/api-cliente.md`](docs/api-cliente.md).

## Estructura

```
app/src/main/java/dev/carlosmoran/delifast/
├── DeliFastApplication.kt   arranca Hilt
├── MainActivity.kt          única Activity: pinta DeliFastNavHost
├── domain/model/            datos de la app (Negocio, Producto, Pedido...), también son el JSON de la API
├── data/
│   ├── repository/          interfaces de los repositorios + carrito en memoria
│   ├── remote/              Retrofit: endpoints, token, errores e implementación real
│   ├── mock/                datos y repositorios simulados
│   └── auth/                sesión: Supabase o simulada
├── di/DatosModule.kt        Hilt: elige real o simulado según secrets.properties
└── ui/
    ├── theme/               colores, tipografías (Poppins/Inter) y formas de Figma
    ├── components/          piezas reutilizables: botón degradado, chips, tarjetas, estados...
    ├── navigation/          rutas, barra inferior y NavHost (flujo de Figma)
    └── splash/ auth/ inicio/ negocio/ producto/ carrito/ seguimiento/ pedidos/ perfil/ direccion/
                             una carpeta por pantalla: XxxScreen.kt + XxxViewModel.kt
```

### Cómo encaja todo (MVVM)

1. La **pantalla** (`XxxScreen`) pinta un `XxxUiState` y, cuando el usuario toca algo, llama a una
   función del ViewModel (`viewModel.entrar()`).
2. El **ViewModel** guarda el estado en un `StateFlow`, pide datos a los repositorios dentro de
   `viewModelScope.launch { ... }` y actualiza el estado. Sobrevive a los giros de pantalla.
3. Los **repositorios** son interfaces; Hilt (`di/DatosModule.kt`) les da la implementación real
   (Retrofit/Supabase) o la simulada. Ni la pantalla ni el ViewModel saben cuál es.

Para añadir una pantalla: crear `ui/xxx/XxxScreen.kt` y `XxxViewModel.kt` (con `@HiltViewModel` e
`@Inject constructor`), añadir su ruta en `ui/navigation/Rutas.kt` y un `composable<RutaXxx>` en
`DeliFastNavHost.kt`.

## Versiones

AGP 8.13, Kotlin 2.2.20 y Hilt 2.57.2 van juntos: Hilt 2.59+ exige AGP 9 y no lee metadatos de
Kotlin 2.3 con la versión anterior. Si Android Studio propone subir AGP a 9, hay que subir a la vez
Kotlin y Hilt (y quitar el plugin `kotlin-android`, que AGP 9 ya incluye).

Las fuentes Poppins e Inter (`res/font`) son de Google Fonts, con licencia SIL Open Font License.

## Autor

Carlos Morán · Proyecto final del CFGS Desarrollo de Aplicaciones Multiplataforma.
