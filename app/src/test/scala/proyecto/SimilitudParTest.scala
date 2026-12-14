package proyecto

import org.scalatest.funsuite.AnyFunSuite
import org.junit.runner.RunWith
import org.scalatestplus.junit.JUnitRunner
import Similitud._
import SimilitudPar._

/**
 * Pruebas de contrato de la versión paralela: cada una compara contra la
 * versión secuencial, que es la condición que pide el enunciado. No se
 * modifican.
 */
@RunWith(classOf[JUnitRunner])
class SimilitudParTest extends AnyFunSuite {

  val c1: Corpus = Vector(
    ("d0", Vector("el", "gato", "duerme", "en", "el", "sofa")),
    ("d1", Vector("el", "gato", "duerme", "en", "la", "alfombra")),
    ("d2", Vector("la", "lluvia", "moja", "el", "parque")))

  val c2: Corpus = Vector(
    ("e0", Vector("la", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e1", Vector("toda", "funcion", "recursiva", "termina", "cuando", "llega",
      "al", "caso", "base")),
    ("e2", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "tareas", "independientes")),
    ("e3", Vector("el", "paralelismo", "divide", "el", "trabajo", "en",
      "hilos", "independientes")))

  test("huellasPar: da lo mismo que la secuencial") {
    assert(huellasPar(c1, 3) == huellas(c1, 3))
    assert(huellasPar(c2, 3) == huellas(c2, 3))
  }

  test("similitudesPar: da lo mismo que la secuencial, y conserva el orden") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)
    assert(similitudesPar(hs, ps, 1) == similitudes(hs, ps))
    assert(similitudesPar(hs, ps, 100) == similitudes(hs, ps))
  }

  test("fusionar: une los conjuntos del fragmento que está en los dos") {
    val g: Fragmento = Vector("a", "b")
    val h: Fragmento = Vector("c", "d")
    val i1: Indice = Map(g -> Set(0), h -> Set(1))
    val i2: Indice = Map(g -> Set(2))
    assert(fusionar(i1, i2) == Map(g -> Set(0, 2), h -> Set(1)))
    assert(fusionar(i1, Map()) == i1)
  }

  test("indiceInvertidoPar: da lo mismo que la secuencial en los ejemplos") {
    assert(indiceInvertidoPar(huellas(c1, 3)) == indiceInvertido(huellas(c1, 3)))
    assert(indiceInvertidoPar(huellas(c2, 3)) == indiceInvertido(huellas(c2, 3)))
  }

  test("detectar: las cuatro versiones coinciden") {
    val directo = detectarDirecto(c2, 3, 0.3, 5)
    assert(detectarConIndice(c2, 3, 0.3, 5) == directo)
    assert(detectarDirectoPar(c2, 3, 0.3, 5, 2) == directo)
    assert(detectarConIndicePar(c2, 3, 0.3, 5, 2) == directo)
  }

  // Tests Nuevos de huellasPar
    test("huellasPar: funciona con un corpus vacío") {
    val c: Corpus = Vector.empty

    assert(huellasPar(c, 3) == huellas(c, 3))
  }

  test("huellasPar: funciona con un único documento") {
    val c: Corpus = Vector(
      ("d0", Vector("sol", "brilla", "hoy"))
    )

    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  test("huellasPar: conserva el orden de los documentos") {
    val c: Corpus = Vector(
      ("d0", Vector("gato", "duerme", "casa")),
      ("d1", Vector("perro", "corre", "parque")),
      ("d2", Vector("ave", "vuela", "cielo")),
      ("d3", Vector("pez", "nada", "agua"))
    )

    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  test("huellasPar: funciona con una cantidad impar de documentos") {
    val c: Corpus = Vector(
      ("d0", Vector("a", "b", "c")),
      ("d1", Vector("d", "e", "f")),
      ("d2", Vector("g", "h", "i"))
    )

    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  test("huellasPar: funciona con una cantidad par de documentos") {
    val c: Corpus = Vector(
      ("d0", Vector("a", "b", "c")),
      ("d1", Vector("a", "d", "e")),
      ("d2", Vector("f", "g", "h")),
      ("d3", Vector("f", "i", "j"))
    )

    assert(huellasPar(c, 2) == huellas(c, 2))
  }

  // Tests Nuevos de similitudesPar
    test("similitudesPar: funciona con un vector de parejas vacío") {
    val hs = huellas(c1, 3)
    val ps: Vector[Pareja] = Vector.empty

    assert(similitudesPar(hs, ps, 2) == similitudes(hs, ps))
  }

  test("similitudesPar: funciona con una sola pareja") {
    val hs = huellas(c1, 3)
    val ps = Vector((0, 1))

    assert(similitudesPar(hs, ps, 1) == similitudes(hs, ps))
  }

  test("similitudesPar: funciona con corte igual a uno") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)

    assert(similitudesPar(hs, ps, 1) == similitudes(hs, ps))
  }

  test("similitudesPar: funciona con corte mayor que las parejas") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)

    assert(similitudesPar(hs, ps, 100) == similitudes(hs, ps))
  }

  test("similitudesPar: conserva el orden con diferentes cortes") {
    val hs = huellas(c2, 3)
    val ps = parejas(c2.length)

    val esperado = similitudes(hs, ps)

    assert(similitudesPar(hs, ps, 1) == esperado)
    assert(similitudesPar(hs, ps, 2) == esperado)
    assert(similitudesPar(hs, ps, 100) == esperado)
  }

  test("similitudesPar: divide parejas impares y conserva el orden recibido") {
    val hs: Vector[Huella] = Vector(
      Set(Vector("a"), Vector("b")),
      Set(Vector("a"), Vector("c")),
      Set(Vector("b"), Vector("c")),
      Set.empty
    )
    val ps: Vector[Pareja] = Vector((2, 3), (0, 1), (0, 2), (1, 2), (0, 3))
    val esperado: Vector[Medicion] = Vector(
      (2, 3, 0.0),
      (0, 1, 1.0 / 3.0),
      (0, 2, 1.0 / 3.0),
      (1, 2, 1.0 / 3.0),
      (0, 3, 0.0)
    )

    assert(similitudesPar(hs, ps, 2) == esperado)
  }
  
  // Tests Nuevos de fusionar
  

  
  // Tests Nuevos de indiceInvertidoPar



  // Tests Nuevos de detectarDirectoPar
  test("detectarDirectoPar: un corpus vacío no produce resultados") {
    val c: Corpus = Vector.empty

    assert(detectarDirectoPar(c, 2, 0.1, 5, 2).isEmpty)
  }

  test("detectarDirectoPar: un único documento no genera comparaciones") {
    val c: Corpus = Vector(
      ("d0", Vector("sol", "brilla", "hoy"))
    )

    assert(detectarDirectoPar(c, 2, 0.0, 5, 2).isEmpty)
  }

  test("detectarDirectoPar: dos documentos idénticos tienen similitud uno") {
    val c: Corpus = Vector(
      ("d0", Vector("sol", "brilla", "hoy")),
      ("d1", Vector("sol", "brilla", "hoy"))
    )

    assert(detectarDirectoPar(c, 2, 1.0, 5, 2) ==
      Vector((0, 1, 1.0)))
  }

  test("detectarDirectoPar: conserva parejas con similitud cero cuando el umbral es cero") {
    val c: Corpus = Vector(
      ("d0", Vector("sol", "brilla", "hoy")),
      ("d1", Vector("luna", "duerme", "noche"))
    )

    assert(detectarDirectoPar(c, 2, 0.0, 5, 2) ==
      Vector((0, 1, 0.0)))
  }

  test("detectarDirectoPar: filtra, ordena y limita los resultados independientemente del corte") {
    val c: Corpus = Vector(
      ("d0", Vector("a", "b", "c", "d")),
      ("d1", Vector("a", "b", "c", "x")),
      ("d2", Vector("a", "b", "y", "z")),
      ("d3", Vector("m", "n", "o", "p"))
    )

    val esperado: Vector[Medicion] = Vector(
      (0, 1, 0.5),
      (0, 2, 0.2)
    )

    assert(detectarDirectoPar(c, 2, 0.15, 2, 1) == esperado)
    assert(detectarDirectoPar(c, 2, 0.15, 2, 100) == esperado)
  }

  // Tests Nuevos de detectarConIndicePar

  test("detectarConIndicePar: un corpus vacío no produce resultados") {
    val c: Corpus = Vector.empty

    assert(detectarConIndicePar(c, 2, 0.1, 5, 2).isEmpty)
  }

  test("detectarConIndicePar: documentos sin fragmentos no generan candidatas") {
    val c: Corpus = Vector(
      ("d0", Vector("sol")),
      ("d1", Vector("sol")),
      ("d2", Vector("luna"))
    )

    assert(detectarConIndicePar(c, 2, 0.1, 5, 2).isEmpty)
  }

  test("detectarConIndicePar: dos documentos idénticos tienen similitud uno") {
    val c: Corpus = Vector(
      ("d0", Vector("sol", "brilla", "hoy")),
      ("d1", Vector("sol", "brilla", "hoy"))
    )

    assert(detectarConIndicePar(c, 2, 1.0, 5, 2) ==
      Vector((0, 1, 1.0)))
  }

  test("detectarConIndicePar: no incluye documentos sin fragmentos compartidos") {
    val c: Corpus = Vector(
      ("d0", Vector("sol", "brilla", "hoy")),
      ("d1", Vector("luna", "duerme", "noche")),
      ("d2", Vector("mar", "mueve", "olas"))
    )

    assert(detectarConIndicePar(c, 2, 0.1, 5, 2).isEmpty)
  }

  test("detectarConIndicePar: conserva los resultados y el orden para distintos cortes") {
    val c: Corpus = Vector(
      ("d0", Vector("a", "b", "c", "d")),
      ("d1", Vector("a", "b", "c", "x")),
      ("d2", Vector("a", "b", "y", "z")),
      ("d3", Vector("m", "n", "o", "p"))
    )

    val esperado: Vector[Medicion] = Vector(
      (0, 1, 0.5),
      (0, 2, 0.2),
      (1, 2, 0.2)
    )

    assert(detectarConIndicePar(c, 2, 0.15, 10, 1) == esperado)
    assert(detectarConIndicePar(c, 2, 0.15, 10, 100) == esperado)

    assert(
      detectarConIndicePar(c, 2, 0.15, 10, 1) ==
      detectarDirectoPar(c, 2, 0.15, 10, 1)
    )
  }
}
