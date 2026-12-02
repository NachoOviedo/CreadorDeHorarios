# CreadorDeHorarios

Proyecto semestral de Paradigmas de Programación (CE1106) — Instituto Tecnológico de Costa Rica, Escuela de Ingeniería en Computadores.

Integrantes: Bolaños Porras Byron Josué, López Brenes Esteban Mauricio y Oviedo Murillo Ignacio.

**CEmestre** es un sistema de cuatro etapas que ayuda a un estudiante a construir un horario de matrícula válido. Cada etapa se implementa en un paradigma distinto, funciona como un programa independiente y consume los archivos producidos por las etapas anteriores:

| Etapa | Lenguaje | Función | Estado |
|---|---|---|---|
| 1 | C (imperativo) | Construye el catálogo de cursos y calcula choques de horario y elegibilidad de matrícula | Entregada |
| 2 | Racket (funcional) | Genera y filtra combinaciones posibles de horario sin choques | Entregada |
| 3 | Prolog (lógico) | Evalúa cada combinación contra reglas de política (balance entre carreras, límite por área, incompatibilidades) e indica si la cumple o por qué no | Entregada |
| **4** | **Java (OO)** | **Integra el resultado final y el catálogo en un modelo orientado a objetos y lo presenta en una interfaz gráfica interactiva** | **Esta entrega** |

El flujo completo de datos entre etapas es:

```text
Estudiantes/*.json + Horarios/*.json
        │
        ▼  [Etapa 1: C]
Output/catalogoExp.json
        │
        ▼  [Etapa 2: Racket]
Output/combinaciones.json
        │
        ▼  [Etapa 3: Prolog]
Output/resultado.json
        │
        ▼  [Etapa 4: Java]
Interfaz gráfica (Swing) con ordenamiento y horario semanal
```

Este README documenta primero la **Etapa 4** (Java, paradigma orientado a objetos), seguida de la **Etapa 3** (Prolog), la **Etapa 2** (Racket) y la **Etapa 1** (C).

---

# Etapa 4: Java (paradigma orientado a objetos)

Esta etapa recibe la evaluación producida por Prolog (`Output/resultado.json`) junto con el catálogo exportado por C (`Output/catalogoExp.json`), unifica ambos orígenes en un modelo de objetos encapsulado, permite ordenar las combinaciones mediante criterios intercambiables en tiempo de ejecución y muestra el horario semanal de la combinación seleccionada en una interfaz gráfica Swing.

De acuerdo con la separación de responsabilidades del sistema, este módulo **no** genera combinaciones nuevas, **no** valida reglas académicas y **no** recalcula choques: únicamente adapta, ordena y visualiza los resultados producidos por las etapas previas.

## Arquitectura y organización por paquetes (Etapa 4)

El módulo de Java vive en `java/` (con configuración Maven en `java/pom.xml` y manifiesto en `java/MANIFEST.MF`), y su código fuente en `java/src` está dividido en cinco paquetes con responsabilidades desacopladas:

```text
java/
  ├── pom.xml                         → configuración de build Maven (Java 17, genera target/cemestre.jar)
  ├── MANIFEST.MF                     → define Main-Class: Main para ejecución con java -jar
  └── src/
        ├── Main.java                       → punto de entrada CLI (--prolog, --catalogo) e inicio Swing
        ├── modelo/                         → entidades del dominio y jerarquía polimórfica de combinaciones
        │     ├── Curso.java
        │     ├── Grupo.java
        │     ├── Bloque.java
        │     ├── Dia.java
        │     ├── Combinacion.java          (clase base abstracta)
        │     ├── CombinacionValida.java    (subclase concreta)
        │     └── CombinacionRechazada.java (subclase concreta con motivo de rechazo)
        ├── adaptador/                      → carga y unificación de JSON externos al modelo OO
        │     ├── FuenteDatos.java          (interfaz genérica FuenteDatos<T>)
        │     ├── AdaptadorCatalogoC.java   (adapta Output/catalogoExp.json → Map<String, Grupo>)
        │     ├── AdaptadorSalidaProlog.java(adapta Output/resultado.json → List<Combinacion>)
        │     └── CargadorDatos.java        (coordina ambos adaptadores y unifica por curso#grupo)
        ├── criterio/                       → criterios de ordenamiento intercambiables
        │     ├── CriterioOrden.java        (interfaz Strategy + Comparator<Combinacion>)
        │     ├── PorMenosDias.java         (minimiza días asistidos al TEC)
        │     ├── PorMenosHuecos.java       (minimiza horas libres entre clases del mismo día)
        │     ├── PorHoraPromedioInicio.java(ordena de menor a mayor hora promedio de entrada)
        │     ├── PorHoraSalida.java        (criterio propio: ordena por hora de salida)
        │     └── FabricaCriterios.java     (Factory para instanciar criterios por nombre)
        ├── vista/                          → componentes visuales en Java Swing
        │     ├── VentanaPrincipal.java     (ventana principal y distribución de paneles)
        │     ├── PanelLista.java           (lista de combinaciones válidas/rechazadas y detalle de motivo)
        │     ├── PanelHorario.java         (grilla semanal 07:00–21:00 con código, nombre y grupo)
        │     └── SelectorCriterio.java     (selector de criterio y filtro de estado)
        └── controlador/                    → coordinación de eventos entre vista, criterios y modelo
              └── ControladorPrincipal.java
```

**Flujo de ejecución** (`Main.java` → `ControladorPrincipal`):

1. `Main` lee los argumentos `--prolog` (por defecto `Output/resultado.json`) y `--catalogo` (por defecto `Output/catalogoExp.json`).
2. `CargadorDatos.cargarDesdeArchivos(...)` invoca primero a `AdaptadorCatalogoC` para indexar cada grupo por clave única `CODIGO#GRUPO` con su nombre de curso, créditos y bloques horarios (`Dia`, `LocalTime` inicio y fin).
3. Luego invoca a `AdaptadorSalidaProlog`, que lee `resultado.json`, resuelve cada par `(curso, grupo)` contra el mapa del catálogo e instancia polimórficamente `CombinacionValida` (si `cumple == true`) o `CombinacionRechazada` (si `cumple == false`, conservando la razón textual emitida por Prolog).
4. `ControladorPrincipal` conecta la lista de `Combinacion` con `VentanaPrincipal`, aplica el `CriterioOrden` seleccionado desde `SelectorCriterio` y actualiza `PanelHorario` cada vez que el usuario selecciona una combinación distinta.

## Patrones de diseño aplicados

1. **Adapter (`adaptador/`):**
   - **Problema:** Los archivos generados por C (`catalogoExp.json`, con grupos, profesores y bloques horarios numéricos `HHMM`) y por Prolog (`resultado.json`, con pares curso-grupo, booleano `cumple` y `razon`) tienen formatos JSON heterogéneos y desacoplados.
   - **Solución:** Se definió la interfaz genérica `FuenteDatos<T>` (`cargar(String rutaArchivo)`). `AdaptadorCatalogoC` y `AdaptadorSalidaProlog` encapsulan el parseo de cada formato y `CargadorDatos` unifica ambos orígenes en objetos del dominio (`Combinacion`, `Grupo`, `Curso`, `Bloque`), sin que el modelo ni la vista conozcan detalles de JSON.
2. **Strategy (`criterio/`):**
   - **Problema:** El usuario necesita reordenar las combinaciones en tiempo de ejecución según distintas preferencias de horario sin llenar el controlador de condicionales `if/else`.
   - **Solución:** La interfaz `CriterioOrden` define el contrato común de comparación (`PorMenosDias`, `PorMenosHuecos`, `PorHoraPromedioInicio` y `PorHoraSalida`). `ControladorPrincipal` recibe la estrategia activa y ordena la lista de combinaciones de forma transparente.
3. **Factory (`FabricaCriterios`):**
   - **Problema:** Desacoplar la interfaz gráfica (`SelectorCriterio`) de las clases concretas de ordenamiento.
   - **Solución:** `FabricaCriterios` centraliza los nombres visibles en el combo box y crea la instancia de `CriterioOrden` correspondiente a partir de su identificador textual.
4. **Jerarquía y Polimorfismo en el Dominio (`Combinacion`):**
   - `Combinacion` es una clase abstracta que encapsula la lista de `Grupo` y el cálculo de créditos totales, con dos subclases concretas: `CombinacionValida` y `CombinacionRechazada` (que además almacena el motivo del rechazo). La lista principal y los paneles consumen `Combinacion` polimórficamente.

## Decisiones de diseño (Etapa 4)

- **Unificación por clave compuesta `CODIGO#GRUPO`:** Prolog exporta únicamente el código del curso y el número de grupo en `pares`, mientras que el detalle de nombre del curso y bloques horarios vive en `catalogoExp.json`. `AdaptadorCatalogoC` indexa cada grupo bajo `CODIGO#GRUPO` (en mayúsculas) para enlazar ambos archivos en $O(1)$.
- **Parseo numérico flexible de horas (`730` → `07:30`):** C exporta las horas de inicio y fin como enteros sin dos puntos (`730`, `920`, `1700`). `AdaptadorCatalogoC` normaliza cadenas de 3 o 4 dígitos (con o sin comillas) a `java.time.LocalTime`, facilitando el cálculo de huecos, promedios de entrada/salida y solapamientos en la grilla horaria.
- **Grilla semanal basada en intersección de intervalos (`PanelHorario`):** La tabla cubre de `07:00` a `21:00` en franjas de 1 hora y pinta un bloque en cada fila donde `inicio.isBefore(slotFin) && fin.isAfter(slotInicio)`, mostrando en HTML el código del curso, número de grupo, nombre del curso y rango exacto (`HH:mm-HH:mm`). Si dos bloques coinciden en una misma celda, se concatenan con `<hr/>`.
- **Construcción reproducible (`pom.xml` + `MANIFEST.MF`):** `java/pom.xml` configura Maven con Java 17 y `maven-jar-plugin` para generar `java/target/cemestre.jar` incluyendo `java/MANIFEST.MF`, manteniendo además compatibilidad directa con `javac` y `jar` estándar del JDK.

## Cómo compilar y ejecutar (Etapa 4 y cadena completa)

### 1. Ejecución integrada de las 4 etapas (recomendado)

Desde la raíz del repositorio (en Git Bash / Linux / macOS):

```bash
chmod +x scripts/ejecutar_todo.sh
./scripts/ejecutar_todo.sh
```

Este script compila y ejecuta C, corre Racket para generar `Output/combinaciones.json`, evalúa las políticas en Prolog generando `Output/resultado.json`, compila `java/src` y abre la interfaz gráfica leyendo ambos archivos. *(También se incluye `scripts/ejecutar_todo2.sh` para probar escenarios con parámetros estrictos y visualizar combinaciones rechazadas.)*

### 2. Empaquetado con Maven (`pom.xml`) y ejecución con `java -jar`

Desde la raíz del repositorio:

```bash
mvn -f java/pom.xml clean package
java -jar java/target/cemestre.jar --prolog Output/resultado.json --catalogo Output/catalogoExp.json
```

### 3. Alternativa sin Maven (usando directamente `javac` y `jar` del JDK)

Asegurando que `java/MANIFEST.MF` contenga `Main-Class: Main` seguido de una línea vacía al final:

```bash
mkdir -p java/build/classes java/target
javac -encoding UTF-8 -d java/build/classes $(find java/src -name "*.java")
jar cfm java/target/cemestre.jar java/MANIFEST.MF -C java/build/classes .
java -jar java/target/cemestre.jar --prolog Output/resultado.json --catalogo Output/catalogoExp.json
```

---

# Etapa 3: Prolog (paradigma lógico)

Esta etapa toma las combinaciones que genera Racket (`Output/combinaciones.json`), evalúa cada una contra tres **reglas de política** (balance entre carreras, límite por área e incompatibilidad) y exporta, por cada combinación, si **cumple** y, si no, **la primera regla que viola** (`Output/resultado.json`). Ese archivo es el que lee la etapa de Java.

El módulo **no** genera combinaciones nuevas, **no** vuelve a filtrar por créditos y **no** presenta resultados: solo evalúa y explica.

## Arquitectura del proyecto (Etapa 3)

```text
main.pl
  │
  ├─► carga.pl       → lee combinaciones.json y lo convierte en hechos combinacion/3
  ├─► exportador.pl  → recorre todas las combinaciones por backtracking y escribe resultado.json
  │     └─► razon.pl     → veredicto y primera regla violada (corte + orden de reglas)
  │           └─► reglas.pl    → las tres reglas como predicados
  │                 └─► politica.pl → hechos de política (porcentajes, máximos por área, pares)

tests/carga_test.pl   → pruebas de politica.pl y carga.pl
tests/reglas_test.pl  → pruebas de reglas.pl y razon.pl
```

| Archivo | Responsabilidad |
|---|---|
| `politica.pl` | **Solo hechos**: `max_porcentaje_carrera/2`, `max_cursos_area/2`, `par_incompatible/2`, con valores por defecto. Cambiar la política no obliga a tocar ninguna regla. |
| `carga.pl` | Lee el JSON, lo valida completo y recién entonces escribe los hechos (si el archivo es defectuoso no deja una carga a medias). |
| `reglas.pl` | Las tres reglas. Ningún número está escrito en ellas: todo se consulta en `politica.pl`. |
| `razon.pl` | Decide **cuál** regla se reporta primero y la convierte a texto. |
| `exportador.pl` | Recorre `combinacion/3` por backtracking y escribe el JSON de salida. |
| `main.pl` | Punto de entrada por línea de comandos. |

**Flujo de ejecución** (`main` en `main.pl`):

1. `cargar_combinaciones/2` lee `Output/combinaciones.json` y deja un hecho `combinacion/3` por cada combinación.
2. `exportar_resultados/3` recorre esos hechos con `findall/3` (backtracking sobre `combinacion/3`).
3. Para cada combinación calcula `veredicto/2` (cumple o no) y `razon_texto/2` (primera regla violada).
4. Escribe todo en `Output/resultado.json`.

## Cómo ejecutar y probar (Etapa 3)

```bash
# Evaluar con Prolog (Etapa 3)
swipl -g main -t halt main.pl
# o indicando los archivos:
swipl -g main -t halt main.pl Output/combinaciones.json Output/resultado.json

# Pruebas
swipl -g run_tests -t halt tests/carga_test.pl
swipl -g run_tests -t halt tests/reglas_test.pl
```

Sin argumentos usa `Output/combinaciones.json` como entrada y `Output/resultado.json` como salida. Con un solo argumento, ese es la entrada.

## Extensión del proyecto: campo `area` y 8 semestres

- **Planes a 8 semestres.** Se amplió `Horarios/compu.json` y `Horarios/mante.json` reutilizando el mismo módulo de C: solo se agregaron datos, no se cambió la lógica de choques ni de elegibilidad.
- **Campo `area`.** Se calcula en C (`area.c`, función `obtenerArea`), se guarda en `Curso.area` (`structCatalogoCursos.h`), se exporta en `catalogoExp.json`, se propaga por Racket (`tipos.rkt` y `exportador.rkt`) y llega a Prolog dentro de cada curso de `combinaciones.json`. La lógica de Racket no se modificó: el campo solo viaja.
- **Créditos por curso.** Prolog los necesita para la regla de balance. Racket ya exportaba `creditos` en cada curso desde la Etapa 2, así que no hubo que ajustar nada.

## Decisiones de diseño (Etapa 3)

### Cómo se modelaron las combinaciones

`carga.pl` convierte cada combinación en un hecho dinámico con términos compuestos y listas:

```prolog
combinacion(Id, CreditosTotales, [curso(Codigo, Grupo, Carrera, Area, Creditos), ...])
rango_creditos(Min, Max)
```

- Los textos del JSON (código, carrera, área) pasan a **átomos**. Así se comparan por unificación y se escriben tal cual como hechos en `politica.pl` (`'Ing.Computadores'`, `'SE1400'`).
- Cada combinación recibe un `Id` secuencial. Es lo que permite recorrerlas por backtracking y que Java identifique cada resultado.
- Se usa un término `curso/5` en vez de varios hechos sueltos porque una regla necesita ver **toda la combinación a la vez** (por ejemplo, contar cursos de un área).
- Los hechos son dinámicos (`assertz`) solo para guardar la entrada. Las reglas no usan `assert/retract`: el estado viaja por argumentos.

### Cómo se asignó el área

El área es la **unidad académica que imparte el curso**, y se reconoce por el **prefijo de letras del código**, con una tabla en `area.c` (una fila por prefijo):

| Prefijo | Área | Ejemplo en los planes |
|---|---|---|
| `CE` | Computadores | CE1101 Introducción a la Programación (plan Computadores) |
| `MA` | Matematica | MA1102 Cálculo Diferencial e Integral (ambos planes) |
| `MI` | Mantenimiento Industrial | cursos `MI31xx` (plan Mantenimiento) |
| `FI` / `QU` | Fisica / Quimica | FI1201 Laboratorio de Física General I / QU1106 Química Básica I |
| `SE` | Actividades Culturales y Deportivas | SE1100 Actividad Cultural I, SE1200 Actividad Deportiva I |
| `CI` | Idiomas y Comunicacion | CI0202 Inglés Básico, CI1230 Inglés I (plan Mantenimiento) |

`politica.pl` tiene un `max_cursos_area/2` por cada área de la tabla y `max_cursos_area_defecto/1` para las que no tengan hecho propio.

### Qué pares se declararon incompatibles y por qué

```prolog
par_incompatible('SE1100', 'SE1400').   % Actividad Cultural I vs Actividad Cultural-Deportiva
par_incompatible('SE1200', 'SE1400').   % Actividad Deportiva I vs Actividad Cultural-Deportiva
par_incompatible('CI0202', 'CI1230').   % Inglés Básico vs Inglés I (solo plan Mantenimiento)
```

- **SE1100-SE1400 y SE1200-SE1400:** `SE1400` es una actividad cultural-deportiva, que cubre lo mismo que las dos actividades separadas. Llevarla junto con cualquiera de las otras es redundante.
- **CI0202-CI1230:** Inglés Básico es una nivelación y Inglés I es el nivel regular; no tiene sentido matricular ambos a la vez.
- Cada par se declara **una sola vez**, en un solo sentido. La **simetría** la resuelve `reglas.pl` con `incompatibles/2`, no se repite en los hechos.

### Orden de reglas, corte y negación por falla

- `razon/2` revisa las reglas en este orden: **balance → área → incompatibilidad**, de lo más general (toda la combinación) a lo más específico (un par concreto).
- **Negación por falla en `cumple_*`:** "cumple" se define como "**no existe** ninguna violación": `cumple_balance(C) :- \+ carrera_excedida(C, _, _, _).` Así cada regla se escribe **una sola vez** como *testigo de la violación*.
- **Corte en `razon/2` y `veredicto/2`:** cada cláusula termina con `!` para **fijar la primera razón** y evitar que el backtracking ofrezca otras razones alternativas.

### Caso límite real y formato de salida

- Como cada ejecución de C carga un solo catálogo, todas las combinaciones traen una sola carrera (100 % de los créditos). Los hechos base de `max_porcentaje_carrera/2` valen **100** para ambas carreras, y la regla compara con enteros (`Parte * 100 > Maximo * Total`) para evitar división por cero o redondeos.
- El archivo `Output/resultado.json` se escribe en UTF-8 con `cantidad`, `entrada` y `resultados` (`id`, `pares`, `creditosTotales`, `cumple`, `razon`).

---

# Etapa 2: Racket (paradigma funcional)

Esta etapa toma el catálogo que exporta el módulo de C (`Output/catalogoExp.json`) y las preferencias del estudiante, y genera todas las combinaciones de horario **sin choques** cuyos créditos estén dentro del rango que el estudiante pidió. El resultado es un archivo JSON (`Output/combinaciones.json`) que lee la etapa de Prolog.

## Arquitectura del proyecto (Etapa 2)

```text
main.rkt
  │
  ├─► generador.rkt      → lee Output/catalogoExp.json y lo convierte a structs
  ├─► preferencias.rkt   → lee y valida las preferencias del estudiante
  ├─► combinaciones.rkt  → stream de combinaciones sin choques (poda temprana)
  ├─► filtros.rkt        → filtro polimórfico, usado para el rango de créditos
  └─► exportador.rkt     → escribe las combinaciones en JSON, una por una

flujo.rkt     → streams perezosos con tipos (Streamof), usados por todos los módulos de arriba
tipos.rkt     → todas las structs con tipos explícitos (Typed Racket)
jsonUtil.rkt  → lectura de JSON con validación de tipos, compartida
tests/pruebas.rkt → pruebas con rackunit
```

**Flujo de ejecución** (`ejecutar` en `main.rkt`):

1. `cargar-catalogo` lee `Output/catalogoExp.json` y arma un `Catalogo`.
2. `cargarPreferencias` y `validarPreferencias` comprueban que los cursos y grupos existan y que el rango de créditos sea válido.
3. `armar-opciones` convierte cada curso de interés con `puedeMatricular = 1` en una lista de `Seleccion`.
4. `subconjuntos` produce, como stream perezoso, cada subconjunto no vacío de esos cursos.
5. `combinaciones-sin-choques` genera combinaciones de un grupo por curso aplicando poda temprana ante choques.
6. `armar-combinacion` suma los créditos y `filtrar-rango-creditos` conserva las combinaciones dentro del rango pedido.
7. `exportar-combinaciones` escribe cada combinación en `Output/combinaciones.json` apenas el stream la produce.

## Cómo ejecutar y probar (Etapa 2)

```bash
# Generar las combinaciones (Etapa 2)
racket main.rkt
# o indicando cada archivo:
racket main.rkt Output/catalogoExp.json Estudiantes/Preferencias/PreferenciasEstudiante1.json Output/combinaciones.json

# Pruebas
raco test tests/pruebas.rkt
```

---

# Etapa 1: C (paradigma imperativo)

Esta etapa carga el historial del estudiante, elige el catálogo de cursos que le corresponde según su carrera, modela ese catálogo, detecta qué grupos son incompatibles entre sí, determina qué cursos puede matricular el estudiante según su historial y exporta todo a `Output/catalogoExp.json`.

## Arquitectura del proyecto (Etapa 1)

```text
main (mainDePrueba.c)
  │
  ├─► parser.c/.h           → carga desde JSON el historial del estudiante y el catálogo de cursos
  ├─► area.c/.h             → determina el área académica según el prefijo del código de curso
  ├─► comprobarChoques.c/.h → detecta choques de horario entre grupos del catálogo cargado
  ├─► procesador.c/.h       → evalúa si el estudiante puede matricular cada curso del catálogo
  └─► exportador.c/.h       → escribe el catálogo procesado a Output/catalogoExp.json
```

**Constantes y librerías:** todos los límites (`MAX_CURSOS`, `MAX_GRUPOS_POR_CURSO`, `MAX_CHOQUES`, etc.) y códigos de error se definen en `constantes.h`. Para leer y escribir JSON se utiliza [cJSON](https://github.com/DaveGamble/cJSON) (`cJSON.c` y `cJSON.h`).

## Decisiones clave (Etapa 1)

- **Selección automática de catálogo por carrera:** `CATALOGOS_POR_CARRERA` en `mainDePrueba.c` mapea `"Ing.Computadores"` a `Horarios/compu.json` y `"Ing.Mantenimiento"` a `Horarios/mante.json`.
- **Detección de choques:** `detectarChoques()` marca el booleano `choca` en cada grupo y además exporta la lista explícita de pares (`ParChoque`) para que Racket consulte compatibilidad entre grupos específicos sin recalcular horarios.
- **Resolución de requisitos/correquisitos por nombre:** `buscarCodigoPorNombre()` en `procesador.c` traduce nombres de cursos a códigos antes de verificar el historial aprobado.
- **`puedeMatricular` con 4 estados:** `0` (no cumple requisitos), `1` (puede matricular), `2` (ya aprobado), `3` (estado intermedio: cumple requisitos, pendiente de correquisitos).

## Cómo compilar y ejecutar (Etapa 1)

```bash
mkdir -p build
cd build
cmake ..
cmake --build .
cd ..
./build/CreadorDeHorarios [ruta_historial] [ruta_catalogo]
```

## Licencia

Este proyecto se distribuye bajo la **Apache License 2.0** (ver `LICENSE`). La librería de terceros `cJSON` mantiene su propia licencia MIT (ver el encabezado de `cJSON.c`/`cJSON.h`).