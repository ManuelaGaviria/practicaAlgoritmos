package com.listas.generalizadas.support;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.listas.generalizadas.model.Nodo;

import java.util.ArrayList;
import java.util.List;

/** Exporta el árbol (listas generalizadas) a un JSON jerárquico. */
public final class ArbolJson {
    private ArbolJson() {}

    /** Nodo DTO para serializar. */
    public static final class TreeDTO {
        public String nombre;
        public int cedula;
        public int edad;
        public List<TreeDTO> hijos = new ArrayList<>();

        public TreeDTO() {}
        public TreeDTO(String nombre, int cedula, int edad) {
            this.nombre = nombre;
            this.cedula = cedula;
            this.edad = edad;
        }

    }

    /** Convierte la estructura interna a DTO. Devuelve null si el árbol está vacío. */
    public static TreeDTO toJson(Nodo raiz) {
        if (raiz == null) return null;

        // La raíz siempre es persona (sw=0)
        TreeDTO root = new TreeDTO(raiz.getNombre(), raiz.getCedula(), raiz.getEdad());
        // Hijos de la raíz cuelgan de una cabecera en raiz.liga (sin head)
        Nodo cab = (raiz.getLiga() != null && raiz.getLiga().getSw() == 1) ? raiz.getLiga() : null;
        if (cab != null) {
            for (Nodo c = cab.getLiga(); c != null; c = c.getLiga()) {
                TreeDTO child = toDtoRec(c);
                if (child != null) root.hijos.add(child);
            }
        }
        return root;
    }

    /** Convierte recursivamente un elemento (persona o cabecera). */
    private static TreeDTO toDtoRec(Nodo elem) {
        if (elem == null) return null;

        if (elem.getSw() == 0) {
            // Persona "normal": no debe tener hijos directos (si tiene, pasó a cabecera).
            return new TreeDTO(elem.getNombre(), elem.getCedula(), elem.getEdad());
        } else {
            // Cabecera (sw=1)
            if (elem.getLigaLista() != null) {
                // Cabecera con head (no-raíz): el dueño es el head
                Nodo head = elem.getLigaLista();
                TreeDTO dto = new TreeDTO(head.getNombre(), head.getCedula(), head.getEdad());
                // Sus hijos cuelgan de head.liga
                for (Nodo c = head.getLiga(); c != null; c = c.getLiga()) {
                    TreeDTO child = toDtoRec(c);
                    if (child != null) dto.hijos.add(child);
                }
                return dto;
            } else {
                // Cabecera sin head (caso raíz) solo contiene hijos: aquí no creamos nodo “padre”.
                // Este caso no debería invocarse desde fuera (lo maneja toJson para la raíz).
                return null;
            }
        }
    }
}
