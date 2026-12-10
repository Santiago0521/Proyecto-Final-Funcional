# Corrección

## 1. Corrección de las funciones secuenciales

La solución secuencial busca calcular la similitud entre documentos mediante sus fragmentos de palabras consecutivas. Para ello, primero se normaliza el texto, después se construyen las huellas de los documentos y finalmente se calcula la similitud entre las parejas.

### 1.1. Función `normalizar`

La función `normalizar` recibe una cadena de texto y devuelve un vector de palabras normalizadas.

Primero convierte todos los caracteres a minúsculas utilizando `toLowerCase`. Después reemplaza conceptualmente los caracteres que no sean letras o números como separadores, mediante la expresión regular `[^\\p{L}\\p{N}]+`. Finalmente, elimina las cadenas vacías y convierte el resultado en un vector.

La función cumple su propósito porque cada palabra del resultado está en minúsculas y los separadores no producen elementos vacíos.

Por ejemplo:

```scala
normalizar("¡Hola, Mundo! 123")
```

Produce:

```scala
Vector("hola", "mundo", "123")
```

### 1.2. Función `fragmentos`

La función `fragmentos` recibe un vector de palabras y un tamaño `k`, y devuelve todos los fragmentos de exactamente `k` palabras consecutivas.

Si `k` es menor o igual a cero, o si el documento contiene menos de `k` palabras, devuelve un vector vacío. En caso contrario, utiliza `sliding(k)` para obtener las ventanas consecutivas.

Su corrección se puede justificar mediante inducción estructural sobre la longitud del vector de palabras.

**Caso base:**

Si el vector tiene menos de `k` palabras, no es posible construir ningún fragmento de tamaño `k`. La función devuelve `Vector.empty`, que es el resultado correcto.

**Paso inductivo:**

Supongamos que la función obtiene correctamente todos los fragmentos de tamaño `k` para un vector de palabras. Al agregar una palabra al final del vector, se conserva el orden de las ventanas anteriores y aparece una nueva ventana de tamaño `k` cuando la longitud alcanza el tamaño necesario.

Por lo tanto, la operación de ventanas consecutivas permite obtener todos los fragmentos posibles sin omitir posiciones.

En consecuencia, para un documento de longitud `t`, el número de fragmentos generados es:

\[
F(t,k)=
\begin{cases}
0 & \text{si } t<k \text{ o } k\leq 0\\
t-k+1 & \text{si } t\geq k
\end{cases}
\]

De esta expresión se obtiene la propiedad exigida:

\[
|F(t,k)|\leq t-k+1
\]

cuando \(t\geq k\).

### 1.3. Función `huella`

La función `huella` recibe un documento y construye el conjunto de sus fragmentos utilizando `fragmentos`.

Después convierte el vector obtenido en un conjunto mediante `toSet`. Esto permite que los fragmentos repetidos se almacenen una sola vez.

La función es correcta porque la huella representa precisamente el conjunto de fragmentos distintos que aparecen en el documento.

### 1.4. Función `huellas`

La función `huellas` aplica la función `huella` a cada documento del corpus mediante `map`.

Como `map` conserva el orden de los elementos, cada posición del vector resultante corresponde a la posición del documento original.

Por lo tanto, se obtiene una huella por cada documento y se conserva la correspondencia entre las posiciones del corpus y sus huellas.

### 1.5. Función `jaccard`

La función `jaccard` debe calcular el índice de Jaccard entre dos huellas. Este índice corresponde al tamaño de la intersección dividido entre el tamaño de la unión:

\[
J(A,B)=\frac{|A\cap B|}{|A\cup B|}
\]

Cuando ambas huellas están vacías, el resultado definido por el enunciado es cero, evitando una división por cero.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`. Por tanto, su comportamiento está especificado, pero falta completar su implementación para verificarlo.

### 1.6. Función `parejas`

La función `parejas` debe generar todas las parejas de posiciones distintas del corpus, cumpliendo que \(i<j\).

El número total de parejas que se deben generar para un corpus de tamaño \(n\) es:

\[
P(n)=\frac{n(n-1)}{2}
\]

Cada pareja debe aparecer una sola vez y el resultado debe conservar el orden establecido.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

### 1.7. Función `similitudes`

La función `similitudes` debe calcular el índice de Jaccard para cada pareja recibida, utilizando las huellas correspondientes a sus posiciones.

El resultado debe contener una medición por cada pareja y conservar exactamente el mismo orden del vector de entrada.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

### 1.8. Función `indiceInvertido`

La función `indiceInvertido` debe construir un mapa que asocie cada fragmento con el conjunto de posiciones de los documentos donde aparece.

Cada posición representa el índice del documento dentro del vector de huellas. Como se utilizan conjuntos, un mismo fragmento no debe registrar dos veces un documento.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

### 1.9. Función `parejasCandidatas`

La función `parejasCandidatas` obtiene las parejas de documentos que comparten al menos un fragmento.

Para ello, recorre los conjuntos de documentos asociados a cada entrada del índice y genera las parejas que cumplen \(i<j\).

Como una misma pareja puede compartir varios fragmentos, se utiliza `distinct` para eliminar duplicados. Finalmente, `sorted` ordena las parejas.

La función es correcta porque incluye únicamente parejas que comparten al menos un fragmento, evita repetirlas y entrega un resultado ordenado.

### 1.10. Función `ranking`

La función `ranking` recibe las mediciones, un umbral y una cantidad máxima de resultados.

Primero conserva las mediciones cuya similitud es mayor o igual al umbral. Después ordena los resultados de mayor a menor similitud. Cuando hay empates, utiliza las posiciones de los documentos para establecer un orden determinista.

Finalmente, `take(p)` limita la cantidad de resultados.

De esta manera, el resultado contiene las mediciones que cumplen el umbral, ordenadas correctamente y limitadas a la cantidad solicitada.

### 1.11. Función `detectarDirecto`

La solución directa realiza cuatro operaciones:

1. Calcula las huellas de todos los documentos.
2. Genera todas las parejas posibles.
3. Calcula la similitud de cada pareja.
4. Aplica el ranking para obtener los resultados finales.

Su corrección depende de que las funciones auxiliares produzcan las huellas, parejas y mediciones especificadas.

### 1.12. Función `detectarConIndice`

La solución con índice realiza las siguientes operaciones:

1. Calcula las huellas de los documentos.
2. Construye el índice invertido.
3. Obtiene las parejas candidatas.
4. Calcula las similitudes de esas parejas.
5. Aplica el ranking.

Esta solución evita calcular las similitudes de las parejas que no comparten ningún fragmento.

## 2. Propiedades de corrección

### 2.1. Cantidad máxima de fragmentos de una huella

Sea un documento de longitud \(t\) y un tamaño de fragmento \(k\).

Cada fragmento está formado por \(k\) palabras consecutivas. La primera ventana comienza en la posición cero y la última ventana completa comienza en la posición \(t-k\).

Por tanto, el número de ventanas posibles es:

\[
(t-k)+1=t-k+1
\]

La función `fragmentos` genera estas ventanas mediante `sliding(k)`. Posteriormente, `huella` convierte el resultado en un conjunto, por lo que los fragmentos repetidos se cuentan una sola vez.

En consecuencia:

\[
|\operatorname{huella}(d,k)|\leq t-k+1
\]

para \(t\geq k\).

Si \(t<k\), la huella es vacía.

### 2.2. Las parejas que no son candidatas tienen similitud cero

Sean dos documentos con huellas \(H_i\) y \(H_j\).

Si la pareja no aparece entre las parejas candidatas, significa que no comparte ningún fragmento. Por lo tanto:

\[
H_i\cap H_j=\varnothing
\]

Aplicando el índice de Jaccard:

\[
J(H_i,H_j)=
\frac{|H_i\cap H_j|}{|H_i\cup H_j|}
\]

Si la unión no es vacía, la intersección tiene tamaño cero y, por tanto:

\[
J(H_i,H_j)=0
\]

Si ambas huellas están vacías, la definición de la función también establece que el resultado es cero.

Por consiguiente, toda pareja que no sea candidata tiene similitud cero.

### 2.3. Equivalencia entre la solución directa y la solución con índice

La solución directa calcula la similitud de todas las parejas de documentos.

La solución con índice calcula únicamente las parejas candidatas, es decir, aquellas que comparten al menos un fragmento.

Según la propiedad anterior, todas las parejas que no son candidatas tienen similitud cero.

Por lo tanto, si el umbral de similitud es estrictamente positivo, esas parejas no pueden formar parte del ranking, porque no cumplen la condición de alcanzar el umbral.

Así, ambas soluciones producen el mismo conjunto de mediciones relevantes y, al utilizar la misma función `ranking`, producen el mismo resultado ordenado.

La condición de umbral positivo es importante: si el umbral fuera cero o negativo, las parejas con similitud cero también podrían entrar en el ranking de la solución directa.

## 3. Corrección de las funciones paralelas

La versión paralela debe producir exactamente los mismos resultados que la versión secuencial. Para conseguirlo, se utilizan operaciones paralelas que dividen el trabajo sin modificar el orden ni la correspondencia de los datos.

### 3.1. Función `huellasPar`

La función `huellasPar` divide el corpus en dos mitades utilizando `take` y `drop`.

Después calcula las huellas de ambas mitades mediante `parallel`, de manera que los dos cálculos se ejecutan concurrentemente.

Finalmente, concatena los resultados con `++`.

La función es correcta porque cada documento pertenece a una sola mitad, se calcula su huella mediante la misma función secuencial `huella` y la concatenación conserva el orden original del corpus.

Por tanto:

\[
\operatorname{huellasPar}(c,k)=\operatorname{huellas}(c,k)
\]

### 3.2. Función `similitudesPar`

La función `similitudesPar` utiliza la estrategia de dividir y vencer.

**Caso base:**

Cuando el número de parejas es menor o igual al corte, o cuando queda una sola pareja o ninguna, se utiliza directamente la función secuencial `similitudes`.

**Paso recursivo:**

Cuando el número de parejas supera el corte, el vector se divide en dos mitades. Ambas se procesan recursivamente mediante `parallel`.

Finalmente, los resultados se concatenan en el mismo orden de las parejas originales.

La función es correcta porque cada pareja se procesa una sola vez, las llamadas recursivas trabajan sobre partes independientes del vector y la concatenación conserva el orden.

Por tanto:

\[
\operatorname{similitudesPar}(hs,ps,corte)
=
\operatorname{similitudes}(hs,ps)
\]

### 3.3. Función `fusionar`

La función `fusionar` debe unir dos índices invertidos.

Cuando un fragmento aparece en ambos índices, debe combinar los conjuntos de posiciones de documentos mediante la unión de conjuntos. Cuando aparece en uno solo, debe conservar su información.

La unión de conjuntos es asociativa y conmutativa:

\[
(A\cup B)\cup C=A\cup(B\cup C)
\]

\[
A\cup B=B\cup A
\]

Estas propiedades permiten combinar índices parciales sin depender del orden de las operaciones.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

### 3.4. Función `indiceInvertidoPar`

La función `indiceInvertidoPar` debe construir índices parciales sobre las huellas y después combinarlos mediante `fusionar`.

La principal condición de corrección es que las posiciones de los documentos se mantengan respecto al corpus completo.

En particular, los documentos de la mitad derecha deben conservar sus posiciones originales. Si se construye el índice sobre una mitad que comienza en cero, sus posiciones deben desplazarse para representar correctamente el vector completo.

La unión de los índices parciales debe producir el mismo mapa que la función secuencial:

\[
\operatorname{indiceInvertidoPar}(hs)
=
\operatorname{indiceInvertido}(hs)
\]

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

### 3.5. Función `detectarDirectoPar`

La función `detectarDirectoPar` debe realizar la detección directa utilizando las funciones paralelas para calcular las huellas y las similitudes.

La estrategia consiste en mantener las mismas operaciones de la solución directa secuencial, sustituyendo las etapas correspondientes por sus versiones paralelas.

Como las versiones paralelas deben conservar los resultados y el orden de las versiones secuenciales, el ranking final debe ser equivalente.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

### 3.6. Función `detectarConIndicePar`

La función `detectarConIndicePar` debe ejecutar la solución basada en índice invertido utilizando las etapas paralelas.

Su corrección depende de que la construcción del índice paralelo conserve las posiciones de los documentos, que las parejas candidatas sean las mismas que en la versión secuencial y que las mediciones mantengan el mismo orden.

De esta manera, al aplicar el mismo ranking, el resultado debe coincidir con el de la solución secuencial.

**Estado de implementación:** en el código compartido, esta función todavía aparece como `???`.

## 4. Pruebas de corrección

Para comprobar el comportamiento de las funciones paralelas se utiliza el archivo `SimilitudParTest.scala`.

Las pruebas comparan los resultados paralelos con los resultados secuenciales utilizando dos corpus de ejemplo.

### 4.1. Prueba de `huellasPar`

Se comprueba que las huellas paralelas sean iguales a las secuenciales para los corpus `c1` y `c2`, utilizando fragmentos de tamaño tres.

Esto permite verificar que la división del corpus no modifica las huellas ni el orden de los documentos.

### 4.2. Prueba de `similitudesPar`

Se calcula la similitud de todas las parejas del corpus `c2`.

Se realizan dos comprobaciones: una utilizando un corte de uno y otra utilizando un corte de cien.

Esto permite comprobar el comportamiento de la estrategia recursiva con diferentes tamaños de corte y verificar que el resultado coincide con la versión secuencial.

### 4.3. Prueba de `fusionar`

Se utilizan dos índices pequeños que contienen un fragmento compartido y otro que aparece únicamente en uno de ellos.

Se comprueba que los documentos asociados al fragmento compartido se unan correctamente y que fusionar un índice con uno vacío conserve el índice original.

### 4.4. Prueba de `indiceInvertidoPar`

Se comparan los índices invertidos paralelos y secuenciales para los dos corpus de prueba.

Con esto se busca comprobar que la construcción paralela conserve los fragmentos y las posiciones correspondientes a los documentos.

### 4.5. Prueba de detección

Finalmente, se comparan las cuatro versiones de detección:

- Detección directa secuencial.
- Detección con índice secuencial.
- Detección directa paralela.
- Detección con índice paralela.

La prueba utiliza el corpus `c2`, un tamaño de fragmento de tres, un umbral de `0.3` y un máximo de cinco resultados. Se verifica que las cuatro versiones produzcan exactamente el mismo vector de mediciones.

## 5. Conclusión

La corrección de la solución se fundamenta en que cada documento se representa mediante el conjunto de sus fragmentos consecutivos, y que la similitud entre dos documentos se calcula utilizando el índice de Jaccard.

La solución directa considera todas las parejas, mientras que la solución con índice invertido evita comparar aquellas que no comparten fragmentos. Cuando el umbral es positivo, ambas estrategias producen el mismo ranking porque las parejas descartadas tienen similitud cero.

Por otra parte, la versión paralela divide el trabajo en partes independientes y combina sus resultados conservando el orden y la correspondencia de los documentos. Las pruebas de contrato permiten comprobar la equivalencia entre las implementaciones secuenciales y paralelas.

