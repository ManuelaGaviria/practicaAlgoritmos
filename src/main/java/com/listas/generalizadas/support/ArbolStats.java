package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;
import com.listas.generalizadas.support.ArbolRelations.PersonView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Métricas/estadísticas del árbol (grado, niveles, etc.). */
public final class ArbolStats {
    private ArbolStats() {}

    // ===== Resultado: nodos con mayor grado (todos los empatados) =====
    public static class MaxDegreeAllInfo {
        public enum Status { EMPTY, FOUND }
        public final Status status;
        public final List<PersonView> nodos; // empatados
        public final int grado;              // número de hijos
        public MaxDegreeAllInfo(Status status, List<PersonView> nodos, int grado) {
            this.status = status; this.nodos = nodos; this.grado = grado;
        }
    }

    /** Devuelve TODOS los nodos con el mayor número de hijos (grado).
     *  Si el árbol tiene un solo nodo sin hijos, retorna ese nodo con grado 0.
     */
    public static MaxDegreeAllInfo nodosConMayorGrado(Nodo raiz) {
        if (raiz == null) return new MaxDegreeAllInfo(MaxDegreeAllInfo.Status.EMPTY, List.of(), 0);

        // Acumulador de mejor grado y empatados (únicos por cédula)
        final class Best {
            int grado = -1;
            LinkedHashMap<Integer, PersonView> winners = new LinkedHashMap<>();
        }
        Best best = new Best();

        java.util.function.BiConsumer<Nodo, Boolean> visit = new java.util.function.BiConsumer<>() {
            @Override public void accept(Nodo elem, Boolean esRaiz) {
                // Hijos del elemento
                Nodo hijos = esRaiz ? rootChildrenStart(raiz) : childrenStart(elem);
                int g = countChain(hijos);

                PersonView pv = toView(elem);
                if (g > best.grado) {
                    best.grado = g;
                    best.winners.clear();
                    best.winners.put(pv.cedula, pv);
                } else if (g == best.grado) {
                    best.winners.put(pv.cedula, pv);
                }

                // DFS a los hijos
                for (Nodo c = hijos; c != null; c = c.getLiga()) {
                    this.accept(c, false);
                }
            }
        };

        // Empezar por la raíz
        visit.accept(raiz, true);

        return new MaxDegreeAllInfo(
                MaxDegreeAllInfo.Status.FOUND,
                new ArrayList<>(best.winners.values()),
                best.grado
        );
    }

    // ---------- Helpers internos (estrictos) ----------

    /** Hijos de la raíz: cabecera sin head en raiz.liga */
    private static Nodo rootChildrenStart(Nodo raiz) {
        Nodo cab = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
        return (cab != null) ? cab.getLiga() : null;
    }

    /** Inicio de hijos de un elemento NO-raíz.
     *  Cabecera (sw=1) => hijos en cabecera.ligaLista.liga (head.liga).
     *  Persona (sw=0)  => null (si gana hijos, pasa a cabecera).
     */
    private static Nodo childrenStart(Nodo elemento) {
        if (elemento == null) return null;
        if (elemento.getSw() == 1) {
            Nodo head = elemento.getLigaLista();
            return (head != null) ? head.getLiga() : null;
        }
        return null;
    }

    /** Cuenta nodos en una cadena de hermanos. */
    private static int countChain(Nodo start) {
        int k = 0; for (Nodo p = start; p != null; p = p.getLiga()) k++; return k;
    }

    /** Vista persona (si es cabecera, usa el head). */
    private static PersonView toView(Nodo elemento) {
        if (elemento.getSw() == 1 && elemento.getLigaLista() != null) {
            Nodo head = elemento.getLigaLista();
            return new PersonView(head.getNombre(), head.getCedula(), head.getEdad());
        }
        return new PersonView(elemento.getNombre(), elemento.getCedula(), elemento.getEdad());
    }

    // ===== Resultado de mayor nivel (profundidad) =====
    public static class MaxLevelInfo {
        public enum Status { EMPTY, FOUND }
        public final Status status;
        public final java.util.List<com.listas.generalizadas.support.ArbolRelations.PersonView> nodos; // empatados
        public final int nivel; // 0 = raíz, 1 = hijos de la raíz, etc.
        public MaxLevelInfo(Status status,
                            java.util.List<com.listas.generalizadas.support.ArbolRelations.PersonView> nodos,
                            int nivel) {
            this.status = status; this.nodos = nodos; this.nivel = nivel;
        }
    }

    /** Devuelve TODOS los nodos situados en el mayor nivel (más profundo).
     *  Nivel 0 = raíz; si el árbol solo tiene raíz, retorna raíz con nivel 0.
     */
    public static MaxLevelInfo nodosConMayorNivel(Nodo raiz) {
        if (raiz == null) return new MaxLevelInfo(MaxLevelInfo.Status.EMPTY, java.util.List.of(), 0);

        // Acumulador del mejor nivel y la lista de empatados (únicos por cédula)
        final class Best {
            int nivel = -1;
            java.util.LinkedHashMap<Integer, com.listas.generalizadas.support.ArbolRelations.PersonView> winners =
                    new java.util.LinkedHashMap<>();
        }
        Best best = new Best();

        // DFS: visita elemento en 'nivel' y baja a sus hijos
        java.util.function.BiConsumer<Nodo, Integer> dfs = new java.util.function.BiConsumer<>() {
            @Override public void accept(Nodo elem, Integer nivel) {
                var pv = toView(elem);

                if (nivel > best.nivel) {
                    best.nivel = nivel;
                    best.winners.clear();
                    best.winners.put(pv.cedula, pv);
                } else if (nivel == best.nivel) {
                    best.winners.put(pv.cedula, pv); // evita duplicados por cédula
                }

                // Hijos del elemento
                Nodo hijos = (elem == raiz) ? rootChildrenStart(raiz) : childrenStart(elem);
                for (Nodo c = hijos; c != null; c = c.getLiga()) {
                    this.accept(c, nivel + 1);
                }
            }
        };

        // Empezamos en la raíz con nivel 0
        dfs.accept(raiz, 0);

        return new MaxLevelInfo(
                MaxLevelInfo.Status.FOUND,
                new java.util.ArrayList<>(best.winners.values()),
                best.nivel
        );
    }

    // ===== Altura del árbol (dos modos) =====
    public static class HeightInfo {
        public enum Status { EMPTY, FOUND }
        public final Status status;
        /** edges: -1 vacío / 0 solo raíz; levels: 0 vacío / 1 solo raíz */
        public final int altura;
        public HeightInfo(Status status, int altura) {
            this.status = status; this.altura = altura;
        }
    }

    /** Altura total del árbol.
     *  raizNivelUno=false -> "edges": raíz=0 (vacío=-1, solo raíz=0)
     *  raizNivelUno=true  -> "levels": raíz=1 (vacío=0,  solo raíz=1)
     */
    public static HeightInfo alturaArbol(Nodo raiz, boolean raizNivelUno) {
        if (raiz == null) {
            return new HeightInfo(HeightInfo.Status.EMPTY, raizNivelUno ? 0 : -1);
        }

        final int start = raizNivelUno ? 1 : 0;  // nivel inicial de la raíz
        final int[] best = { start - 1 };        // para que cuente bien si no baja a hijos

        java.util.function.BiConsumer<Nodo, Integer> dfs = new java.util.function.BiConsumer<>() {
            @Override public void accept(Nodo elem, Integer nivel) {
                if (nivel > best[0]) best[0] = nivel;

                Nodo hijos = (elem == raiz) ? rootChildrenStart(raiz) : childrenStart(elem);
                for (Nodo c = hijos; c != null; c = c.getLiga()) {
                    this.accept(c, nivel + 1);
                }
            }
        };

        dfs.accept(raiz, start);
        return new HeightInfo(HeightInfo.Status.FOUND, best[0]);
    }

    /** Compatibilidad: modo "edges" por defecto (raíz=0). */
    public static HeightInfo alturaArbol(Nodo raiz) {
        return alturaArbol(raiz, false);
    }

    // ===== Nivel de un registro (raíz = nivel 1) =====
    public static class LevelInfo {
        public enum Status { FOUND, NOT_FOUND, EMPTY }
        public final Status status;
        public final com.listas.generalizadas.support.ArbolRelations.PersonView persona; // null si NOT_FOUND/EMPTY
        public final int nivel;  // nivel >= 1 si FOUND
        public LevelInfo(Status status, com.listas.generalizadas.support.ArbolRelations.PersonView persona, int nivel) {
            this.status = status; this.persona = persona; this.nivel = nivel;
        }
    }

    /** Devuelve el nivel (1-based) de la persona con 'cedula'.
     *  - EMPTY si el árbol está vacío
     *  - NOT_FOUND si la cédula no existe
     *  - FOUND con nivel >= 1 si existe
     */
    public static LevelInfo nivelDe(Nodo raiz, int cedula) {
        if (raiz == null) return new LevelInfo(LevelInfo.Status.EMPTY, null, 0);

        // DFS desde la raíz con nivel inicial 1
        class Found { com.listas.generalizadas.support.ArbolRelations.PersonView pv; int nivel = -1; }
        Found found = new Found();

        java.util.function.BiConsumer<Nodo, Integer> dfs = new java.util.function.BiConsumer<>() {
            @Override public void accept(Nodo elem, Integer nivel) {
                if (found.nivel != -1) return; // ya encontrado

                if (cedulaDeElemento(elem) == cedula) {
                    found.pv = toView(elem);
                    found.nivel = nivel;
                    return;
                }

                Nodo hijos = (elem == raiz) ? rootChildrenStart(raiz) : childrenStart(elem);
                for (Nodo c = hijos; c != null && found.nivel == -1; c = c.getLiga()) {
                    this.accept(c, nivel + 1);
                }
            }
        };

        dfs.accept(raiz, 1);

        if (found.nivel == -1) return new LevelInfo(LevelInfo.Status.NOT_FOUND, null, 0);
        return new LevelInfo(LevelInfo.Status.FOUND, found.pv, found.nivel);
    }

    // --- helper interno: cédula “visible” (cabecera -> head.cedula; persona -> propia)
    private static int cedulaDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getCedula()
                : elemento.getCedula();
    }

    // ===== Registros por nivel (raíz = nivel 1) =====
    public static class LevelRecordsInfo {
        public enum Status { EMPTY, BAD_LEVEL, NO_RECORDS, FOUND }
        public final Status status;
        public final int nivel;
        public final java.util.List<com.listas.generalizadas.support.ArbolRelations.PersonView> registros; // vacío si NO_RECORDS
        public LevelRecordsInfo(Status status, int nivel, java.util.List<com.listas.generalizadas.support.ArbolRelations.PersonView> registros) {
            this.status = status; this.nivel = nivel; this.registros = registros;
        }
    }

    /** Devuelve todos los registros ubicados en el 'nivel' (1-based).
     *  - EMPTY si el árbol está vacío
     *  - BAD_LEVEL si nivel < 1
     *  - NO_RECORDS si no hay nodos en ese nivel
     *  - FOUND con la lista (ordenada por cédula asc)
     */
    public static LevelRecordsInfo registrosPorNivel(Nodo raiz, int nivel) {
        if (raiz == null) return new LevelRecordsInfo(LevelRecordsInfo.Status.EMPTY, nivel, java.util.List.of());
        if (nivel < 1)     return new LevelRecordsInfo(LevelRecordsInfo.Status.BAD_LEVEL, nivel, java.util.List.of());

        // BFS por niveles (raíz arranca en nivel 1)
        java.util.ArrayDeque<Nodo> qN = new java.util.ArrayDeque<>();
        java.util.ArrayDeque<Integer> qL = new java.util.ArrayDeque<>();
        qN.add(raiz); qL.add(1);

        java.util.ArrayList<com.listas.generalizadas.support.ArbolRelations.PersonView> acc = new java.util.ArrayList<>();

        while (!qN.isEmpty()) {
            Nodo cur = qN.removeFirst();
            int lvl  = qL.removeFirst();

            if (lvl == nivel) {
                acc.add(toView(cur));
                // No encolamos sus hijos; seguimos drenando la cola por si hay más en este mismo nivel
                continue;
            }
            if (lvl > nivel) {
                // Ya pasamos el nivel objetivo (BFS garantiza orden por nivel)
                break;
            }

            // Encolar hijos sólo si aún no llegamos al nivel objetivo
            Nodo hijos = (cur == raiz) ? rootChildrenStart(raiz) : childrenStart(cur);
            for (Nodo c = hijos; c != null; c = c.getLiga()) {
                qN.addLast(c);
                qL.addLast(lvl + 1);
            }
        }

        if (acc.isEmpty()) {
            return new LevelRecordsInfo(LevelRecordsInfo.Status.NO_RECORDS, nivel, java.util.List.of());
        }

        // Ordenar por cédula ascendente
        java.util.List<com.listas.generalizadas.support.ArbolRelations.PersonView> sorted = acc.stream()
                .sorted(java.util.Comparator.comparingInt(p -> p.cedula))
                .toList();

        return new LevelRecordsInfo(LevelRecordsInfo.Status.FOUND, nivel, sorted);
    }

}
