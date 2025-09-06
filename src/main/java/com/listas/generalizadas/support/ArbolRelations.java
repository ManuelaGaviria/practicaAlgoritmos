package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/** Consultas de relaciones familiares (padre, hijos, etc.). */
public final class ArbolRelations {
    private ArbolRelations() {}

    // ========= PADRE =========
    public static class ParentInfo {
        public enum Status { ROOT, FOUND, NOT_FOUND }
        public final Status status;
        /** Si status=FOUND, es el nodo persona (sw=0) del padre; si ROOT/NOT_FOUND, null */
        public final Nodo padre;

        public ParentInfo(Status status, Nodo padre) {
            this.status = status;
            this.padre = padre;
        }
    }

    /** Devuelve el padre del registro con 'cedula'. */
    public static ParentInfo padreDe(Nodo raiz, int cedula) {
        if (raiz == null) return new ParentInfo(ParentInfo.Status.NOT_FOUND, null);

        if (raiz.getCedula() == cedula) {
            return new ParentInfo(ParentInfo.Status.ROOT, null);
        }

        ChainCtx ctx = findInTree(raiz, cedula);
        if (ctx == null) return new ParentInfo(ParentInfo.Status.NOT_FOUND, null);

        // Cadena pertenece a cabecera de raíz (sin head)
        if (!ctx.usarHead && ctx.cabecera.getLigaLista() == null) {
            return new ParentInfo(ParentInfo.Status.FOUND, raiz);
        }
        // No-raíz: el padre es el head de la cabecera
        if (ctx.usarHead && ctx.cabecera.getLigaLista() != null) {
            return new ParentInfo(ParentInfo.Status.FOUND, ctx.cabecera.getLigaLista());
        }
        return new ParentInfo(ParentInfo.Status.NOT_FOUND, null);
    }

    // ========= HIJOS =========
    public static class PersonView {
        public String nombre;
        public int cedula;
        public int edad;
        public PersonView(String nombre, int cedula, int edad) {
            this.nombre = nombre; this.cedula = cedula; this.edad = edad;
        }
    }

    public static class ChildrenInfo {
        public enum Status { FOUND, NO_CHILDREN, NOT_FOUND }
        public final Status status;
        public final java.util.List<PersonView> hijos; // vacío si NO_CHILDREN
        public ChildrenInfo(Status status, java.util.List<PersonView> hijos) {
            this.status = status; this.hijos = hijos;
        }
    }

    /** Devuelve los hijos de la persona con 'cedula'.
     *  - FOUND con lista (orden por cédula ya preservado)
     *  - NO_CHILDREN si existe pero no tiene hijos
     *  - NOT_FOUND si no existe
     */
    public static ChildrenInfo hijosDe(Nodo raiz, int cedula) {
        if (raiz == null) return new ChildrenInfo(ChildrenInfo.Status.NOT_FOUND, null);

        // Caso especial: raíz (sus hijos cuelgan de cabecera sin head en raiz.liga)
        if (raiz.getCedula() == cedula) {
            Nodo start = rootChildrenStart(raiz);
            if (start == null) return new ChildrenInfo(ChildrenInfo.Status.NO_CHILDREN, java.util.List.of());
            return new ChildrenInfo(ChildrenInfo.Status.FOUND, collectChildren(start));
        }

        // Buscar el elemento dentro de alguna cadena de hijos
        ChainCtx ctx = findInTree(raiz, cedula);
        if (ctx == null) return new ChildrenInfo(ChildrenInfo.Status.NOT_FOUND, null);

        // Inicio de la lista de hijos del elemento (helper estricto)
        Nodo start = childrenStart(ctx.curr);
        if (start == null) return new ChildrenInfo(ChildrenInfo.Status.NO_CHILDREN, java.util.List.of());
        return new ChildrenInfo(ChildrenInfo.Status.FOUND, collectChildren(start));
    }

    // ========= Helpers internos (solo relaciones) =========

    // Contexto de dónde está el elemento dentro de una lista de hijos
    private static final class ChainCtx {
        Nodo cabecera;    // cabecera de la lista donde está 'curr'
        boolean usarHead; // false: cabecera.liga (raíz); true: cabecera.ligaLista.liga (no-raíz)
        Nodo curr;        // el elemento encontrado (persona o cabecera)
    }

    // Empieza desde la cabecera colgando de la raíz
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

        for (Nodo curr = start; curr != null; curr = curr.getLiga()) {
            int cedCurr = cedulaDeElemento(curr);
            if (cedCurr == cedula) {
                ChainCtx ctx = new ChainCtx();
                ctx.cabecera = cabecera;
                ctx.usarHead = usarHead;
                ctx.curr = curr;
                return ctx;
            }
            if (curr.getSw() == 1) {
                ChainCtx deep = findInChildren(curr, true, cedula);
                if (deep != null) return deep;
            }
        }
        return null;
    }

    // Hijos del elemento (o null).
    // Cabecera (sw=1): hijos en cabecera.ligaLista.liga (head.liga).
    // Persona (sw=0): no tiene hijos aquí; la raíz se maneja aparte.
    private static Nodo childrenStart(Nodo elemento) {
        if (elemento == null) return null;
        if (elemento.getSw() == 1) {
            Nodo head = elemento.getLigaLista();
            return (head != null) ? head.getLiga() : null;
        }
        return null; // persona normal: si gana hijos, pasa a cabecera
    }

    // Hijos de la raíz (cabecera sin head en raiz.liga)
    private static Nodo rootChildrenStart(Nodo raiz) {
        Nodo cab = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
        return (cab != null) ? cab.getLiga() : null;
    }

    // Extrae los datos de persona de un elemento (sirve si el hijo es cabecera o persona)
    private static PersonView toView(Nodo elemento) {
        if (elemento.getSw() == 1 && elemento.getLigaLista() != null) {
            Nodo head = elemento.getLigaLista();
            return new PersonView(head.getNombre(), head.getCedula(), head.getEdad());
        }
        return new PersonView(elemento.getNombre(), elemento.getCedula(), elemento.getEdad());
    }

    // Recorre la cadena de hijos y arma la lista (orden por cédula ya viene dado)
    private static java.util.List<PersonView> collectChildren(Nodo start) {
        java.util.ArrayList<PersonView> out = new java.util.ArrayList<>();
        for (Nodo c = start; c != null; c = c.getLiga()) {
            out.add(toView(c));
        }
        return out;
    }

    // Cédula “visible” (si es cabecera, la del head; si es persona, la suya)
    private static int cedulaDeElemento(Nodo elemento) {
        return (elemento.getSw() == 1 && elemento.getLigaLista() != null)
                ? elemento.getLigaLista().getCedula()
                : elemento.getCedula();
    }

    // ========= HERMANOS =========
    public static class SiblingsInfo {
        public enum Status { FOUND, NO_SIBLINGS, NOT_FOUND, ROOT }
        public final Status status;
        public final java.util.List<PersonView> hermanos; // vacío si NO_SIBLINGS/ROOT
        public SiblingsInfo(Status status, java.util.List<PersonView> hermanos) {
            this.status = status; this.hermanos = hermanos;
        }
    }

    /** Devuelve los hermanos del registro con 'cedula' (orden por cédula).
     *  - ROOT: si la cédula es la raíz (no tiene padre → no tiene hermanos)
     *  - FOUND: lista de hermanos
     *  - NO_SIBLINGS: existe pero es hijo único
     *  - NOT_FOUND: no existe en el árbol
     */
    public static SiblingsInfo hermanosDe(Nodo raiz, int cedula) {
        if (raiz == null) return new SiblingsInfo(SiblingsInfo.Status.NOT_FOUND, null);

        // Raíz: no tiene padre ⇒ no tiene hermanos
        if (raiz.getCedula() == cedula) {
            return new SiblingsInfo(SiblingsInfo.Status.ROOT, java.util.List.of());
        }

        // Ubicar el elemento en alguna cadena de hijos
        ChainCtx ctx = findInTree(raiz, cedula);
        if (ctx == null) return new SiblingsInfo(SiblingsInfo.Status.NOT_FOUND, null);

        // Determinar el inicio de la cadena de hijos del padre
        Nodo start;
        if (!ctx.usarHead && ctx.cabecera.getLigaLista() == null) {
            // Cabecera SIN head (caso raíz): hermanos están en cabecera.liga
            start = ctx.cabecera.getLiga();
        } else if (ctx.usarHead && ctx.cabecera.getLigaLista() != null) {
            // Cabecera CON head (no-raíz): hermanos están en head.liga
            start = ctx.cabecera.getLigaLista().getLiga();
        } else {
            // Caso límite (no debería ocurrir en este modelo)
            start = null;
        }

        java.util.ArrayList<PersonView> out = new java.util.ArrayList<>();
        for (Nodo n = start; n != null; n = n.getLiga()) {
            if (cedulaDeElemento(n) != cedula) {
                out.add(toView(n)); // mantiene el orden por cédula existente en la cadena
            }
        }

        if (out.isEmpty()) {
            return new SiblingsInfo(SiblingsInfo.Status.NO_SIBLINGS, java.util.List.of());
        }
        return new SiblingsInfo(SiblingsInfo.Status.FOUND, out);
    }

    // ========= ANCESTROS =========
    public static class AncestorsInfo {
        public enum Status { FOUND, ROOT, NOT_FOUND }
        public final Status status;
        /** Orden: padre -> abuelo -> ... -> raíz */
        public final java.util.List<PersonView> ancestros;
        public AncestorsInfo(Status status, java.util.List<PersonView> ancestros) {
            this.status = status; this.ancestros = ancestros;
        }
    }

    /** Devuelve todos los ancestros del nodo con 'cedula',
     *  en orden: padre -> abuelo -> ... -> raíz.
     */
    public static AncestorsInfo ancestrosDe(Nodo raiz, int cedula) {
        if (raiz == null) return new AncestorsInfo(AncestorsInfo.Status.NOT_FOUND, null);

        // Si es la raíz, no tiene ancestros
        if (raiz.getCedula() == cedula) {
            return new AncestorsInfo(AncestorsInfo.Status.ROOT, java.util.List.of());
        }

        java.util.ArrayList<PersonView> lista = new java.util.ArrayList<>();
        int actual = cedula;

        while (true) {
            ParentInfo pi = padreDe(raiz, actual); // usamos la consulta ya implementada
            if (pi.status == ParentInfo.Status.NOT_FOUND) {
                return new AncestorsInfo(AncestorsInfo.Status.NOT_FOUND, null);
            }
            if (pi.status == ParentInfo.Status.ROOT) {
                // ya llegamos a la raíz (el último padre agregado fue la raíz)
                return new AncestorsInfo(AncestorsInfo.Status.FOUND, lista);
            }
            // FOUND: agregar al padre y continuar subiendo
            lista.add(new PersonView(pi.padre.getNombre(), pi.padre.getCedula(), pi.padre.getEdad()));
            actual = pi.padre.getCedula();
        }
    }

    // ========= DESCENDIENTES =========
    public static class DescendantView extends PersonView {
        public int nivel;             // 1 = hijo directo, 2 = nieto, ...
        public Integer padreCedula;   // cédula del padre inmediato en el recorrido
        public String  padreNombre;
        public DescendantView(String nombre, int cedula, int edad, int nivel,
                              Integer padreCedula, String padreNombre) {
            super(nombre, cedula, edad);
            this.nivel = nivel;
            this.padreCedula = padreCedula;
            this.padreNombre = padreNombre;
        }
    }

    public static class DescendantsInfo {
        public enum Status { FOUND, NO_DESCENDANTS, NOT_FOUND }
        public final Status status;
        public final java.util.List<DescendantView> descendientes;
        public DescendantsInfo(Status status, java.util.List<DescendantView> descendientes) {
            this.status = status; this.descendientes = descendientes;
        }
    }

    /** Devuelve todos los descendientes del nodo con 'cedula' (preorden por niveles).
     *  Nivel 1 = hijos directos; nivel 2 = nietos; etc.
     */
    public static DescendantsInfo descendientesDe(Nodo raiz, int cedula) {
        if (raiz == null) return new DescendantsInfo(DescendantsInfo.Status.NOT_FOUND, null);

        Nodo start;
        PersonView parentPV;

        if (raiz.getCedula() == cedula) {
            Nodo cab = rootChildrenStart(raiz);     // hijos de la raíz
            start = cab;
            parentPV = new PersonView(raiz.getNombre(), raiz.getCedula(), raiz.getEdad());
        } else {
            ChainCtx ctx = findInTree(raiz, cedula);
            if (ctx == null) return new DescendantsInfo(DescendantsInfo.Status.NOT_FOUND, null);
            start = childrenStart(ctx.curr);        // hijos del nodo encontrado
            if (start == null) return new DescendantsInfo(DescendantsInfo.Status.NO_DESCENDANTS, java.util.List.of());
            PersonView me = toView(ctx.curr);
            parentPV = new PersonView(me.nombre, me.cedula, me.edad);
        }

        if (start == null) return new DescendantsInfo(DescendantsInfo.Status.NO_DESCENDANTS, java.util.List.of());

        java.util.ArrayList<DescendantView> out = new java.util.ArrayList<>();
        collectDescendants(start, 1, out, parentPV);
        return new DescendantsInfo(DescendantsInfo.Status.FOUND, out);
    }

    // DFS por niveles: preorden (cada hijo, luego los hijos de ese hijo)
    private static void collectDescendants(Nodo start, int nivel,
                                           java.util.List<DescendantView> out,
                                           PersonView parentPV) {
        for (Nodo n = start; n != null; n = n.getLiga()) {
            PersonView pv = toView(n);
            out.add(new DescendantView(pv.nombre, pv.cedula, pv.edad, nivel,
                    parentPV.cedula, parentPV.nombre));
            Nodo hijos = childrenStart(n);
            if (hijos != null) {
                collectDescendants(hijos, nivel + 1, out, pv);
            }
        }
    }

    public static class PersonWithParentView extends PersonView {
        public Integer padreCedula;   // null si es la raíz
        public String  padreNombre;   // null si es la raíz
        public PersonWithParentView(String nombre, int cedula, int edad,
                                    Integer padreCedula, String padreNombre) {
            super(nombre, cedula, edad);
            this.padreCedula = padreCedula;
            this.padreNombre = padreNombre;
        }
    }

    // ===== Listar todas las personas del árbol =====
    public static List<PersonView> listarPersonas(Nodo raiz) {
        if (raiz == null) return List.of();

        // Usamos un mapa para evitar duplicados por cédula (por si aparecen cabeceras)
        LinkedHashMap<Integer, PersonView> acc = new LinkedHashMap<>();
        dfsRecolectar(raiz, raiz, acc);

        // Orden: nombre asc (case-insensitive), y cédula asc como desempate
        ArrayList<PersonView> out = new ArrayList<>(acc.values());
        out.sort(Comparator
                .comparing((PersonView p) -> p.nombre == null ? "" : p.nombre.toLowerCase())
                .thenComparingInt(p -> p.cedula));
        return out;
    }

    // DFS que agrega cada elemento como PersonView y desciende a sus hijos
    private static void dfsRecolectar(Nodo raiz, Nodo elem, java.util.Map<Integer, PersonView> acc) {
        PersonView pv = toView(elem);
        acc.put(pv.cedula, pv);

        Nodo hijos = (elem == raiz) ? rootChildrenStart(raiz) : childrenStart(elem);
        for (Nodo c = hijos; c != null; c = c.getLiga()) {
            dfsRecolectar(raiz, c, acc);
        }
    }

    // Listar personas incluyendo cédula del padre
    public static java.util.List<PersonWithParentView> listarPersonasConPadre(Nodo raiz) {
        if (raiz == null) return java.util.List.of();

        java.util.LinkedHashMap<Integer, PersonWithParentView> acc = new java.util.LinkedHashMap<>();

        // raíz (sin padre)
        PersonView rootPV = toView(raiz);
        acc.put(rootPV.cedula, new PersonWithParentView(
                rootPV.nombre, rootPV.cedula, rootPV.edad, null, null
        ));

        // hijos de la raíz
        Nodo hijosRaiz = rootChildrenStart(raiz);
        for (Nodo c = hijosRaiz; c != null; c = c.getLiga()) {
            recolectarConPadre(raiz, c, rootPV, acc);
        }

        // Orden: nombre asc (case-insensitive), luego cédula
        java.util.ArrayList<PersonWithParentView> out = new java.util.ArrayList<>(acc.values());
        out.sort(java.util.Comparator
                .comparing((PersonWithParentView p) -> p.nombre == null ? "" : p.nombre.toLowerCase())
                .thenComparingInt(p -> p.cedula));
        return out;
    }

    // DFS que agrega (persona, padre) y baja a hijos
    private static void recolectarConPadre(Nodo raiz, Nodo elem, PersonView parentPV,
                                           java.util.Map<Integer, PersonWithParentView> acc) {
        PersonView pv = toView(elem);
        acc.put(pv.cedula, new PersonWithParentView(
                pv.nombre, pv.cedula, pv.edad, parentPV.cedula, parentPV.nombre
        ));

        Nodo hijos = childrenStart(elem); // estricta: cabecera -> head.liga ; persona -> null
        for (Nodo c = hijos; c != null; c = c.getLiga()) {
            recolectarConPadre(raiz, c, pv, acc);
        }
    }


}
