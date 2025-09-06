package com.listas.generalizadas.service;

import com.listas.generalizadas.model.Nodo;
import com.listas.generalizadas.support.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ArbolN {

    private Nodo raiz;

    public ArbolN() { this.raiz = null; }

    public Nodo getRaiz() { return raiz; }

    // Crea la raíz (primer nodo con datos)
    public boolean insertarVacio(String nombre, int cedula, int edad) {
        if (this.raiz != null) return false; // ya existe raíz
        Nodo x = new Nodo(nombre, cedula, edad);
        x.setSw(0);
        x.setLiga(null);
        x.setLigaLista(null);
        this.raiz = x;
        return true;
    }

    /** Inserta un hijo debajo de 'cedulaPadre'. Si el árbol está vacío, crea la raíz con estos datos.
     *  La lista de hijos queda ordenada por CÉDULA ascendente.
     */
    public boolean insertar(int cedulaPadre, String nombre, int cedula, int edad) {
        if (raiz == null) {
            return insertarVacio(nombre, cedula, edad);
        }
        if (ArbolOps.existeCedula(raiz, cedula)) return false;

        Nodo padrePersona = ArbolOps.buscarPersona(raiz, cedulaPadre); // siempre sw=0
        if (padrePersona == null) return false;

        // Asegura cabecera de hijos
        Nodo cabecera = ArbolOps.asegurarCabeceraHijos(padrePersona, raiz);

        // Crear nuevo hijo
        Nodo nuevo = new Nodo(nombre, cedula, edad);
        nuevo.setSw(0);

        boolean usarHead = (padrePersona != raiz);
        ArbolOps.insertarOrdenadoPorCedula(nuevo, cabecera, usarHead);
        return true;
    }

    // (Opcional) Si quieres mantener el endpoint /imprimir actual, puedes delegar aquí:
    public String imprimir() {
        return ArbolPrinter.imprimir(raiz);
    }


    public boolean eliminar(int cedula) {
        ArbolDelete.DeleteResult res = ArbolDelete.eliminar(this.raiz, cedula);
        if (res.ok) {
            this.raiz = res.nuevaRaiz; // puede ser la misma instancia, otra actualizada o null
            return true;
        }
        return false;
    }

    public ArbolUpdate.UpdateResult actualizar(int cedulaActual, String nuevoNombre, Integer nuevaCedula, Integer nuevaEdad) {
        return ArbolUpdate.actualizar(this.raiz, cedulaActual, nuevoNombre, nuevaCedula, nuevaEdad);
    }

    public ArbolRelations.ParentInfo padreDe(int cedula) {
        return ArbolRelations.padreDe(this.raiz, cedula);
    }

    public ArbolRelations.ChildrenInfo hijosDe(int cedula) {
        return ArbolRelations.hijosDe(this.raiz, cedula);
    }

    public ArbolRelations.SiblingsInfo hermanosDe(int cedula) {
        return ArbolRelations.hermanosDe(this.raiz, cedula);
    }

    public ArbolRelations.AncestorsInfo ancestrosDe(int cedula) {
        return ArbolRelations.ancestrosDe(this.raiz, cedula);
    }

    public ArbolRelations.DescendantsInfo descendientesDe(int cedula) {
        return ArbolRelations.descendientesDe(this.raiz, cedula);
    }

    public ArbolStats.MaxDegreeAllInfo nodosConMayorGrado() {
        return ArbolStats.nodosConMayorGrado(this.raiz);
    }

    public ArbolStats.MaxLevelInfo nodosConMayorNivel() {
        return ArbolStats.nodosConMayorNivel(this.raiz);
    }

    public ArbolStats.HeightInfo alturaArbol(boolean raizNivelUno) {
        return ArbolStats.alturaArbol(this.raiz, raizNivelUno);
    }

    public ArbolStats.HeightInfo alturaArbol() {
        return ArbolStats.alturaArbol(this.raiz); // edges por defecto
    }


    public ArbolStats.LevelInfo nivelDe(int cedula) {
        return ArbolStats.nivelDe(this.raiz, cedula);
    }


    public ArbolStats.LevelRecordsInfo registrosPorNivel(int nivel) {
        return ArbolStats.registrosPorNivel(this.raiz, nivel);
    }

    public ArbolLevels.LevelDeletionInfo eliminarNivel(int nivel) {
        ArbolLevels.LevelDeletionResult res = ArbolLevels.eliminarNivel(this.raiz, nivel);
        this.raiz = res.nuevaRaiz; // puede ser null o la misma instancia actualizada
        return res.info;
    }

    public java.util.List<ArbolRelations.PersonWithParentView> listarPersonasConPadre() {
        return ArbolRelations.listarPersonasConPadre(this.raiz);
    }

}
