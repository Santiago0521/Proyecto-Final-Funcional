# Informe de corrección

## 1. Especificación y precondiciones

El corpus y sus palabras se reciben normalizados por el programa llamador, salvo
en `normalizar`. Para las mediciones, cada pareja debe contener índices válidos
de `hs`. El tamaño de fragmento válido es `k >= 1`; `fragmentos` devuelve vacío
para `k <= 0`. El ranking usa umbral inclusivo (`similitud >= umbral`) y
`take(p)`, por lo que `p <= 0` produce un vector vacío.

## 2. Corrección de las funciones secuenciales

### `normalizar`

`toLowerCase(Locale.ROOT)` aplica minúsculas sin depender de la configuración
regional del equipo. La expresión regular `[^\p{L}\p{N}]+` identifica uno o más
caracteres que no sean letras Unicode ni dígitos y los trata como separadores.
`split` divide el texto y `filter(_.nonEmpty)` elimina los tokens vacíos. Por
tanto, cada elemento resultante es una secuencia no vacía de letras o dígitos
en minúsculas; no se conserva puntuación.

Ejemplo: `normalizar("¡Hola, Mundo! 123")` da
`Vector("hola", "mundo", "123")`.

### `fragmentos`

Para una entrada de longitud `t` y `k > 0`, `sliding(k)` produce ventanas
consecutivas de ancho `k`, avanzando una posición cada vez. Si `t < k`, no hay
ventanas completas y el resultado es vacío. Si `t >= k`, los comienzos posibles
son las posiciones `0` a `t-k`, inclusive; por tanto, el número de ventanas es
`t-k+1`. La conversión de cada ventana a `Vector` conserva su orden.

Esta función está implementada con `sliding`, no con recursión explícita. El
resultado cumple la especificación funcional, pero la técnica no cumple el
requisito del enunciado de resolverla recursivamente.

### `huella` y `huellas`

`huella(d,k)` convierte el vector de ventanas en un `Set`. Un conjunto elimina
repeticiones y conserva exactamente los fragmentos distintos del documento.
`huellas` aplica esa transformación con `map`, que produce una salida por
documento y conserva el orden del corpus.

Sea `m = max(0, t-k+1)` el número de ventanas generadas, y sea `u` el número de
ventanas distintas. Como la huella es el conjunto de esas ventanas:

$$
|H_k(d)| = u \le m.
$$

La igualdad se cumple si y solo si todas las ventanas generadas son distintas,
es decir, si y solo si el documento no repite ningún fragmento de tamaño `k`.
Para `t < k`, `m = 0`, la huella es vacía y la propiedad también se cumple.

### `jaccard`

`interseccion = (h1 intersect h2).size` calcula `|h1 ∩ h2|`.
`union = h1.size + h2.size - interseccion` aplica
`|A ∪ B| = |A| + |B| - |A ∩ B|`. Si la unión es vacía, la función devuelve el
valor definido por el enunciado, `0.0`; en otro caso divide la intersección
convertida a `Double` por la unión. El resultado está entre cero y uno.

### `parejas`

Los generadores `i <- 0 until n` y `j <- i + 1 until n` producen exactamente
los pares que cumplen `0 <= i < j < n`. Cada combinación aparece una sola vez,
en orden lexicográfico. La cardinalidad es
`sum(i=0..n-2)(n-i-1) = n(n-1)/2`; para `n <= 1`, el resultado es vacío.

### `similitudes`

El `map` procesa cada pareja `(i,j)` en el orden recibido y construye
`(i,j,jaccard(hs(i),hs(j)))`. Por ello, hay una medición por pareja y se
conserva la secuencia de entrada. La función presupone que los índices son
válidos para `hs`; no valida parejas externas mal formadas.

### `indiceInvertido`

`zipWithIndex` asocia a cada huella su posición original. El `foldLeft` externo
recorre los documentos y el interno sus fragmentos; `updated` agrega la
posición al conjunto del fragmento. Como las huellas son conjuntos, cada
documento se registra una sola vez por fragmento. Al finalizar, para cualquier
fragmento `g`, el conjunto asociado es exactamente
`{i | g pertenece a hs(i)}`.

### `parejasCandidatas`

Para cada conjunto invertido, el `for` genera todas las combinaciones de
documentos y el filtro `i < j` retiene una sola orientación y excluye
autoparejas. `distinct` elimina parejas que comparten más de un fragmento;
`sorted` las entrega sin duplicados y en orden lexicográfico. Así se obtienen
exactamente las parejas con intersección no vacía de huellas.

### `ranking`

El filtro retiene las mediciones con similitud mayor o igual al umbral. La
clave `(-similitud, i, j)` ordena de mayor a menor similitud y resuelve empates
por índices crecientes, de manera determinista. `take(p)` limita la salida a
los primeros `p` elementos.

### `detectarDirecto` y `detectarConIndice`

`detectarDirecto` calcula las huellas, genera todas las parejas, mide cada una
y aplica el ranking. Por composición, devuelve el ranking especificado.

`detectarConIndice` reemplaza la enumeración total por las parejas candidatas.
Esto es equivalente a la versión directa cuando `umbral > 0`: las parejas
omitidas tienen similitud cero y no pasan el filtro.

**Límite importante de la implementación actual:** con `umbral <= 0`, las
parejas no candidatas también pueden pertenecer al ranking directo, porque su
similitud cero alcanza el umbral. La función con índice las omite de todas
formas. Por ello, `detectarConIndice` y `detectarDirecto` no están garantizadas
como equivalentes para umbral cero o negativo. El mismo límite se aplica a
`detectarConIndicePar`. Los dos algoritmos sí coinciden para el caso requerido
usual de umbral estrictamente positivo.

## 3. Propiedad de descarte del índice

Una pareja `(i,j)` es candidata si y solo si existe un fragmento `g` presente
en ambas huellas. Por contraposición, si no es candidata, entonces
`H_k(d_i) ∩ H_k(d_j) = ∅`. Si la unión es no vacía, el numerador de Jaccard es
cero; si ambas huellas son vacías, la definición especial también da cero.
Luego:

$$
(i,j)\text{ no candidata}\ \Longrightarrow\
J(H_k(d_i),H_k(d_j))=0.
$$

Para `umbral > 0`, ninguna pareja descartada puede pasar el filtro del ranking.
Las parejas candidatas reciben en ambas versiones la misma similitud, y ambas
usan el mismo `ranking`; por consiguiente, los rankings son iguales. Esta
demostración no se extiende a `umbral <= 0` por el motivo descrito arriba.

## 4. Corrección de las funciones paralelas

### `huellasPar`

`take(mitad)` y `drop(mitad)` particionan el corpus sin solapamiento y sin
omitir documentos. Cada rama calcula `huella` sobre su parte; `parallel`
espera ambas ramas y `++` concatena primero la izquierda. Así, documento y
posición quedan alineados con la versión secuencial:

$$
\operatorname{huellasPar}(c,k)=\operatorname{huellas}(c,k).
$$

### `similitudesPar`

Si `ps.length <= corte` o queda como máximo una pareja, se llama a la función
secuencial. En otro caso, `take(mitad)` y `drop(mitad)` forman una partición
disjunta que cubre todo `ps`. Por inducción estructural sobre la longitud de
`ps`, cada pareja se calcula exactamente una vez; el paso inductivo concatena
primero el resultado izquierdo y luego el derecho, conservando el orden.

La recursión termina: para toda entrada con más de una pareja, ambas mitades
tienen menos elementos que la entrada. El guard `ps.length <= 1` garantiza
terminación incluso si se entrega un corte no positivo, aunque ese corte puede
generar muchas tareas y no es recomendable.

### `fusionar`

El `foldLeft` recorre las entradas de `i2`. Para cada fragmento combina el
conjunto anterior (o el conjunto vacío si aún no existe) con el conjunto nuevo.
La operación es la unión de conjuntos, por lo que conserva los documentos de
ambos índices y no duplica posiciones.

### `indiceInvertidoPar`

La mitad izquierda mantiene sus índices desde cero. El índice de la mitad
derecha se construye localmente, por lo que cada posición se desplaza en
`mitad`; el conjunto desplazado queda en las coordenadas del corpus original.
`fusionar` une luego las listas de documentos de fragmentos comunes. Cada
documento queda asociado a sus fragmentos originales y a su índice original;
por tanto:

$$
\operatorname{indiceInvertidoPar}(hs)=\operatorname{indiceInvertido}(hs).
$$

Esto también funciona con tamaños pares e impares y con un vector vacío.

### `detectarDirectoPar` y `detectarConIndicePar`

La primera reemplaza `huellas` y `similitudes` por sus variantes paralelas,
manteniendo las mismas parejas y el mismo ranking. La segunda hace lo mismo
para las huellas, el índice y las similitudes candidatas. Por los argumentos
anteriores, cada etapa paralela conserva los datos y el orden requeridos. La
segunda solución comparte la salvedad de umbral `<= 0` de la versión secuencial
con índice.

## 5. Pruebas existentes y cobertura pendiente

Las pruebas están en `app/src/test/scala/proyecto/SimilitudTest.scala` y
`SimilitudParTest.scala`. Incluyen ejemplos del enunciado, casos límite
(entradas vacías, huellas vacías, una o varias parejas), comparación entre
versiones y cortes distintos. En particular, `similitudesPar` tiene un caso
explícito con cinco parejas y una división impar; `indiceInvertidoPar` se
compara con el índice secuencial en corpus con cantidades par e impar de
documentos.

La rúbrica exige cinco casos propios por función. La suite actual aún no llega
a cinco casos propios para todas: entre las secuenciales, falta ampliar sobre
todo `jaccard`, `parejas`, `similitudes` e `indiceInvertido`; entre las
paralelas, `fusionar` e `indiceInvertidoPar` también tienen menos de cinco
casos propios. Las comparaciones generales no sustituyen esos casos
individuales. Deben agregarse pruebas específicas antes de afirmar que se
cumple ese mínimo.

También debe agregarse un caso de equivalencia entre detector directo y con
índice para el umbral positivo, y una prueba que documente o corrija el
comportamiento diferente con umbral cero.
