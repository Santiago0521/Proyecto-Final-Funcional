# Conclusiones

El resultado más claro del experimento es que reducir el trabajo puede ser más
importante que repartirlo: con `n=400`, `v=40` y `k=4`, el índice dejó como
candidatas cerca del 9% de las parejas y redujo el tiempo secuencial medido de
2168 ms a 409 ms. Paralelizar la comparación directa también ayudó (528 ms),
pero al combinar el índice con el paralelismo la mejora frente al índice solo
fue de 23%. Una vez descartadas la mayoría de comparaciones, la construcción
del índice y la generación secuencial de candidatas adquieren más peso.

Si se retomara el diseño, se empezaría validando umbrales extremos y midiendo
cada etapa por separado antes de elegir una estrategia paralela. En particular,
el detector con índice no conserva la equivalencia con el directo para umbral
cero, y `fragmentos` usa `sliding` aunque el enunciado pide recursión explícita.
También se deben ampliar las pruebas para alcanzar cinco casos propios por
cada función: la suite actual todavía no cubre ese mínimo en varias funciones.

No se puede fijar un máximo de documentos a partir de las instancias probadas:
solo se midieron hasta 400 documentos y 500 palabras por documento. El enfoque
directo escala cuadráticamente en el número de documentos, mientras el índice
depende de cuántas parejas comparten fragmentos; una elección distinta de `v` o
`k` puede hacer que sobrevivan casi todas o ninguna. Para corpus mucho mayores
habría que medir primero la distribución real de fragmentos y considerar una
estructura de índice con construcción y generación de candidatas paralelas,
además de controlar memoria y evitar materializar todas las parejas.
