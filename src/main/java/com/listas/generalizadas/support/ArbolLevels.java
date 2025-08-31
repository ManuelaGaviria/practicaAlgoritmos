package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;

/** Operaciones por nivel: eliminación masiva por nivel (con promociones). */
public final class ArbolLevels {
    private ArbolLevels() {}

    // ===== Resultado para el caller =====
    public static class LevelDeletionInfo {
        public enum Status { EMPTY, BAD_LEVEL, NO_CHANGES, OK }
        public final Status status;
        public final int nivel;
        public final int eliminados;  // nodos del nivel eliminados (incluye los reemplazados por hijo mayor)
        public final int promovidos;  // cuántas promociones se hicieron (padre -> hijo mayor)
        public LevelDeletionInfo(Status status, int nivel, int eliminados, int promovidos) {
            this.status = status; this.nivel = nivel; this.eliminados = eliminados; this.promovidos = promovidos;
        }
    }

    /** Resultado interno: info + nueva raíz (puede ser null). */
    public static final class LevelDeletionResult {
        public final LevelDeletionInfo info;
        public final Nodo nuevaRaiz;
        public LevelDeletionResult(LevelDeletionInfo info, Nodo nuevaRaiz) {
            this.info = info; this.nuevaRaiz = nuevaRaiz;
        }
    }

    /** Elimina TODOS los nodos ubicados en 'nivel' (1-based).
     *  Regla: si un nodo del nivel es padre, se reemplaza por su hijo de mayor edad;
     *  ese hijo adopta al resto de hermanos, manteniendo orden por CÉDULA.
     *  Devuelve info + la nueva raíz resultante (para que el servicio la actualice).
     */
    public static LevelDeletionResult eliminarNivel(Nodo raiz, int nivel) {
        if (raiz == null) {
            return new LevelDeletionResult(
                    new LevelDeletionInfo(LevelDeletionInfo.Status.EMPTY, nivel, 0, 0),
                    null
            );
        }
        if (nivel < 1) {
            return new LevelDeletionResult(
                    new LevelDeletionInfo(LevelDeletionInfo.Status.BAD_LEVEL, nivel, 0, 0),
                    raiz
            );
        }

        // Nivel 1: eliminar la raíz (promoción del hijo mayor si existe)
        if (nivel == 1) {
            int eliminados = 1;
            Nodo hijosRaiz = rootChildrenStart(raiz);
            int promovidos = (hijosRaiz != null) ? 1 : 0;

            // Reusar la lógica de eliminación de raíz de ArbolDelete
            ArbolDelete.DeleteResult dr = ArbolDelete.eliminar(raiz, raiz.getCedula());
            LevelDeletionInfo info = new LevelDeletionInfo(
                    (dr.ok ? LevelDeletionInfo.Status.OK : LevelDeletionInfo.Status.NO_CHANGES),
                    nivel, eliminados, promovidos
            );
            return new LevelDeletionResult(info, dr.nuevaRaiz);
        }

        // BFS hasta los padres del nivel objetivo (nivel - 1)
        java.util.ArrayDeque<Nodo> qN = new java.util.ArrayDeque<>();
        java.util.ArrayDeque<Integer> qL = new java.util.ArrayDeque<>();
        qN.add(raiz); qL.add(1);

        int eliminados = 0, promovidos = 0;
        boolean foundParents = false;

        while (!qN.isEmpty()) {
            Nodo cur = qN.removeFirst();
            int lvl = qL.removeFirst();

            if (lvl == nivel - 1) {
                int[] res = eliminarEnCadenaDePadre(raiz, cur);
                eliminados += res[0];
                promovidos += res[1];
                foundParents = true;
                // no bajamos más desde este padre; seguimos con otros del mismo nivel-1
                continue;
            }
            if (lvl >= nivel) {
                continue; // ya pasamos el nivel-1
            }

            // Encolar hijos
            Nodo hijos = (cur == raiz) ? rootChildrenStart(raiz) : childrenStart(cur);
            for (Nodo c = hijos; c != null; c = c.getLiga()) {
                qN.addLast(c);
                qL.addLast(lvl + 1);
            }
        }

        LevelDeletionInfo info = (!foundParents)
                ? new LevelDeletionInfo(LevelDeletionInfo.Status.NO_CHANGES, nivel, 0, 0)
                : new LevelDeletionInfo(LevelDeletionInfo.Status.OK, nivel, eliminados, promovidos);
        return new LevelDeletionResult(info, raiz);
    }

    /** Procesa la cadena de hijos de 'padre' (que están TODOS en el nivel a eliminar).
     *  Reemplaza/borra cada elemento según reglas y luego reordena toda la cadena por CÉDULA.
     *  @return [eliminados, promovidos]
     */
    private static int[] eliminarEnCadenaDePadre(Nodo raiz, Nodo padre) {
        // 1) Localizar el "anchor" cuya .liga apunta al primero de la cadena de hijos
        Nodo anchor;
        if (padre == raiz) {
            Nodo cab = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
            if (cab == null) return new int[]{0, 0}; // sin hijos
            anchor = cab; // hijos en anchor.liga
        } else if (padre.getSw() == 1 && padre.getLigaLista() != null) {
            anchor = padre.getLigaLista(); // head; hijos en head.liga
        } else {
            // Persona no-raíz sin cabecera: no tiene hijos
            return new int[]{0, 0};
        }

        Nodo first = anchor.getLiga();
        if (first == null) return new int[]{0, 0};

        java.util.ArrayList<Nodo> keep = new java.util.ArrayList<>(); // nuevos elementos del nivel (reemplazos)
        int eliminados = 0, promovidos = 0;

        // 2) Recorremos la cadena original SIN modificarla; decidimos qué queda
        for (Nodo curr = first; curr != null; curr = curr.getLiga()) {
            if (!tieneHijos(curr)) {
                eliminados++;
                continue;
            }

            // Es padre -> promover hijo de mayor edad y adopta al resto (orden por cédula)
            Nodo headHijos = headDePadre(curr);
            if (headHijos == null || headHijos.getLiga() == null) {
                eliminados++;
                continue;
            }

            PrevCurr pc = pickAndDetachHijoMayor(headHijos); // extrae 'max' de headHijos.liga
            Nodo mayor = pc.curr;
            Nodo resto = headHijos.getLiga();               // hijos restantes tras extraer 'mayor'

            // El mayor adopta al resto (y conserva los que ya tuviera)
            Nodo headMayor = ensureHeadDePersona(mayor);
            headMayor.setLiga( mergeSortedByCedula(headMayor.getLiga(), resto) );

            // Importante: despejar su .liga externa (vamos a reconstruir la cadena)
            mayor.setLiga(null);

            keep.add(mayor);
            eliminados++;
            promovidos++;
        }

        // 3) Reordenar por cédula ascendente y reconstruir la cadena del anchor
        keep.sort(java.util.Comparator.comparingInt(ArbolLevels::cedulaDeElemento));
        Nodo nuevoPrimero = null, tail = null;
        for (Nodo n : keep) {
            if (nuevoPrimero == null) nuevoPrimero = n;
            else tail.setLiga(n);
            tail = n;
        }
        if (tail != null) tail.setLiga(null);
        anchor.setLiga(nuevoPrimero); // si vacío, la cadena queda vacía

        return new int[]{eliminados, promovidos};
    }

    // ---------- Helpers estrictos (copiados/locales para independencia) ----------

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

    /** ¿Tiene hijos? (sirve tanto si 'elemento' es persona como cabecera). */
    private static boolean tieneHijos(Nodo elemento) {
        if (elemento == null) return false;
        if (elemento.getSw() == 1) {
            Nodo head = elemento.getLigaLista();
            return head != null && head.getLiga() != null;
        }
        // persona con cabecera colgando en liga (caso soportado)
        return elemento.getLiga() != null && elemento.getLiga().getSw() == 1
                && elemento.getLiga().getLiga() != null;
    }

    /** Head del padre (null si no lo es). */
    private static Nodo headDePadre(Nodo elemento) {
        if (elemento == null) return null;
        if (elemento.getSw() == 1) {
            return elemento.getLigaLista(); // head con .liga = hijos
        }
        if (elemento.getLiga() != null && elemento.getLiga().getSw() == 1) {
            return elemento.getLiga().getLigaLista();
        }
        return null;
    }

    // ---- elegir y quitar "hijo mayor" por EDAD de una lista head.liga ----
    private static final class PrevCurr { Nodo prev; Nodo curr; }

    private static PrevCurr pickAndDetachHijoMayor(Nodo head) {
        Nodo curr = head.getLiga();
        if (curr == null) return new PrevCurr();

        Nodo prevMax = null, max = curr, ant = null, p = curr;
        int edadMax = edadDeElemento(curr);
        while (p != null) {
            int e = edadDeElemento(p);
            if (e > edadMax) { edadMax = e; max = p; prevMax = ant; }
            ant = p; p = p.getLiga();
        }
        // Quitar 'max' de la lista
        if (prevMax == null) head.setLiga(max.getLiga());
        else prevMax.setLiga(max.getLiga());

        PrevCurr pc = new PrevCurr();
        pc.prev = prevMax;
        pc.curr = max;
        return pc;
    }

    private static int edadDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getEdad()
                : elemento.getEdad();
    }

    /** Asegura head para un elemento (si es persona la convierte en cabecera con head-copia). */
    private static Nodo ensureHeadDePersona(Nodo elemento) {
        if (elemento.getSw() == 1) return elemento.getLigaLista();
        Nodo head = new Nodo(elemento.getNombre(), elemento.getCedula(), elemento.getEdad());
        head.setSw(0);
        head.setLiga(null);
        head.setLigaLista(null);

        elemento.setSw(1);
        elemento.setLigaLista(head);
        return head;
    }

    /** Mezcla por CÉDULA ASC dos cadenas de elementos (reusa nodos). */
    private static Nodo mergeSortedByCedula(Nodo a, Nodo b) {
        if (a == null) return b;
        if (b == null) return a;
        Nodo dummy = new Nodo(), tail = dummy, i = a, j = b;
        while (i != null && j != null) {
            if (cedulaDeElemento(i) <= cedulaDeElemento(j)) {
                tail.setLiga(i); i = i.getLiga();
            } else {
                tail.setLiga(j); j = j.getLiga();
            }
            tail = tail.getLiga();
            tail.setLiga(null);
        }
        tail.setLiga(i != null ? i : j);
        return dummy.getLiga();
    }

    /** Cédula “visible” (cabecera -> head.cedula; persona -> propia). */
    private static int cedulaDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getCedula()
                : elemento.getCedula();
    }
}
