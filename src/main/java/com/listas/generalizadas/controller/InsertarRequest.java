package com.listas.generalizadas.controller;

public class InsertarRequest {
    private int cedulaPadre;
    private String nombre;
    private int cedula;
    private int edad;

    // Getters y setters
    public int getCedulaPadre() {
        return cedulaPadre;
    }

    public void setCedulaPadre(int cedulaPadre) {
        this.cedulaPadre = cedulaPadre;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public int getCedula() {
        return cedula;
    }

    public void setCedula(int cedula) {
        this.cedula = cedula;
    }

    public int getEdad() {
        return edad;
    }

    public void setEdad(int edad) {
        this.edad = edad;
    }
}
