# Aura

Aplicación Android en **Kotlin + Jetpack Compose (Material 3)** para explorar, diseñar y compartir experiencias de escucha espacial en **entornos híbridos** (físico y digital) mediante **escenarios del mundo procedurales**, **audio estéreo multicapa**, **sensores corporales y ambientales**, y **portales QR** (`A → B`).

Entiende el espacio como un entramado de dinámicas y flujos —apertura, densidad, cadencia y dirección— que conectan el cuerpo con lugares reales o imaginados.

---

## Características principales

- **4 escenarios del mundo ("gemelos sonoros" procedurales)** (`model/AuraModels.kt`, `audio/SpatialAuraAudioEngine.kt`)
  - **Calles de Tokio** (`OA-TOKIO1`): tránsito fluido, lluvia fina y destellos de cruce peatonal.
  - **Wall Street** (`OA-WALLST`): cañón urbano denso, pulso grave y oleadas de actividad.
  - **Estatua de la Libertad** (`OA-LIBERT`): horizonte abierto, brisa marina y oleaje suave en la bahía.
  - **Teotihuacán** (`OA-TEOTIH`): amplitud monumental, viento seco sobre piedra y pulso grave espaciado.
  - Cada escenario incluye portada propia, parámetros de apertura/densidad/azimut, pista de lugar y acceso directo para abrir, editar en Estudio o compartir por QR.
- **Motor de audio estéreo multicapa + ASMR dual** (`audio/SpatialAuraAudioEngine.kt`)
  - Síntesis en tiempo real que combina capa armónica, escenario espacial independiente (`sceneAzimuthDeg`, `sceneOpenness`, `sceneDensity`, `sceneLevel`) y textura ASMR opcional.
  - **Capa ASMR orgánica:** Arena suave (`SAND_BRUSH`), Lluvia cercana (`CLOSE_RAIN`), Brisa / aire (`BREATH_WIND`), Hojas secas (`DRY_LEAVES`).
  - **Capa ASMR cristalina:** Chispas de cuarzo (`QUARTZ_SPARKS`), Gotas de cristal (`GLASS_DROPS`), Cuenco etéreo (`SINGING_BOWL`).
  - 4 demos ASMR adicionales listas para probar (`OA-ARENA1`, `OA-LLUVIA`, `OA-CUARZO`, `OA-CUENCO`).
- **Estudio v2 y reproductor inmersivo** (`ui/screens/StudioScreen.kt`, `ui/screens/StudioSceneControls.kt`, `ui/screens/AuraPlayerScreen.kt`)
  - Navegación directa en 3 pestañas: **Comunidad · Estudio · Perfil**.
  - **Radar espacial de doble capa** (`ui/components/AuraWaveCanvas.kt`) con orbe corporal arrastrable, ancla romboidal del escenario, línea de conexión y marcador de frente (`0°`).
  - 4 pestañas de edición en Estudio: **Lugar · Cuerpo · Capas · Portal**.
  - Acciones rápidas: **Partir de un lugar**, **Explorar flujo** (generador de combinaciones), **Fijar frente aquí** (calibración de brújula) y **pista guiada para portal QR** (`portalHint`).
  - Superposición visual animada sobre fondo oscuro o vista real opcional con **CameraX**.
- **Sensores y háptica corporal** (`audio/SpatialOrientationTracker.kt`, `audio/SpatialHapticsController.kt`)
  - `ROTATION_VECTOR`: rumbo (azimut), calibración de frente (`frontOffsetDeg`), inclinación y postura sugerida (`LYING_DOWN`, `RECLINING`, `WALKING`).
  - `ACCELEROMETER`: energía de movimiento que responde al caminar.
  - `PROXIMITY`: modo cercano (`isNearField`) que aproxima el audio y refuerza el halo visual.
  - `TYPE_LIGHT` (opcional): adaptación suave del escenario a la luz ambiental del entorno.
  - Háptica opcional sincronizada con micropulsos suaves en la zona corporal seleccionada (`CROWN`, `HANDS`, `FEET`, `BODY_SWEEP`).
- **Portales QR híbridos e intercambio A → B** (`data/QrPortalUtils.kt`, `ui/components/QrPortalDialog.kt`, `ui/screens/QrScannerScreen.kt`)
  - Cada aura pública genera un código `OA-XXXXXX`, enlace profundo (`ondaaura://aura/<código>`) y tarjeta PNG (**900×1220 px**) con el escenario y la pista de lugar para compartir o imprimir.
  - Escáner QR en vivo (**CameraX + ML Kit Barcode Scanning**) con entrada manual de código.
  - Bandeja **Recibidas** en el perfil del usuario y flujo de **Remezclar** (`remixedFromId`).

---

## Alcance técnico y limitaciones honestas

- El audio de Aura es **síntesis estéreo procedural** en tiempo real con paneo, retardo interaural aproximado (ITD/Haas) y filtrado de apertura/elevación. **No** utiliza grabaciones reales de campo ni espacialización **HRTF con seguimiento de cabeza** completo.
- Se recomienda probar el balance de audio, la brújula, el sensor de luz ambiental y el escáner QR en un **teléfono físico con auriculares**.
- El esquema de enlaces profundos `ondaaura://aura/<código>` y el `applicationId` `com.aistudio.ondaaura.qxmrkv` se mantienen para conservar compatibilidad con códigos QR existentes y la configuración de Firebase.

---

## Arquitectura y estructura del proyecto

```text
.
├── app/
│   ├── build.gradle.kts                  # Configuración Android (v2.0, compileSdk 37, targetSdk 37, minSdk 24)
│   ├── google-services.json              # Configuración de Firebase para com.aistudio.ondaaura.qxmrkv
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       # Permisos, FileProvider (tarjetas QR) y deep link ondaaura://aura
│       │   ├── res/                      # Portadas de escenarios, fuentes locales, iconos adaptativos y strings
│       │   └── java/com/example/
│       │       ├── MainActivity.kt       # Entrada edge-to-edge, navegación 3 pestañas, deep links y overlays
│       │       ├── audio/
│       │       │   ├── SpatialAuraAudioEngine.kt     # Motor estéreo multicapa (escenarios + ASMR dual)
│       │       │   ├── SpatialHapticsController.kt   # Micropulsos hápticos opcionales
│       │       │   └── SpatialOrientationTracker.kt  # Rotación, calibración de frente, acelerómetro, proximidad y luz
│       │       ├── data/
│       │       │   ├── AuraRepository.kt             # CRUD y flujos en tiempo real en Firestore
│       │       │   ├── AuthHelper.kt                 # Google Sign-In vía Credential Manager
│       │       │   ├── FirestoreErrorHandler.kt      # Mapeo y registro de errores de Firestore
│       │       │   ├── QrPortalUtils.kt              # Generación de QR (ZXing), tarjeta PNG y FileProvider
│       │       │   └── ShareHelper.kt                # Compartir texto con escenario, pista y código de portal
│       │       ├── model/
│       │       │   └── AuraModels.kt                 # WorldScene, WorldScenePresets, AuraDemoPresets y PortalCodeGenerator
│       │       ├── viewmodel/
│       │       │   └── AuraViewModel.kt              # StateFlow/SharedFlow y coordinación audio-sensores-datos
│       │       └── ui/
│       │           ├── components/
│       │           │   ├── AuraCard.kt               # Tarjeta comunitaria con portada resuelta y acceso a QR
│       │           │   ├── AuraWaveCanvas.kt         # Radar espacial interactivo de doble capa
│       │           │   ├── BodyZoneMap.kt            # Mapa corporal interactivo (Escala 1)
│       │           │   ├── CameraArBackground.kt     # Fondo CameraX opcional
│       │           │   └── QrPortalDialog.kt         # Vista previa, copia y envío del portal QR
│       │           ├── screens/
│       │           │   ├── AuthScreen.kt             # Acceso con Google
│       │           │   ├── AuraPlayerScreen.kt       # Reproductor espacial con fondo de escenario y controles en vivo
│       │           │   ├── CommunityScreen.kt        # Carrusel de escenarios, demos ASMR, escáner QR y feed
│       │           │   ├── ProfileScreen.kt          # Mis auras, Guardadas y bandeja Recibidas
│       │           │   ├── QrScannerScreen.kt        # Escáner ML Kit + código manual
│       │           │   ├── StudioSceneControls.kt    # Controles de la pestaña Lugar, calibración y luz ambiental
│       │           │   └── StudioScreen.kt           # Estudio v2 (Lugar · Cuerpo · Capas · Portal)
│       │           └── theme/
│       │               ├── Color.kt
│       │               ├── Theme.kt
│       │               └── Type.kt
│       └── test/java/com/example/
│           ├── ExampleRobolectricTest.kt
│           ├── ExampleUnitTest.kt
│           └── WorldSceneModelTest.kt    # Pruebas de escenarios, AuraDraft.withScene, portadas y códigos QR
├── firebase-blueprint.json               # Esquema documental de las colecciones
├── firebase.json                         # Configuración de despliegue y emulador
├── firestore.rules                       # Reglas de seguridad zero-trust (con validación de escenarios y portales)
├── firestore.test.js                     # Pruebas automatizadas de reglas (node --test)
├── gradle/libs.versions.toml             # Catálogo de versiones de dependencias
└── metadata.json                         # Identidad de la app en AI Studio
```

### Stack principal

| Capa | Tecnología |
|---|---|
| UI / Navegación | Jetpack Compose (BOM `2026.06.01`), Material 3, Navigation Compose `2.8.9`, Coil `2.7.0` |
| Backend / Auth | Firebase BOM `35.1.0` (Firestore + Auth), Credential Manager `1.5.0` + Google ID `1.1.1` |
| Cámara / QR | CameraX `1.5.0`, ML Kit Barcode Scanning `17.3.0`, ZXing Core `3.5.3` |
| Build | AGP `9.1.1`, Kotlin `2.4.21`, Java 11, KSP `2.3.14` |
| Pruebas | JUnit `4.13.2`, Robolectric `4.16.1`, Node test runner (`node --test`) para reglas de Firestore |

---

## Esquema de datos y seguridad (Firebase)

- **Identificador de app:** `com.aistudio.ondaaura.qxmrkv`
- **Proyecto Firebase:** `gen-lang-client-0219247434`
- **Base de datos Firestore:** `ai-studio-android-ondaaura-d33e45ba-6e2e-4601-8227-a13fb229436f`

### Colecciones principales

| Ruta | Propósito | Acceso |
|---|---|---|
| `/users/{userId}` | Perfil privado del usuario autenticado | Solo propietario |
| `/users/{userId}/saved_auras/{auraId}` | Auras guardadas de la comunidad | Solo propietario |
| `/users/{userId}/received_auras/{auraId}` | Portales QR recibidos (`sceneId` opcional, textura, postura, zona y nota) | Solo propietario |
| `/users/{userId}/resonances/{auraId}` | Registro único de resonancias del usuario | Solo propietario |
| `/auras/{auraId}` | Auras públicas y privadas con capas ASMR, postura, zona, `portalCode`, `portalHint` y campos opcionales de escenario (`sceneId`, `sceneLevel`, `sceneOpenness`, `sceneDensity`, `sceneAzimuthDeg`) | Lectura pública solo si `visibility == "PUBLIC"`; escritura del creador (o +1/-1 de `resonanceCount`) |

> La autenticación anónima no se utiliza; todas las lecturas y escrituras en Firestore requieren sesión iniciada con Google.

---

## Permisos de Android

- `INTERNET` y `ACCESS_NETWORK_STATE` — conexión con Firebase Firestore y Auth.
- `CAMERA` (feature opcional `required="false"`) — vista AR en Estudio/Reproductor y escáner QR.
- `VIBRATE` — micropulsos hápticos opcionales sincronizados con la onda.

---

## Desarrollo y pruebas

### Compilar el proyecto

```bash
./gradlew assembleDebug
```

### Ejecutar pruebas unitarias / Robolectric

```bash
./gradlew :app:testDebugUnitTest
```

### Ejecutar pruebas de reglas de Firestore

Con el emulador de Firestore activo en `127.0.0.1:8085`:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

### Variables y secretos

- El proyecto no incluye claves de API hardcodeadas en el código fuente.
- `.env.example` documenta placeholders opcionales gestionados por el plugin de Secrets.
- No se debe crear ni subir `local.properties` ni archivos de keystore privados al repositorio.

---

## Publicación en Google Play Store

1. Generar el **Android App Bundle (`.aab`)** firmado de release.
2. Configurar la ficha en **Google Play Console** (título, descripción, icono adaptativo, capturas, clasificación de contenido, formulario de **Seguridad de los datos** y URL de **Política de privacidad**).
3. Registrar en Firebase las huellas **SHA-1** y **SHA-256** de la clave de firma de **Play App Signing** (sin esto, Google Sign-In fallará en builds descargadas desde Play Store).
4. Completar la pista de prueba requerida por Google Play antes de promover a producción.

---

## Líneas de evolución

- **Escala de habitación / entorno físico:** anclaje persistente con ARCore y escenas multi-fuente simultáneas.
- **Geografía híbrida territorial:** portales QR vinculados a geolocalización opcional (`play-services-location` catalogado en `libs.versions.toml`) y capas sonoras por barrio o espacio público.
- **Espacialización avanzada:** evaluación de HRTF con seguimiento de cabeza real y grabaciones de campo opcionales con consentimiento explícito.
- **Experiencia Web companion:** visor ligero para abrir enlaces `ondaaura://aura/<código>` con Web Audio API.



Copyright [2026] [ Juan Correa @yosoycorreaoficial]

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
