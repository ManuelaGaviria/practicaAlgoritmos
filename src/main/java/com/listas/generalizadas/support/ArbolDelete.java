package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;

/** Lógica de eliminación (por cédula) y todos sus helpers, aislados del servicio. */
public final class ArbolDelete {
    private ArbolDelete() {}

    // ===== Resultado de eliminar (posible nueva raíz) =====
    public static final class DeleteResult {
        public final boolean ok;
        public final Nodo nuevaRaiz;
        public DeleteResult(boolean ok, Nodo nuevaRaiz) {
            this.ok = ok; this.nuevaRaiz = nuevaRaiz;
        }
    }

    /** Elimina la persona con 'cedula'. Si elimina la raíz, puede devolver nueva raíz (o null). */
    public static DeleteResult eliminar(Nodo raiz, int cedula) {
        if (raiz == null) return new DeleteResult(false, null);

        // 1) Caso especial: eliminar la raíz
        if (raiz.getCedula() == cedula) {
            boolean ok = eliminarRaizInPlace(raiz);
            // Si no tenía hijos, la raíz pasa a null
            return new DeleteResult(ok, raiz.getNombre() == null ? null : raiz);
        }

        // 2) Buscar en el árbol el elemento dentro de la lista de algún padre
        ChainCtx ctx = findInTree(raiz, cedula);
        if (ctx == null) return new DeleteResult(false, raiz); // no existe

        // ¿El elemento a borrar es padre?
        boolean esPadre = tieneHijos(ctx.curr);

        if (!esPadre) {
            // Eliminar directo de la cadena de hijos del padre
            unlinkFromChain(ctx);
            return new DeleteResult(true, raiz);
        }

        // 3) Es padre: reemplazar por su hijo de mayor edad
        //    a) Tomar su lista de hijos
        Nodo headHijos = headDePadre(ctx.curr); // persona "head" que contiene .liga = hijos
        if (headHijos == null) {
            // por seguridad; si no tiene head, tratar como sin hijos
            unlinkFromChain(ctx);
            return new DeleteResult(true, raiz);
        }

        //    b) Encontrar y extraer el hijo de mayor edad
        PrevCurr hijoMayor = pickAndDetachHijoMayor(headHijos); // quita el mayor de headHijos.liga
        Nodo mayor = hijoMayor.curr;             // nodo elemento (puede ser sw=0 o sw=1)
        Nodo restoHijos = headHijos.getLiga();   // lo que quedó luego de extraer al mayor

        //    c) El mayor adopta al resto, manteniendo orden por CÉDULA
        Nodo headMayor = ensureHeadDePersona(mayor);
        headMayor.setLiga( mergeSortedByCedula(headMayor.getLiga(), restoHijos) );

        //    d) Enlazar el "mayor" en el lugar del padre eliminado, manteniendo los hermanos externos
        Nodo next = ctx.curr.getLiga(); // siguiente hermano en la lista del padre superior
        if (ctx.prev == null) {
            anchor(ctx).setLiga(mayor); // el mayor ocupa la primera posición
        } else {
            ctx.prev.setLiga(mayor);
        }
        mayor.setLiga(next);

        //    e) El nodo padre eliminado queda desconectado (GC)
        return new DeleteResult(true, raiz);
    }

    // ========================= CASO ESPECIAL: RAÍZ =========================

    /** Elimina la raíz "in-place".
     *  - Si no tiene hijos: vacía la raíz (señalamos nombre=null para que el caller la reemplace por null).
     *  - Si tiene hijos: promueve su hijo de mayor edad, copiando sus datos a la raíz existente.
     */
    private static boolean eliminarRaizInPlace(Nodo raiz) {
        Nodo cabeceraRaiz = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
        Nodo listaHijos = (cabeceraRaiz != null) ? cabeceraRaiz.getLiga() : null;

        if (listaHijos == null) {
            // sin hijos → árbol vacío
            raiz.setNombre(null);  // marca para que el caller cambie a null la referencia
            raiz.setLiga(null);
            raiz.setLigaLista(null);
            return true;
        }

        // Elegir y extraer el hijo de mayor edad
        PrevCurr hijoMayor = pickAndDetachHijoMayorEnCadena(cabeceraRaiz); // actúa sobre cabeceraRaiz.liga
        Nodo mayor = hijoMayor.curr;

        // Datos del hijo mayor (si es cabecera, sus datos están en .ligaLista)
        PersonaData pm = personaData(mayor);

        // Nietos del mayor (si era padre)
        Nodo headMayor = headDePadre(mayor); // puede ser null si no tenía hijos
        Nodo nietosMayor = (headMayor != null) ? headMayor.getLiga() : null;

        // Promover datos del mayor a la raíz (la raíz siempre es sw=0)
        raiz.setNombre(pm.nombre);
        raiz.setCedula(pm.cedula);
        raiz.setEdad(pm.edad);

        // Fusionar: hijos que quedaron + nietos del mayor → hijos de la nueva raíz
        cabeceraRaiz.setLiga( mergeSortedByCedula(cabeceraRaiz.getLiga(), nietosMayor) );
        return true;
    }

    // ========================= HELPERS ESTRUCTURA =========================

    // Contexto de búsqueda: dónde está el elemento dentro de una lista de hijos
    private static final class ChainCtx {
        Nodo cabecera;    // cabecera de la lista de hijos donde está 'curr'
        boolean usarHead; // false: hijos en cabecera.liga (raíz); true: hijos en cabecera.ligaLista.liga
        Nodo prev;        // anterior del 'curr' en esa lista (puede ser null)
        Nodo curr;        // el elemento a eliminar/reemplazar (puede ser sw=0 o sw=1)
    }

    // Empieza la búsqueda desde la cabecera de la raíz
    private static ChainCtx findInTree(Nodo raiz, int cedula) {
        Nodo cab = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
        if (cab == null) return null;
        return findInChildren(cab, false, cedula);
    }

    // Busca recursivamente dentro de la lista de una cabecera
    private static ChainCtx findInChildren(Nodo cabecera, boolean usarHead, int cedula) {
        Nodo start = usarHead
                ? (cabecera.getLigaLista() == null ? null : cabecera.getLigaLista().getLiga())
                : cabecera.getLiga();

        Nodo prev = null, curr = start;
        while (curr != null) {
            int cedCurr = cedulaDeElemento(curr);
            if (cedCurr == cedula) {
                ChainCtx ctx = new ChainCtx();
                ctx.cabecera = cabecera;
                ctx.usarHead = usarHead;
                ctx.prev = prev;
                ctx.curr = curr;
                return ctx;
            }
            // Si 'curr' es cabecera (padre), buscar dentro de sus hijos
            if (curr.getSw() == 1) {
                ChainCtx deep = findInChildren(curr, true, cedula);
                if (deep != null) return deep;
            }
            prev = curr;
            curr = curr.getLiga();
        }
        return null;
    }

    // ¿Tiene hijos el elemento (persona o cabecera)?
    private static boolean tieneHijos(Nodo elemento) {
        if (elemento == null) return false;
        if (elemento.getSw() == 1) {
            Nodo head = elemento.getLigaLista();
            return head != null && head.getLiga() != null;
        }
        // sw=0: soportar caso "persona con cabecera en liga"
        return elemento.getLiga() != null && elemento.getLiga().getSw() == 1
                && elemento.getLiga().getLiga() != null;
    }

    // Devuelve el "head" de los hijos si el elemento es padre (null si no lo es)
    private static Nodo headDePadre(Nodo elemento) {
        if (elemento == null) return null;
        if (elemento.getSw() == 1) {
            return elemento.getLigaLista(); // head con .liga = hijos
        }
        if (elemento.getLiga() != null && elemento.getLiga().getSw() == 1) {
            // persona con cabecera colgando en liga
            return elemento.getLiga().getLigaLista();
        }
        return null;
    }

    // Quiebra el enlace 'curr' desde su lista de hijos
    private static void unlinkFromChain(ChainCtx ctx) {
        Nodo anc = anchor(ctx);
        if (ctx.prev == null) {
            anc.setLiga(ctx.curr.getLiga());
        } else {
            ctx.prev.setLiga(ctx.curr.getLiga());
        }
    }

    // "Anchor" es el nodo cuyo .liga apunta al primer hijo de esa lista
    private static Nodo anchor(ChainCtx ctx) {
        return ctx.usarHead ? ctx.cabecera.getLigaLista() : ctx.cabecera;
    }

    // ============ Elegir y quitar "hijo mayor" (por EDAD) ============

    // Para listas de hijos que cuelgan de un head conocido
    private static final class PrevCurr { Nodo prev; Nodo curr; }

    private static PrevCurr pickAndDetachHijoMayor(Nodo head) {
        Nodo prev = null, curr = head.getLiga();
        if (curr == null) return new PrevCurr(); // vacío

        Nodo prevMax = null, max = curr;
        int edadMax = edadDeElemento(curr);
        Nodo p = curr, ant = null;
        while (p != null) {
            int e = edadDeElemento(p);
            if (e > edadMax) {
                edadMax = e; max = p; prevMax = ant;
            }
            ant = p;
            p = p.getLiga();
        }

        // Desenlazar 'max' de la lista
        if (prevMax == null) {
            head.setLiga(max.getLiga());
        } else {
            prevMax.setLiga(max.getLiga());
        }

        PrevCurr pc = new PrevCurr();
        pc.prev = prevMax;
        pc.curr = max;
        return pc;
    }

    // Variante para cabecera de la raíz (sin head): actúa sobre cabecera.liga
    private static PrevCurr pickAndDetachHijoMayorEnCadena(Nodo cabecera) {
        Nodo fakeHead = new Nodo(); // head temporal para reutilizar lógica
        fakeHead.setLiga(cabecera.getLiga());
        PrevCurr pc = pickAndDetachHijoMayor(fakeHead);
        cabecera.setLiga(fakeHead.getLiga()); // actualizar inicio real
        return pc;
    }

    // ============ Utilidades de persona/elemento ============

    private static final class PersonaData { String nombre; int cedula; int edad; }

    private static PersonaData personaData(Nodo elemento) {
        PersonaData d = new PersonaData();
        if (elemento.getSw() == 1 && elemento.getLigaLista() != null) {
            Nodo head = elemento.getLigaLista();
            d.nombre = head.getNombre(); d.cedula = head.getCedula(); d.edad = head.getEdad();
        } else {
            d.nombre = elemento.getNombre(); d.cedula = elemento.getCedula(); d.edad = elemento.getEdad();
        }
        return d;
    }

    private static int cedulaDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getCedula()
                : elemento.getCedula();
    }

    private static int edadDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getEdad()
                : elemento.getEdad();
    }

    // Asegura que 'elemento' tenga head (si es cabecera ya lo tiene; si es persona lo convierte)
    private static Nodo ensureHeadDePersona(Nodo elemento) {
        if (elemento.getSw() == 1) {
            return elemento.getLigaLista();
        }
        // convertir persona sw=0 a cabecera con head-copia
        Nodo head = new Nodo(elemento.getNombre(), elemento.getCedula(), elemento.getEdad());
        head.setSw(0);
        head.setLiga(null);
        head.setLigaLista(null);

        elemento.setSw(1);
        elemento.setLigaLista(head);
        return head;
    }

    // Mezcla dos cadenas de elementos (cada nodo puede ser sw=0 o sw=1) por CÉDULA ASC.
    // Devuelve el nuevo primero. Reusa los mismos nodos (sin clonar).
    private static Nodo mergeSortedByCedula(Nodo a, Nodo b) {
        if (a == null) return b;
        if (b == null) return a;

        Nodo dummy = new Nodo();
        Nodo tail = dummy;

        Nodo i = a, j = b;
        while (i != null && j != null) {
            if (cedulaDeElemento(i) <= cedulaDeElemento(j)) {
                tail.setLiga(i);
                i = i.getLiga();
            } else {
                tail.setLiga(j);
                j = j.getLiga();
            }
            tail = tail.getLiga();
            tail.setLiga(null); // limpiar para evitar colas viejas
        }
        tail.setLiga(i != null ? i : j);
        return dummy.getLiga();
    }
}