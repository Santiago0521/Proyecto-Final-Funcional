# Informe de paralelización

## Estrategia

El 14 de diciembre de 2026 medimos las funciones del [commit 6fbc401](https://github.com/Santiago0521/Proyecto-Final-Funcional/commit/6fbc40175d046789dabe5c7f6d9d984156ded980) con ventanas por recursión de cola. En `huellasPar` cada mitad del corpus se procesa de forma independiente. En `similitudesPar` el vector de parejas se divide recursivamente hasta tener como máximo el corte o una pareja. Se concatenan los resultados en orden. En `indiceInvertidoPar` se construyen dos mapas en paralelo. Se desplazan las posiciones de la derecha y se unen los conjuntos de documentos por clave.

El detector directo paralelo reparte el cálculo de las huellas y de las similitudes. El detector indexado paralelo también reparte la construcción de los mapas. La enumeración de parejas y el ranking se mantienen secuenciales para conservar un orden global. La extracción de candidatas exige eliminar duplicados entre claves.

## Condiciones de medición

- JVM de la aplicación OpenJDK 64-Bit Server VM 17.0.20.1, Windows 11 amd64.
- Procesadores lógicos visibles para la JVM, 4. Paralelismo configurado en el grupo de tareas, 4.
- Prefijos de un mismo corpus de 400 documentos, semilla 42, 500 palabras por documento, vocabulario 40 y ventanas de 4 palabras. Umbral 0.05, tope 20 y corte 128 salvo en el barrido.
- Se usó System.nanoTime en una sola JVM. Cada variante tuvo dos rondas de calentamiento y cinco mediciones. Se alternó el orden de las variantes secuencial y paralela. Se informa la mediana en milisegundos. La generación de datos y las comparaciones de resultados quedan fuera del cronómetro.
- Las fases aisladas reutilizan entradas precalculadas. Los detectores completos incluyen todas sus etapas. Las medianas de fases separadas no se deben sumar para deducir el tiempo total.

Para medir, se usó una copia temporal del proyecto con un programa de medición en lugar del `App.scala` de ejemplos. Las implementaciones de ambos detectores y el paquete `common` se conservaron. Cada salida se comparó fuera del intervalo medido con una referencia secuencial. En los detectores completos la referencia fue `detectarDirecto` sobre el mismo corpus. Las 115 pruebas de Gradle pasaron sin omisiones.

El archivo de mediciones contiene 322 registros. Para cada una de las 46 combinaciones de tamaño, fase, modalidad y corte se descartaron las rondas 1 y 2 y se tomó la mediana de las rondas 3 a 7. Así se utilizaron 230 observaciones. Calculamos los porcentajes con las medianas sin redondear. Las tablas muestran tres decimales.

## Supervivencia de parejas

Con 200 documentos se reinició la semilla para cada combinación y se contaron candidatas únicas sobre 19 900 parejas.

|v|k|Candidatas|Supervivencia|
|---|---|---|---|
|20|3|19900|100.000 %|
|20|4|15416|77.467 %|
|20|5|1402|7.045 %|
|40|3|19456|97.769 %|
|40|4|1795|9.020 %|
|40|5|33|0.166 %|
|80|3|7580|38.090 %|
|80|4|104|0.523 %|
|80|5|0|0.000 %|

Al aumentar el vocabulario o la longitud de ventana suelen disminuir las coincidencias accidentales. La combinación elegida, 40 y 4, se encuentra entre el 5 % y el 80 % de supervivencia.

## Fases aisladas en milisegundos

|n|Huellas sec.|Huellas par.|Índice sec.|Índice par.|Similitudes sec.|Similitudes par.|
|---|---|---|---|---|---|---|
|50|6.816|6.012|22.625|28.464|41.789|19.663|
|100|11.273|8.888|31.445|52.462|166.862|69.762|
|200|21.145|13.914|87.714|132.999|678.736|316.122|
|400|42.108|29.425|179.869|200.253|2717.126|1365.165|

La comparación aislada usa todas las parejas. Con 400 documentos, la mediana de esta fase bajó de 2717.126 a 1365.165 ms. En cambio, construir el índice en paralelo tomó más tiempo en los cuatro tamaños. Los mapas parciales se construyen simultáneamente, pero todavía hay que desplazar las posiciones de la mitad derecha y fusionar las claves comunes.

## Tabla 1. Detector directo

|n|Secuencial (ms)|Paralela (ms)|Ahorro|
|---|---|---|---|
|50|85.894|34.410|59.939 %|
|100|202.112|92.004|54.479 %|
|200|744.132|347.373|53.318 %|
|400|3052.693|1476.052|51.648 %|

## Tabla 2. Algoritmos secuenciales

|n|Parejas|Candidatas|Supervivencia|Directo (ms)|Índice (ms)|
|---|---|---|---|---|---|
|50|1225|98|8.000 %|85.894|46.589|
|100|4950|425|8.586 %|202.112|81.978|
|200|19900|1795|9.020 %|744.132|214.169|
|400|79800|7214|9.040 %|3052.693|551.466|

## Tabla 3. Detector con índice

|n|Secuencial (ms)|Paralela (ms)|Ahorro|
|---|---|---|---|
|50|46.589|52.510|-12.709 %|
|100|81.978|105.289|-28.436 %|
|200|214.169|207.372|3.173 %|
|400|551.466|483.498|12.325 %|

## Selección del corte

Se compararon las 79 800 parejas de 400 documentos con las huellas ya construidas.

|Corte|Similitudes sec. (ms)|Similitudes par. (ms)|
|---|---|---|
|32|2638.494|1394.545|
|128|2717.126|1365.165|
|512|2565.523|1319.548|
|2048|2629.415|1385.748|

El menor tiempo paralelo observado fue 1319.548 ms con corte 512, un 3.342 % menos que con 128. Los intervalos observados se solapan (1252.830–1376.838 ms para 512 y 1278.058–1491.353 ms para 128). Por eso el mínimo de esta corrida no permite asegurar que 512 siempre gane. La versión secuencial no recibe un corte. Sus medianas varían porque se repitió la referencia en cada bloque. Los cortes pequeños crean más tareas y los grandes reducen las oportunidades de reparto. El mínimo se refiere a estos cuatro puntos. Se mantuvo el corte 128 en las demás tablas para conservar una referencia común.

## ¿Cuándo conviene paralelizar?

Con 500 palabras por documento, la versión directa paralela ahorró entre el 51.648 % y el 59.939 % respecto a la directa secuencial. La alternativa de menor mediana entre las cuatro cambió con el tamaño del corpus.

| Documentos | Menor mediana | Tiempo (ms) | Cambio al paralelizar el detector con índice |
|---:|---|---:|---|
| 50 | Directo paralelo | 34.410 | Tardó un 12.709 % más |
| 100 | Índice secuencial | 81.978 | Tardó un 28.436 % más |
| 200 | Índice paralelo | 207.372 | Ahorró un 3.173 % |
| 400 | Índice paralelo | 483.498 | Ahorró un 12.325 % |

Para 200 documentos, la diferencia de medianas fue de solo 6.796 ms. Los tiempos con índice variaron entre 198.961 y 230.207 ms en secuencial y entre 188.339 y 283.045 ms en paralelo. Ambos intervalos se solapan. Con cinco observaciones por variante, esa pequeña ventaja debe interpretarse con cautela. Los tamaños medidos tampoco permiten fijar el punto exacto de transición.

## ¿Se acumulan las ganancias?

Con 400 documentos, el índice dejó 7214 de las 79 800 parejas. Evitó 72 586 comparaciones de Jaccard. Para distinguir el efecto del algoritmo del efecto del paralelismo usamos la misma referencia, los 3052.693 ms del directo secuencial.

| Variante | Mediana (ms) | Factor frente al directo secuencial |
|---|---:|---:|
| Directo secuencial | 3052.693 | 1.000× |
| Directo paralelo | 1476.052 | 2.068× |
| Índice secuencial | 551.466 | 5.536× |
| Índice paralelo | 483.498 | 6.314× |

El índice por sí solo aportó más que paralelizar el directo. Combinar ambos cambios permitió ahorrar un 84.162 % del tiempo inicial. Sin embargo, si partimos de la versión que ya usa índice, paralelizar solo aporta un factor de 1.141×. Este factor adicional es menor que el 2.068× del directo porque el índice ya eliminó gran parte de las comparaciones que se podían repartir.

La construcción aislada del índice pasó de 179.869 a 200.253 ms, un aumento del 11.333 %. La extracción de candidatas recorre las listas de documentos, elimina duplicados y ordena las parejas en serie. Su peso relativo puede crecer cuando quedan pocas comparaciones. Las mediciones disponibles no aíslan la extracción, la fusión ni el ranking, por lo que no permiten determinar cuál de esas tres operaciones consume más tiempo.

## Ley de Amdahl

Para cada algoritmo se compara su tiempo secuencial $T_s$ con su propio tiempo paralelo $T_p$. El ahorro es $100(1-T_p/T_s)$ y el factor de aceleración es $S=T_s/T_p$. Usamos $P=4$ procesadores lógicos como aproximación a los recursos disponibles.

$$
S(P)=\frac{1}{f+(1-f)/P},\qquad
f=\frac{1/S-1/P}{1-1/P},\qquad
S_{\max}=\frac{1}{f}.
$$

| Detector con 400 documentos | Factor observado | Fracción serial efectiva | Techo estimado |
|---|---:|---:|---:|
| Directo | 2.068× | 0.3114 | 3.212× |
| Con índice | 1.141× | 0.8357 | 1.197× |

Por ejemplo, para el detector con índice se obtiene $f=(483.4982/551.4656-0.25)/0.75\approx0.8357$. Si se mantienen el problema y esa fracción efectiva, al aumentar los procesadores el factor tendería a 1.197×. Los cálculos se hicieron antes de redondear. El modelo incluye en la fracción efectiva los costos de coordinación y la variabilidad de la JVM. El techo es una extrapolación de esta corrida.

El factor combinado de 6.314× puede superar los cuatro procesadores porque incluye un cambio de algoritmo. Aplicar Amdahl directamente a esa comparación mezclaría la reducción del trabajo con su reparto entre procesadores.
