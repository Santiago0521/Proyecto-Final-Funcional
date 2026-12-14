# Informe de procesos

## Ventanas por recursión de cola

Para `fragmentos(Vector("a","b","c"),2)`, el límite del último inicio es $3-2=1$.
Si $k\le 0$ o $t<k$, la función externa entrega el vector vacío directamente.
En otro caso, cada llamada añade una ventana y avanza una posición.

| Paso | Marco activo de recorrer | Acción | Pendiente |
|---|---|---|---|
| 0 | Ninguno | fragmentos inicia recorrer(0, vacío) | entregar el resultado |
| 1 | i = 0, acc = [] | slice(0,2) toma ab | sustituir el marco |
| 2 | i = 1, acc = [ab] | slice(1,3) toma bc | sustituir el marco |
| 3 | i = 2, acc = [ab,bc] | 2 supera 1 | devolver acc |
| 4 | Ninguno | fragmentos devuelve [[a,b],[b,c]] | nada |

Aquí ab abrevia el vector de dos palabras. La última expresión recursiva
no deja operaciones pendientes. El compilador comprueba la optimización con
`@tailrec`. El espacio de pila del auxiliar es constante aunque crezca la salida.

```mermaid
flowchart TD
 A["fragmentos con k = 2"] --> B["i = 0, acumulador vacío"]
 B --> C["i = 1, una ventana ab"]
 C --> D["i = 2, dos ventanas ab y bc"]
 D --> E["Devolver el acumulador"]
```

## Funciones de orden superior

`huellas` usa `map` para conservar una salida por posición. En el índice,
el primer `foldLeft` lleva el mapa de documentos procesados y el segundo
agrega cada fragmento del documento actual. Si se leen {a,b} y {b}, el mapa
pasa de vacío a a ↦ {0}, luego incorpora b ↦ {0} y termina con b ↦ {0,1}
sin perder a. Cada actualización devuelve otro mapa. En el ranking, `filter`
decide admisión y `sortBy` recibe una función que calcula la clave de orden.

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

Para concretar la traza, sean las huellas $\{a\},\{a,b\},\{b\},\varnothing$
y las parejas, en orden, $(0,1),(0,2),(0,3),(1,2),(2,3)$. Cada $m_i$ conserva
la pareja $p_i$ y añade su similitud. La secuencia de valores es
$[1/2,0,0,1/2,0]$.

Una ejecución posible tiene las siguientes pilas lógicas por rama, de raíz a
hoja. R es la llamada inicial, A la izquierda, B la derecha y C y D las hijas
de B. La planificación física puede alternar las ramas.

| Paso | Rama inicial | Rama B | Rama D | Resultado disponible |
|---|---|---|---|---|
| 1 | R | — | — | se agenda B |
| 2 | R / A | B | — | B agenda D |
| 3 | R / A / similitudes | B / C / similitudes | D / similitudes | hojas activas |
| 4 | R espera B | B espera D | D | A produce m0,m1 y C produce m2 |
| 5 | R espera B | B | — | D entrega m3,m4 |
| 6 | R | — | — | B entrega m2,m3,m4 |
| 7 | — | — | — | R entrega las cinco mediciones en orden |

```mermaid
flowchart TD
 R["R, cinco parejas"] --> A["A, dos"]
 R --> B["B, tres"]
 B --> C["C, una"]
 B --> D["D, dos"]
 C --> F["B reúne m2 a m4"]
 D --> F
 A --> G["R reúne m0 a m4"]
 F --> G
```

Las concatenaciones pendientes impiden que esta recursión sea de cola.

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
