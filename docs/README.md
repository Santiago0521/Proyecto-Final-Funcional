# Informes del proyecto

Los cuatro informes solicitados están organizados así:

- `Proceso.md`: traza de `similitudesPar`, árbol lógico de llamadas, uso de
  `for` con `yield` y observación sobre `fragmentos`, que actualmente usa
  `sliding` en vez de recursión explícita.
- `Correccion.md`: argumentos de corrección secuenciales y paralelos, las dos
  propiedades del índice/huellas, y una revisión honesta de la cobertura y de
  los casos límite.
- `Paralelizacion.md`: estrategia, condiciones de medición, resultados de las
  etapas, tres tablas principales, supervivencia de parejas, corte y estimación
  con la ley de Amdahl.
- `Conclusiones.md`: aprendizajes, límites de los experimentos y asuntos que
  todavía requieren trabajo.

Las mediciones de `Paralelizacion.md` se obtuvieron en el entorno de desarrollo
descrito allí. No deben atribuirse a otro equipo o máquina; si el informe final
requiere los resultados del equipo, repitan el experimento en la máquina usada
para la sustentación y reemplacen los datos.

Las pruebas existentes no alcanzan todavía cinco casos propios para cada
función, como pide la rúbrica. `Correccion.md` identifica las funciones cuya
cobertura debe ampliarse. Asimismo, los informes registran dos límites de la
implementación actual: `fragmentos` no es recursiva y el detector con índice no
es equivalente al directo cuando el umbral es cero o negativo.
