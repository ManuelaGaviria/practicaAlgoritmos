package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;

/** Lógica de actualización (cambiar nombre/cedula/edad) y sus helpers. */
public final class ArbolUpdate {
    private ArbolUpdate() {}

    // Resultado público para el controller/servicio
    public enum UpdateResult { OK, NOT_FOUND, DUPLICATE_CEDULA, NO_CHANGES }

    /** Actualiza un registro identificado por 'cedulaActual'.
     *  - Si cambia la cédula, reubica el elemento en su lista de hermanos (orden por CÉDULA).
     *  - Valida cédula duplicada.
     */
    public static UpdateResult actualizar(Nodo raiz,
                                          int cedulaActual,
                                          String nuevoNombre,
                                          Integer nuevaCedula,
                                          Integer nuevaEdad) {
        if (raiz == null) return UpdateResult.NOT_FOUND;

        boolean hayCambios = (nuevoNombre != null) || (nuevaCedula != null) || (nuevaEdad != null);
        if (!hayCambios) return UpdateResult.NO_CHANGES;

        // 1) ¿Es la raíz?
        if (raiz.getCedula() == cedulaActual) {
            // Validar duplicado si cambia la cédula
            if (nuevaCedula != null && !nuevaCedula.equals(raiz.getCedula())) {
                Nodo existe = ArbolOps.buscarPersona(raiz, nuevaCedula);
                if (existe != null) return UpdateResult.DUPLICATE_CEDULA;
            }
            if (nuevoNombre != null) raiz.setNombre(nuevoNombre);
            if (nuevaEdad   != null) raiz.setEdad(nuevaEdad);
            if (nuevaCedula != null) raiz.setCedula(nuevaCedula);
            return UpdateResult.OK;
        }

        // 2) Buscar el elemento dentro de la lista de algún padre (con contexto)
        ChainCtx ctx = findInTree(raiz, cedulaActual);
        if (ctx == null) return UpdateResult.NOT_FOUND;

        // Nodo "persona" subyacente (si ctx.curr es cabecera, su head; si es persona, él mismo)
        Nodo persona = personaNode(ctx.curr);

        // Validar duplicado si cambia cédula
        if (nuevaCedula != null && !nuevaCedula.equals(persona.getCedula())) {
            Nodo existe = ArbolOps.buscarPersona(raiz, nuevaCedula);
            if (existe != null && existe != persona) {
                return UpdateResult.DUPLICATE_CEDULA;
            }
        }

        // Aplicar nombre/edad (no afectan el orden)
        if (nuevoNombre != null) persona.setNombre(nuevoNombre);
        if (nuevaEdad   != null) persona.setEdad(nuevaEdad);

        // Si cambia cédula, hay que reordenar en la misma cadena de hermanos
        if (nuevaCedula != null && !nuevaCedula.equals(persona.getCedula())) {
            // 1) aplicar cambio en el "persona" (head o persona)
            persona.setCedula(nuevaCedula);

            // (opcional pero recomendable) mantener la cabecera en sync si 'curr' es cabecera
            if (ctx.curr.getSw() == 1) {
                ctx.curr.setCedula(nuevaCedula);
            }

            // 2) sacar el elemento de su lista actual
            unlinkFromChain(ctx);
            ctx.curr.setLiga(null);

            // 3) reinsertar ordenado por CÉDULA en la MISMA lista
            ArbolOps.insertarOrdenadoPorCedula(ctx.curr, ctx.cabecera, ctx.usarHead);
        }

        return UpdateResult.OK;
    }

    // ================== Helpers internos SOLO para actualizar ==================

    // Contexto de búsqueda dentro de una lista de hijos
    private static final class ChainCtx {
        Nodo cabecera;    // cabecera de la lista donde está 'curr'
        boolean usarHead; // false: cabecera.liga (raíz), true: cabecera.ligaLista.liga (no-raíz)
        Nodo prev;        // anterior a 'curr' en esa lista
        Nodo curr;        // el elemento (persona o cabecera) a actualizar
    }

    // Arranca desde la cabecera de la raíz
    private static ChainCtx findInTree(Nodo raiz, int cedula) {
        Nodo cab = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
        if (cab == null) return null;
        return findInChildren(cab, false, cedula);
    }

    // Busca recursivamente dentro de los hijos de una cabecera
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
            // si 'curr' es cabecera (padre), descender
            if (curr.getSw() == 1) {
                ChainCtx deep = findInChildren(curr, true, cedula);
                if (deep != null) return deep;
            }
            prev = curr;
            curr = curr.getLiga();
        }
        return null;
    }

    // Rompe el enlace 'curr' desde la cadena de hijos
    private static void unlinkFromChain(ChainCtx ctx) {
        Nodo anchor = ctx.usarHead ? ctx.cabecera.getLigaLista() : ctx.cabecera;
        if (ctx.prev == null) {
            anchor.setLiga(ctx.curr.getLiga());
        } else {
            ctx.prev.setLiga(ctx.curr.getLiga());
        }
    }

    // Nodo "persona" visible de un elemento (cabecera->head, persona->él mismo)
    private static Nodo personaNode(Nodo elemento) {
        if (elemento.getSw() == 1 && elemento.getLigaLista() != null) return elemento.getLigaLista();
        return elemento;
    }

    // Cédula “visible” (head.cedula si es cabecera, propia si es persona)
    private static int cedulaDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getCedula()
                : elemento.getCedula();
    }
}
