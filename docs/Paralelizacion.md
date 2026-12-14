# Informe de paralelización

## Estrategias implementadas

- `huellasPar` parte el corpus en dos mitades; cada rama calcula las huellas
  independientemente y luego se concatenan en el orden original.
- `similitudesPar` divide el vector de parejas recursivamente hasta alcanzar el
  corte. Las dos mitades se calculan con `parallel`; sus resultados se
  concatenan preservando el orden.
- `indiceInvertidoPar` construye el índice de las dos mitades en paralelo.
  Desplaza las posiciones locales de la mitad derecha y combina los índices
  con `fusionar`, que une los conjuntos asociados a cada fragmento.
- `detectarDirectoPar` y `detectarConIndicePar` reutilizan esas etapas.

La enumeración total de parejas, la generación de parejas candidatas y el
ranking permanecen secuenciales. En particular, después de reducir el número
de parejas con el índice, el costo de construir/recorrer el índice, generar,
deduplicar y ordenar candidatas no se reparte. La implementación paralela del
índice también construye solo dos índices parciales y los fusiona; no paraleliza
la enumeración de parejas candidatas.

La enumeración de parejas se mantiene secuencial para conservar una sola
secuencia ordenada sin coordinar particiones. En las candidatas hay que quitar
duplicados entre claves y en el ranking resolver un orden global. Son decisiones
de diseño que podrían revisarse midiendo el costo de combinar resultados.

## Condiciones de medición

Estas tablas documentan la versión con `sliding` del commit `8de8cd6`.
El cambio a ventanas recursivas afecta las huellas y puede modificar los
tiempos totales. Las cifras siguientes son una referencia histórica.

| Parámetro | Valor |
|---|---|
| Palabras por documento, `t` | 500 |
| Tamaño de corpus, `n` | 50, 100, 200 y 400 |
| Vocabulario base, `v` | 40 |
| Tamaño de fragmento, `k` | 4 |
| Umbral y tope | `0.05` y `20` |
| Corte en tablas de detector | 128 |
| Procesadores disponibles para la JVM | 8 |
| JVM usada por Gradle | OpenJDK 17.0.20.1 |
| Corpus | prefijos de corpus aleatorio determinista, semilla 42 |
| Repeticiones | 2 calentamientos y 5 mediciones; se informa la mediana |

Los tiempos son de este entorno de desarrollo y sirven como evidencia
reproducible, no como una predicción para otra máquina. La generación de cada
corpus usa los mismos parámetros y semilla; el corpus de cada tamaño es el
prefijo correspondiente del corpus de 400 documentos. Las cifras se redondean a
milisegundos. La variación entre fases y corridas es visible, por lo que las
diferencias pequeñas no deben interpretarse como una mejora universal.

## Huellas e índice invertido

| Docs `n` | Huellas sec. (ms) | Huellas par. (ms) | Índice sec. (ms) | Índice par. (ms) |
|---:|---:|---:|---:|---:|
| 50 | 17.208 | 6.129 | 14.582 | 30.706 |
| 100 | 18.640 | 11.373 | 27.082 | 57.449 |
| 200 | 24.148 | 20.105 | 43.917 | 111.787 |
| 400 | 45.349 | 24.485 | 117.365 | 183.091 |

Las huellas se benefician de separar documentos independientes, sobre todo con
400 documentos. La construcción paralela del índice no mejora en estas
mediciones: dos tareas, el costo de iniciar/fusionar mapas y los conjuntos
inmutables superan el trabajo ahorrado. Paralelizar una fase no garantiza
aceleración si la fase es relativamente pequeña o su combinación es costosa.

## Tabla 1: solución directa secuencial y paralela

La aceleración porcentual de esta tabla es el porcentaje de tiempo ahorrado:
$100(1-T_p/T_s)$.

| Docs `n` | Secuencial (ms) | Paralela (ms) | Tiempo ahorrado (%) |
|---:|---:|---:|---:|
| 50 | 48.344 | 13.414 | 72.3 |
| 100 | 165.625 | 40.080 | 75.8 |
| 200 | 759.369 | 225.120 | 70.4 |
| 400 | 2168.135 | 527.958 | 75.6 |

## Tabla 2: algoritmos secuenciales y parejas supervivientes

| Docs `n` | Parejas totales | Candidatas | Supervivencia | Directo (ms) | Con índice (ms) |
|---:|---:|---:|---:|---:|---:|
| 50 | 1,225 | 98 | 8.00% | 48.344 | 41.667 |
| 100 | 4,950 | 425 | 8.59% | 165.625 | 79.887 |
| 200 | 19,900 | 1,795 | 9.02% | 759.369 | 181.738 |
| 400 | 79,800 | 7,214 | 9.04% | 2168.135 | 408.750 |

Con 400 documentos el índice reduce las comparaciones de 79,800 a 7,214 y
ahorra aproximadamente 81.1% del tiempo secuencial medido. Para este corpus,
la reducción algorítmica supera el efecto de paralelizar solamente el detector
directo.

## Tabla 3: solución con índice, secuencial y paralela

| Docs `n` | Con índice (ms) | Con índice paralela (ms) | Tiempo ahorrado (%) |
|---:|---:|---:|---:|
| 50 | 41.667 | 44.059 | -5.7 |
| 100 | 79.887 | 81.175 | -1.6 |
| 200 | 181.738 | 155.348 | 14.5 |
| 400 | 408.750 | 314.739 | 23.0 |

El valor negativo indica que en 50 y 100 documentos la versión paralela fue
más lenta. Al crecer el corpus, las tareas paralelas compensan parte del costo,
pero la ganancia con índice sigue siendo menor que la del detector directo.

## Selección del corte

Se midió `similitudes` sobre las 79,800 parejas del corpus de 400 documentos.
Los cortes se separan por factores de cuatro. La tabla muestra medianas de cinco
mediciones; los tiempos secuenciales se midieron en cada bloque de corte y
presentan variación del entorno, así que para elegir el corte se compara
principalmente la columna paralela.

| Corte | Similitudes secuenciales (ms) | Similitudes paralelas (ms) |
|---:|---:|---:|
| 32 | 1977.702 | 436.749 |
| 128 | 1781.141 | 419.061 |
| 512 | 1793.921 | 442.429 |
| 2048 | 1867.687 | 482.810 |

Entre los cuatro valores probados, `128` dio el menor tiempo paralelo. El corte
32 queda cerca, pero crea más tareas; los cortes 512 y 2048 reducen el
paralelismo disponible y fueron más lentos en esta corrida. La conclusión es
local al tamaño de instancia y a esta máquina; se debe volver a medir con otros
corpus y equipos.

## Efecto del vocabulario y `k`

La siguiente exploración fija `n = 200`, `t = 500` y semilla 42. Para cada
combinación se cuenta una pareja una sola vez aunque comparta varios
fragmentos.

| Vocabulario `v` | `k` | Parejas candidatas | De 19,900 (%) |
|---:|---:|---:|---:|
| 20 | 3 | 19,900 | 100.00 |
| 20 | 4 | 15,416 | 77.47 |
| 20 | 5 | 1,402 | 7.05 |
| 40 | 3 | 19,456 | 97.77 |
| 40 | 4 | 1,795 | 9.02 |
| 40 | 5 | 33 | 0.17 |
| 80 | 3 | 7,580 | 38.09 |
| 80 | 4 | 104 | 0.52 |
| 80 | 5 | 0 | 0.00 |

Al crecer `k`, es menos probable que dos documentos aleatorios compartan un
fragmento completo; al crecer `v`, también disminuyen las coincidencias
accidentales. La supervivencia puede pasar de casi todas las parejas a ninguna,
por lo que los parámetros se deben elegir en función del corpus. `v=40`, `k=4`
cae dentro del rango informativo en este experimento.

## Comparación y ley de Amdahl

Para el detector directo con 400 documentos, el tiempo medido da
$S=T_s/T_p=2168.135/527.958\approx4.11$. Con ocho
procesadores disponibles, la fracción secuencial efectiva inferida por la ley
de Amdahl es:

$$
f = \frac{1/S - 1/8}{1 - 1/8} \approx 0.135.
$$

El techo idealizado correspondiente sería
$S_{\max}=1/f\approx7.4$. Es una estimación efectiva derivada del tiempo observado,
no una medición aislada de una única sección serial: incluye los costos no
paralelizados y la sobrecarga del planificador. La aceleración observada, 4.11,
queda debajo del techo ideal, como se espera.

En la solución con índice de 400 documentos, el factor observado es
$408.750/314.739\approx1.30$, mucho menor. Al descartar más del 90% de las
parejas, se reduce precisamente el trabajo caro que `similitudesPar` divide.
En cambio, la generación y deduplicación de candidatas, el desplazamiento y la fusión de
los mapas y el ranking quedan secuenciales. La fracción efectiva serial
estimada para ese factor es aproximadamente 0.74, con un techo ideal de solo
1.36; esto ilustra que las ganancias del índice y del paralelismo no se
acumulan linealmente.

## Ganancia conjunta

Con 400 documentos el índice secuencial mejoró el tiempo directo por un
factor $2168.135/408.750\approx5.30$. La combinación alcanzó
$2168.135/314.739\approx6.89$ frente al directo secuencial. Tras el filtrado,
el factor adicional fue solo $1.30$. En particular, construir el índice en
paralelo costó 183.091 ms frente a 117.365 ms en secuencial. La creación de
mapas parciales se reparte, pero el desplazamiento y la fusión posteriores
se hacen en serie. No se midieron por separado todas las fases, por lo que
estos datos no permiten atribuir todo el costo residual a una sola de ellas.

## Limitaciones de esta evaluación

Los datos son de una máquina con ocho procesadores disponibles y no deben
presentarse como resultados de una máquina distinta. La selección de corte se
hizo para `n=400`, `t=500`, `v=40`, `k=4`; conviene repetirla para otros tamaños.
La generación aleatoria de corpus se controla con semilla para repetir la
instancia, pero la variación de JVM, recolección de basura y carga del equipo
afecta los tiempos. Finalmente, `indiceInvertidoPar` paraleliza la construcción
de dos mapas, pero la extracción de candidatas continúa secuencial y es un
candidato claro para un trabajo posterior.
