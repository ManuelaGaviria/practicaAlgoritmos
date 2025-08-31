package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;

/** Operaciones auxiliares para la estructura de listas generalizadas (N-ario). */
public final class ArbolOps {
    private ArbolOps() {}

    /** Devuelve el nodo persona (sw=0) con esa cédula, recorriendo estructura tipo lista generalizada. */
    public static Nodo buscarPersona(Nodo r, int ced) {
        if (r == null) return null;
        if (r.getSw() == 0) {
            if (r.getCedula() == ced) return r;

            // Si este nodo persona tiene cabecera de hijos colgando en liga (sw=1), bajamos por ahí
            if (r.getLiga() != null && r.getLiga().getSw() == 1) {
                Nodo found = buscarPersona(r.getLiga(), ced); // el recursivo sabe tratar cabeceras
                if (found != null) return found;
            }
            // No seguimos por liga como "hermano" aquí; los hermanos los recorre la cabecera
            return null;
        } else {
            // r es una cabecera de lista (sw=1)
            // Caso 1: cabecera con "head" (padre no-raíz)
            if (r.getLigaLista() != null) {
                Nodo head = r.getLigaLista(); // persona-copia del padre
                if (head.getCedula() == ced) return head;
                // Buscar en los hijos (desde head.liga)
                for (Nodo c = head.getLiga(); c != null; c = c.getLiga()) {
                    Nodo found = buscarPersona(c, ced);
                    if (found != null) return found;
                }
            } else {
                // Caso 2: cabecera sin head (raíz): hijos cuelgan desde cabecera.liga
                for (Nodo c = r.getLiga(); c != null; c = c.getLiga()) {
                    Nodo found = buscarPersona(c, ced);
                    if (found != null) return found;
                }
            }
            // Y luego los "siguientes" al mismo nivel (si esta cabecera es un elemento de otra lista)
            return buscarPersona(r.getLiga(), ced);
        }
    }

    /** ¿Existe ya la cédula en alguna persona del árbol? */
    public static boolean existeCedula(Nodo raiz, int ced) {
        return buscarPersona(raiz, ced) != null;
    }

    /** Asegura y devuelve la cabecera de hijos del padrePersona.
     *  - Si padre es la raíz: crea/usa cabecera SIN head (solo hijos en cabecera.liga).
     *  - Si padre NO es raíz y aún no tiene cabecera: crea cabecera CON head (copia del padre).
     *  - Si ya existía cabecera, la devuelve tal cual.
     */
    public static Nodo asegurarCabeceraHijos(Nodo padrePersona, Nodo raiz) {
        if (padrePersona == raiz) {
            // Cabecera sin head colgando de raiz.liga
            if (padrePersona.getLiga() != null && padrePersona.getLiga().getSw() == 1) {
                return padrePersona.getLiga();
            }
            Nodo cab = new Nodo();
            cab.setSw(1);
            cab.setLiga(null);       // aquí irá la cadena de hijos
            cab.setLigaLista(null);  // sin head
            padrePersona.setLiga(cab);
            return cab;
        }

        // No es raíz: ¿ya está "cabecearizado"? (alguien lo convirtió antes)
        Nodo cabeceraExistente = localizarCabeceraDe(raiz, padrePersona.getCedula());
        if (cabeceraExistente != null) return cabeceraExistente;

        // Convertir padre a cabecera CON head (copia del padre)
        Nodo head = new Nodo(padrePersona.getNombre(), padrePersona.getCedula(), padrePersona.getEdad());
        head.setSw(0);
        head.setLiga(null);      // aquí colgarán los hijos
        head.setLigaLista(null);

        padrePersona.setSw(1);           // el nodo "padre" pasa a ser cabecera
        padrePersona.setLigaLista(head); // guardamos el head
        // OJO: padrePersona.liga se podrá usar más adelante si esta cabecera es elemento de otra lista
        return padrePersona;
    }

    /** Busca la cabecera que “posee” a la persona con esa cédula (solo para no-raíz). */
    public static Nodo localizarCabeceraDe(Nodo raiz, int cedula) {
        return localizarCabeceraRec(raiz, cedula);
    }

    private static Nodo localizarCabeceraRec(Nodo r, int cedula) {
        if (r == null) return null;
        if (r.getSw() == 1) {
            if (r.getLigaLista() != null && r.getLigaLista().getCedula() == cedula) return r; // encontrada
            // Buscar en hijos
            if (r.getLigaLista() != null) {
                Nodo head = r.getLigaLista();
                for (Nodo c = head.getLiga(); c != null; c = c.getLiga()) {
                    Nodo found = localizarCabeceraRec(c, cedula);
                    if (found != null) return found;
                }
            } else {
                // cabecera sin head (caso raíz): buscar en su cadena de hijos
                for (Nodo c = r.getLiga(); c != null; c = c.getLiga()) {
                    Nodo found = localizarCabeceraRec(c, cedula);
                    if (found != null) return found;
                }
            }
            return localizarCabeceraRec(r.getLiga(), cedula);
        } else {
            // Persona: si tiene cabecera de hijos colgando en liga, entrar
            if (r.getLiga() != null && r.getLiga().getSw() == 1) {
                Nodo found = localizarCabeceraRec(r.getLiga(), cedula);
                if (found != null) return found;
            }
            return null;
        }
    }

    /** Inserta 'nuevo' en orden por CÉDULA en la lista de hijos de la cabecera.
     *  usarHead=false  => (raíz) hijos cuelgan en cabecera.liga
     *  usarHead=true   => (no-raíz) hijos cuelgan en cabecera.ligaLista.liga
     */
    public static void insertarOrdenadoPorCedula(Nodo nuevo, Nodo cabecera, boolean usarHead) {
        // "parent" es el nodo cuyo .liga apunta al primer hijo de la lista
        // - raíz: parent = cabecera
        // - no-raíz: parent = head (cabecera.ligaLista)
        Nodo parent = usarHead ? cabecera.getLigaLista() : cabecera;

        Nodo first = parent.getLiga();
        // Insertar al inicio si la lista está vacía o si su cédula es menor/igual a la del primero
        if (first == null || nuevo.getCedula() <= first.getCedula()) {
            nuevo.setLiga(first);
            parent.setLiga(nuevo);
            return;
        }

        // Recorrer hasta encontrar posición (cédula ASC)
        Nodo ant = first;
        Nodo act = first.getLiga();
        while (act != null && act.getCedula() < nuevo.getCedula()) {
            ant = act;
            act = act.getLiga();
        }
        ant.setLiga(nuevo);
        nuevo.setLiga(act);
    }

    // (Opcional) Si alguna vez quieres volver al orden por edad:
    public static void insertarOrdenadoPorEdadEnCadena(Nodo nuevo, Nodo cabecera, boolean usarHead) {
        if (!usarHead) {
            if (cabecera.getLiga() == null || nuevo.getEdad() <= cabecera.getLiga().getEdad()) {
                nuevo.setLiga(cabecera.getLiga());
                cabecera.setLiga(nuevo);
                return;
            }
            Nodo ant = cabecera.getLiga();
            Nodo act = ant.getLiga();
            while (act != null && act.getEdad() < nuevo.getEdad()) {
                ant = act;
                act = act.getLiga();
            }
            ant.setLiga(nuevo);
            nuevo.setLiga(act);
        } else {
            Nodo head = cabecera.getLigaLista();
            if (head.getLiga() == null || nuevo.getEdad() <= head.getLiga().getEdad()) {
                nuevo.setLiga(head.getLiga());
                head.setLiga(nuevo);
                return;
            }
            Nodo ant = head.getLiga();
            Nodo act = ant.getLiga();
            while (act != null && act.getEdad() < nuevo.getEdad()) {
                ant = act;
                act = act.getLiga();
            }
            ant.setLiga(nuevo);
            nuevo.setLiga(act);
        }
    }
}
