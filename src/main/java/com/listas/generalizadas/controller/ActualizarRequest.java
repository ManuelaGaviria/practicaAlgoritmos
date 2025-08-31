package com.listas.generalizadas.controller;

public class ActualizarRequest {
    private int cedulaActual;   // cédula que identifica el registro a modificar
    private String nombre;      // opcional
    private Integer cedula;     // opcional (nueva cédula)
    private Integer edad;       // opcional

    public int getCedulaActual() { return cedulaActual; }
    public void setCedulaActual(int cedulaActual) { this.cedulaActual = cedulaActual; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Integer getCedula() { return cedula; }
    public void setCedula(Integer cedula) { this.cedula = cedula; }
    public Integer getEdad() { return edad; }
    public void setEdad(Integer edad) { this.edad = edad; }
}