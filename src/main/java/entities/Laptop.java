/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package entities;

import java.math.BigDecimal;
import java.util.Date;

/**
 *
 * @author torre
 */
public class Laptop {

    /**
     * @return the id
     */
    public int getId() {
        return id;
    }

    /**
     * @param id the id to set
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * @return the categoriaId
     */
    public int getCategoriaId() {
        return categoriaId;
    }

    /**
     * @param categoriaId the categoriaId to set
     */
    public void setCategoriaId(int categoriaId) {
        this.categoriaId = categoriaId;
    }

    /**
     * @return the marca
     */
    public String getMarca() {
        return marca;
    }

    /**
     * @param marca the marca to set
     */
    public void setMarca(String marca) {
        this.marca = marca;
    }

    /**
     * @return the modelo
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * @param modelo the modelo to set
     */
    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    /**
     * @return the procesador
     */
    public String getProcesador() {
        return procesador;
    }

    /**
     * @param procesador the procesador to set
     */
    public void setProcesador(String procesador) {
        this.procesador = procesador;
    }

    /**
     * @return the ramGb
     */
    public int getRamGb() {
        return ramGb;
    }

    /**
     * @param ramGb the ramGb to set
     */
    public void setRamGb(int ramGb) {
        this.ramGb = ramGb;
    }

    /**
     * @return the almacenamientoGb
     */
    public int getAlmacenamientoGb() {
        return almacenamientoGb;
    }

    /**
     * @param almacenamientoGb the almacenamientoGb to set
     */
    public void setAlmacenamientoGb(int almacenamientoGb) {
        this.almacenamientoGb = almacenamientoGb;
    }

    /**
     * @return the pantallaPulgadas
     */
    public double getPantallaPulgadas() {
        return pantallaPulgadas;
    }

    /**
     * @param pantallaPulgadas the pantallaPulgadas to set
     */
    public void setPantallaPulgadas(double pantallaPulgadas) {
        this.pantallaPulgadas = pantallaPulgadas;
    }

    /**
     * @return the condicion
     */
    public String getCondicion() {
        return condicion;
    }

    /**
     * @param condicion the condicion to set
     */
    public void setCondicion(String condicion) {
        this.condicion = condicion;
    }

    /**
     * @return the incluyeMochila
     */
    public boolean isIncluyeMochila() {
        return incluyeMochila;
    }

    /**
     * @param incluyeMochila the incluyeMochila to set
     */
    public void setIncluyeMochila(boolean incluyeMochila) {
        this.incluyeMochila = incluyeMochila;
    }

    /**
     * @return the descripcion
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * @param descripcion the descripcion to set
     */
    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * @return the precio
     */
    public BigDecimal getPrecio() {
        return precio;
    }

    /**
     * @param precio the precio to set
     */
    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    /**
     * @return the stock
     */
    public int getStock() {
        return stock;
    }

    /**
     * @param stock the stock to set
     */
    public void setStock(int stock) {
        this.stock = stock;
    }

    /**
     * @return the imagenUrl
     */
    public String getImagenUrl() {
        return imagenUrl;
    }

    /**
     * @param imagenUrl the imagenUrl to set
     */
    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }

    /**
     * @return the fechaIngreso
     */
    public Date getFechaIngreso() {
        return fechaIngreso;
    }

    /**
     * @param fechaIngreso the fechaIngreso to set
     */
    public void setFechaIngreso(Date fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    /**
     * @return the disponible
     */
    public boolean isDisponible() {
        return disponible;
    }

    /**
     * @param disponible the disponible to set
     */
    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }
    
    private int id;
    private int categoriaId;
    private String marca;
    private String modelo;
    private String procesador;
    private int ramGb;
    private int almacenamientoGb;
    private double pantallaPulgadas;
    private String condicion;
    private boolean incluyeMochila;
    private String descripcion;
    private BigDecimal precio;
    private int stock;
    private String imagenUrl;
    private Date fechaIngreso;
    private boolean disponible;

    public Laptop() {

    }
    
    
}
