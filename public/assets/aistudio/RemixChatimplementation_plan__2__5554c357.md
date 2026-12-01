# LexIAPY Chat — Plan de Implementación

Aplicación Android nativa (Kotlin y Jetpack Compose) de asistencia jurídica académica especializada en la legislación, códigos vigentes y jurisprudencia de la República del Paraguay, diseñada para estudiantes y profesionales del derecho con búsqueda semántica verificable, IA conversacional avanzada y mapa interactivo de sedes judiciales.

---

### Revisión del Usuario y Decisiones Críticas

> [!IMPORTANT] **Decisiones confirmadas y requisitos de configuración**
> A continuación se resumen las definiciones confirmadas en la entrevista inicial y los puntos técnicos que requerirán tu confirmación durante el despliegue.

- **Identidad de la aplicación**: **LexIAPY Chat** (idioma predeterminado en castellano, orientado al rigor académico jurídico paraguayo).
- **Dirección visual confirmada**: Paleta clásica jurídica en **azul marino profundo, marfil papel y bronce sobrio**, con soporte nativo para **modo claro y modo oscuro** intercambiables desde un botón visible en la barra superior.
- **Estrategia de búsqueda e indexación**: **Arquitectura híbrida** que combina un índice vectorial local en el dispositivo (para fragmentos de códigos y documentos que adjuntes), sincronización personal en la nube con **Firebase Firestore**, y verificación web en tiempo real mediante **Google Search Grounding** sobre portales oficiales (BACN, PJ y CSJ).
- **Integración de Google Maps**: **Mapa interactivo de Sedes Judiciales y Juzgados del Paraguay**, organizado por circunscripciones judiciales.
- **Aprovisionamiento Firebase (Siguiente fase)**: Al aprobar este plan, se iniciará el flujo de consentimiento de Firebase para habilitar **Firestore**, **Autenticación con Google** y **Firebase AI Logic** (con App Check, sin necesidad de `GEMINI_API_KEY`).
- **Clave para Google Maps**: Para visualizar los mapas interactivos en ejecución, será necesario configurar `MAPS_API_KEY` en el panel de **Secrets** de AI Studio.

---

### 1. Visión General y Propuesta de Valor

- **Qué hace**: LexIAPY Chat ofrece un entorno jurídico académico compacto y estructurado en cuatro módulos principales mediante pestañas: **Chat Jurídico IA**, **Buscador Vectorial y Códigos**, **Fuentes Oficiales (BACN / CSJ / PJ)** y **Sedes Judiciales (Mapa)**.
- **Público objetivo**: Estudiantes de Derecho, investigadores académicos, procuradores y abogados litigantes de Paraguay que necesitan consultar artículos, comparar doctrina/jurisprudencia y verificar fuentes oficiales con rapidez.
- **Valor diferencial**:
  - **Cero alucinaciones sin respaldo**: Cada respuesta cita artículos, leyes o resoluciones recuperadas del índice vectorial o verificadas con Google Search Grounding, mostrando tarjetas de fuentes clicables.
  - **Modos de razonamiento adaptativos**: Alterna entre respuestas ágiles con búsqueda web en vivo y análisis jurídico profundo (*Thinking Mode* de alta complejidad) para casos constitucionales, civiles, penales o procesales.
  - **Accesibilidad auditiva**: Reproducción por voz de dictámenes, artículos y respuestas del chat mediante síntesis de voz neuronal (TTS).
  - **Preparado para tus documentos**: Incluye un módulo de ingesta documental (archivos de texto/PDF o pegado estructurado) para que, cuando adjuntes la estructura definitiva de tus documentos, puedan fragmentarse, indexarse vectorialmente y consultarse de inmediato.

---

### 2. Experiencia de Usuario y Diseño Visual

- **Flujos principales del usuario**:
  1. **Acceso seguro**: Al iniciar, la app ofrece inicio de sesión con **Google Sign-In (Credential Manager)** para resguardar el historial de chats, marcadores normativos y documentos personales en la nube.
  2. **Navegación compacta y adaptativa**: Barra de navegación inferior en teléfonos y riel lateral (*NavigationRail*) en tabletas/pantallas anchas, evitando listas interminables mediante tarjetas colapsables, chips de filtro y pestañas internas.
  3. **Flujo de Consulta en Chat**:
     - El usuario selecciona el modo de consulta: **Estándar con Fuentes Web** o **Análisis Profundo (Pensamiento Alto)**.
     - Puede adjuntar un fragmento de documento o seleccionar un cuerpo legal como contexto (ej. Constitución Nacional, Código Civil, Código Procesal Civil, Código Penal, Código Laboral).
     - Recibe la respuesta en *streaming* en tiempo real, acompañada de tarjetas de citas verificables, botón de **Escuchar (TTS)**, botón de copiar cita y guardado en favoritos.
  4. **Flujo de Búsqueda Vectorial y Documentos**:
     - Buscador semántico con filtros por fuero/materia (Constitucional, Civil, Penal, Laboral, Niñez, Administrativo) y origen (Base Local / Mis Documentos).
     - Resultados ordenados por puntaje de similitud semántica, con vista previa del artículo y acción directa de *"Consultar en Chat"*.
     - Botón para importar documentos propios mediante el selector nativo del sistema (sin permisos invasivos de almacenamiento).
  5. **Flujo de Portales Oficiales**:
     - Directorio organizado en tarjetas compactas de los 8 enlaces oficiales solicitados (`bacn.gov.py/leyes-paraguayas`, `pj.gov.py`, `csj.gov.py/portal`, `csj.gov.py/gestion`, `csj.gov.py/jurisprudencia`, `csj.gov.py/legislacion`, `apps.csj.gov.py/login`, `apps.csj.gov.py/ingresos-judiciales`), con estado de categoría y apertura segura en navegador integrado (*Custom Tabs* / externo).
  6. **Flujo de Sedes Judiciales (Mapa)**:
     - Mapa de Paraguay centrado en las sedes de las 18 Circunscripciones Judiciales (Palacio de Justicia de Asunción, San Lorenzo, Ciudad del Este, Encarnación, Villarrica, Coronel Oviedo, Pedro Juan Caballero, etc.).
     - Buscador y chips por región; al tocar un marcador se despliega una tarjeta inferior con dirección, teléfonos institucionales (como Infojusticia y mesa central) y acceso directo a indicaciones.

- **Identidad Visual y Tema**:
  - *Dirección estética*: **Clásico Jurídico Editorial** — sobrio, legible y académico, libre de colores estridentes o degradados genéricos.
  - *Paleta de colores*:
    - **Modo Claro (Marfil Editorial)**: Fondo marfil cálido, tarjetas blanco papel con bordes sutiles, primario en azul marino institucional profundo y acentos en bronce sobrio para etiquetas de artículos y badges de verificación.
    - **Modo Oscuro (Azul Nocturno Jurídico)**: Fondo azul pizarra oscuro, superficies elevadas en azul marino carbón, texto en marfil suave y acentos en bronce dorado apagado para reducir la fatiga visual en jornadas de estudio.
  - *Tipografía y jerarquía*: Emparejamiento de una fuente serif editorial clásica (para títulos de secciones y encabezados de códigos/artículos) con una sans-serif limpia de alta legibilidad para mensajes de chat, controles y citas legales, descargadas localmente como recursos estáticos.
  - *Feedback interactivo*: Indicadores sutiles de pensamiento activo durante el razonamiento profundo, estados vacíos informativos con sugerencias de consulta académica, transiciones suaves entre pestañas y control de audio integrado en cada tarjeta de respuesta.

---

### 3. Decisiones Clave de Producto y Compromisos

- **Decisión 1: Búsqueda Vectorial Híbrida (Local + Nube + Web Grounding)**
  - *Enfoque elegido*: Combinar una base de datos local (Room) con almacenamiento de vectores semánticos (embeddings/similitud de coseno + ponderación léxica jurídica) para consultas instantáneas sin conexión sobre códigos indexados y documentos del usuario, complementada con Firestore para sincronizar conversaciones/favoritos y Google Search Grounding para normativa reciente.
  - *Por qué*: Garantiza respuestas rápidas y verificables incluso antes de cargar grandes volúmenes documentales externos, y deja lista la estructura de fragmentación (*chunking*) e indexación para los documentos que adjuntarás más adelante.
  - *Alternativas descartadas*: Depender únicamente de búsqueda web (menos precisa para documentos privados/académicos propios) o únicamente de base local (no detectaría acordadas o leyes promulgadas recientemente en BACN/CSJ).

- **Decisión 2: Orquestación Multi-Modelo de Gemini vía Firebase AI Logic**
  - *Enfoque elegido*: Enrutar cada tarea al modelo especializado correspondiente a través de `Firebase.ai` protegido con App Check:
    - Consultas generales y verificación con `googleSearch`: `gemini-4-hydrogen`.
    - Razonamiento jurídico complejo con `ThinkingLevel.HIGH` (sin límite artificial de tokens de salida): `gemini-4-carbon`.
    - Expansión rápida de términos jurídicos y clasificación de consultas vectoriales: `gemini-3.1-flash-lite`.
    - Lectura en voz alta de respuestas y artículos: `gemini-3.8-flash-tts`.
  - *Por qué*: Optimiza latencia, costo y profundidad analítica sin exponer claves de API de Gemini en el cliente.

- **Decisión 3: Privacidad y Cumplimiento Google Play**
  - *Enfoque elegido*: Usar el selector nativo de documentos del sistema (*Storage Access Framework*) para adjuntar archivos del usuario, evitando permisos amplios de almacenamiento; autenticar usuarios exclusivamente con Google Sign-In mediante Jetpack Credential Manager.
  - *Por qué*: Cumple estrictamente con las políticas de Google Play y las reglas de aislamiento por usuario en Firestore.

---

### 4. Arquitectura Técnica y Estrategia de Datos

- **Diagrama de Arquitectura y Componentes**:

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        INTERFAZ JETPACK COMPOSE                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌─────────────┐  │
│  │ Chat Jurídico│  │   Buscador   │  │   Fuentes    │  │    Sedes    │  │
│  │ (IA + TTS)   │  │  Vectorial   │  │ Oficiales PY │  │ Judiciales  │  │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  └──────┬──────┘  │
│         │                 │                 │                 │         │
│         └─────────────────┴────────┬────────┴─────────────────┘         │
│                                    ▼                                    │
│                     ViewModels + StateFlow (MVVM)                       │
└───────────────────────────────┬───────────────────────┬─────────────────┘
                                │                       │
           ┌────────────────────▼─────┐         ┌───────▼────────────────┐
           │   MOTOR IA & AUDIO       │         │  CAPA DE DATOS HÍBRIDA │
           │  (Firebase AI Logic)     │         │                        │
           │ • gemini-4-hydrogen      │         │ ┌────────────────────┐ │
           │   (+ Google Search)      │         │ │   Firestore        │ │
           │ • gemini-4-carbon        │         │ │ (Hilos, Favoritos, │ │
           │   (ThinkingLevel.HIGH)   │         │ │  Docs por UID)     │ │
           │ • gemini-3.1-flash-lite  │         │ └────────────────────┘ │
           │   (Expansión semántica)  │         │ ┌────────────────────┐ │
           │ • gemini-3.8-flash-tts   │         │ │ Room + Motor       │ │
           │   (Síntesis de voz)      │         │ │ Vectorial Local    │ │
           │ • App Check (Play/Debug) │         │ │ (Chunks + Coseno)  │ │
           └──────────────────────────┘         │ └────────────────────┘ │
                                                └────────────────────────┘
```

- **Modelo de Datos y Estado**:
  - **Sesión y Preferencias**: Estado de autenticación (`FirebaseAuth`), tema claro/oscuro persistido (`DataStore`), y estado de carga/error encapsulado mediante clases selladas (`UiState`).
  - **Colecciones en Firestore (aisladas por `userId`)**:
    - Conversaciones de chat y mensajes con metadatos de modelo utilizado, modo de pensamiento y fuentes citadas.
    - Citas y artículos guardados por el estudiante o profesional con notas académicas.
    - Registro sincronizado de documentos jurídicos personalizados importados por el usuario.
  - **Base Vectorial Local (Room)**:
    - Fragmentos normativos (*chunks*) con identificador de cuerpo legal, artículo, fuero, texto íntegro, vector numérico normalizado y referencia de fuente oficial (BACN/CSJ).
    - Motor de recuperación híbrido que combina similitud coseno vectorial y coincidencia léxica exacta (números de ley y artículos, ej. *"Ley 1183/85"*, *"Art. 46"*), inyectando los fragmentos más relevantes como contexto verificado en el prompt del chat.

- **Mapeo Interactivo de Componentes y Estado**:
  - **Toggle Claro/Oscuro**: Invierte inmediatamente el `ColorScheme` de Material 3 y guarda la preferencia sin perder la pantalla ni el hilo de chat activo.
  - **Selector de Modo de Chat**: Cambia entre `SearchGrounding` y `HighThinking` en el ViewModel; valida entradas vacías, muestra streaming progresivo y maneja timeouts (60s) o errores de red con reintento explícito.
  - **Botón de Audio (TTS)**: Invoca a `gemini-3.8-flash-tts`, decodifica el flujo de audio devuelto y controla reproducción/pausa por mensaje mediante estado reactivo (`playingMessageId`).
  - **Buscador Vectorial e Importador**: Filtra por materia y texto en tiempo real; al seleccionar un archivo nuevo, extrae texto, genera fragmentos indexados localmente y actualiza la lista de resultados al instante.
  - **Mapa de Sedes**: Mantiene estado de filtro por circunscripción y sede seleccionada; actualiza la cámara del mapa de forma animada al elegir una jurisdicción de la lista rápida.
