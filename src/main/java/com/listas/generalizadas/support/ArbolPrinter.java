package com.listas.generalizadas.support;

import com.listas.generalizadas.model.Nodo;

/** Rutinas de impresión del árbol (String plano identado). */
public final class ArbolPrinter {
    private ArbolPrinter() {}

    public static String imprimir(Nodo raiz) {
        StringBuilder sb = new StringBuilder();
        imprimirRec(raiz, 0, sb);
        return sb.toString();
    }

    private static void imprimirRec(Nodo r, int nivel, StringBuilder sb) {
        if (r == null) return;

        if (r.getSw() == 0) {
            // Persona
            sb.append("  ".repeat(nivel))
                    .append("- ").append(r.getNombre())
                    .append(" [ced=").append(r.getCedula())
                    .append(", edad=").append(r.getEdad()).append("]\n");

            // Si esta persona tiene cabecera de hijos colgando en liga, imprimir hijos
            if (r.getLiga() != null && r.getLiga().getSw() == 1) {
                imprimirHijosDesdeCabecera(r.getLiga(), nivel + 1, sb);
            }
            return;
        }

        // r es cabecera (sw=1)
        imprimirHijosDesdeCabecera(r, nivel, sb);

        // continuar con lo que esté a la derecha de esta cabecera (si forma parte de otra lista)
        imprimirRec(r.getLiga(), nivel, sb);
    }

    private static void imprimirHijosDesdeCabecera(Nodo cabecera, int nivel, StringBuilder sb) {
        if (cabecera.getLigaLista() != null) {
            // Cabecera con head (no-raíz)
            Nodo head = cabecera.getLigaLista();
            sb.append("  ".repeat(nivel))
                    .append("- ").append(head.getNombre())
                    .append(" [ced=").append(head.getCedula())
                    .append(", edad=").append(head.getEdad()).append("]\n");

            // Hijos desde head.liga
            for (Nodo c = head.getLiga(); c != null; c = c.getLiga()) {
                imprimirRec(c, nivel + 1, sb);
            }
        } else {
            // Cabecera sin head (caso raíz): hijos cuelgan en cabecera.liga
            for (Nodo c = cabecera.getLiga(); c != null; c = c.getLiga()) {
                imprimirRec(c, nivel, sb); // nivel ya es el de “debajo de la raíz”
            }
        }
    }
}
