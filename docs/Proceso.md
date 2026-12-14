# Informe de procesos

## Alcance y funciones recursivas

En la implementación actual, `fragmentos` usa `Vector.sliding(k)` y no hace
llamadas recursivas explícitas. Por eso no existe una pila recursiva propia que
desplegar para esa función. El enunciado pide resolverla recursivamente; esta
implementación obtiene las ventanas correctas, pero no cumple ese requisito de
estilo.

La función recursiva del código del proyecto es `similitudesPar`: divide el
vector de parejas hasta que cada subproblema tiene a lo sumo `corte` elementos.
La traza siguiente usa cinco parejas y `corte = 2`.

## Traza de `similitudesPar`

La llamada inicial es:

```scala
similitudesPar(hs, Vector(p0, p1, p2, p3, p4), 2)
```

En cada paso recursivo, `mitad = ps.length / 2`; la mitad izquierda se procesa
antes de concatenar el resultado con la derecha. `parallel` ejecuta ambos
subproblemas concurrentemente, así que las ramas pueden avanzar a la vez. La
tabla representa el árbol lógico de llamadas y sus resultados, no el orden
temporal exacto de los hilos.

| Paso | Llamada activa | Decisión | Resultado |
|---|---|---|---|
| 1 | `similitudesPar(p0..p4, 2)` | 5 > 2; divide en 2 y 3 | espera a sus dos ramas |
| 2A | `similitudesPar(p0..p1, 2)` | 2 <= 2; caso base | `similitudes(hs, p0..p1)` |
| 2B | `similitudesPar(p2..p4, 2)` | 3 > 2; divide en 1 y 2 | espera a sus dos ramas |
| 3A | `similitudesPar(p2, 2)` | 1 <= 2; caso base | `similitudes(hs, p2)` |
| 3B | `similitudesPar(p3..p4, 2)` | 2 <= 2; caso base | `similitudes(hs, p3..p4)` |
| 4 | retorno a la llamada de 3 elementos | concatena 3A y 3B | mediciones de `p2..p4` |
| 5 | retorno a la llamada inicial | concatena 2A y 2B | mediciones de `p0..p4` |

Durante el despliegue conceptual, la pila queda así:

```text
similitudesPar(p0..p4)
├── similitudesPar(p0..p1) -> similitudes(p0..p1)
└── similitudesPar(p2..p4)
    ├── similitudesPar(p2) -> similitudes(p2)
    └── similitudesPar(p3..p4) -> similitudes(p3..p4)
```

Al completarse las hojas, las concatenaciones ocurren de abajo hacia arriba:

```text
Vector(p0, p1) ++ (Vector(p2) ++ Vector(p3, p4))
= Vector(p0, p1, p2, p3, p4)
```

Así se conserva el orden original de las parejas aunque la ejecución de las
ramas paralelas no tenga un orden temporal fijo.

```mermaid
flowchart TD
    A["similitudesPar(p0..p4, corte=2)"] --> B["similitudesPar(p0..p1)"]
    A --> C["similitudesPar(p2..p4)"]
    B --> D["similitudes secuenciales de p0, p1"]
    C --> E["similitudesPar(p2)"]
    C --> F["similitudesPar(p3..p4)"]
    E --> G["similitud secuencial de p2"]
    F --> H["similitudes secuenciales de p3, p4"]
    D --> I["concatenar en orden"]
    G --> I
    H --> I
```

## `for` con `yield`

`parejas` usa dos generadores y produce una colección nueva:

```scala
for {
  i <- 0 until n
  j <- i + 1 until n
} yield (i, j)
```

Conceptualmente equivale a `flatMap` sobre los valores de `i` y `map` sobre
los valores de `j`; los rangos vacíos producen el vector vacío para `n <= 1`.
En `parejasCandidatas`, el `for` anidado se ejecuta por cada conjunto de
documentos y el filtro `if i < j` elimina las parejas diagonales e invertidas.
Después, `distinct` quita repeticiones ocasionadas por fragmentos compartidos
y `sorted` fija el orden.

## Límite del proceso

La recursión de `similitudesPar` termina para cualquier valor de `corte`: cuando
hay más de una pareja, ambas mitades son estrictamente menores; cuando queda
una o ninguna, el guard `ps.length <= 1` detiene la recursión. Un corte no
positivo sigue terminando, pero puede crear una tarea por pareja y resulta
ineficiente.
