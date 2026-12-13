package com.impulso.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Empresa a la que se envían candidaturas. Raíz de las relaciones con ofertas y contactos. */
@Entity
@Table(name = "empresa")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false, length = 100, unique = true)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String sector;

    @Column(length = 255)
    private String web;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDate fechaRegistro;

    @OneToMany(mappedBy = "empresa", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Oferta> ofertas = new ArrayList<>();

    @OneToMany(mappedBy = "empresaActual", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Contacto> contactos = new ArrayList<>();

    /** Calculado en las consultas; no se persiste. */
    @Transient
    private int numCandidaturas;

    public Empresa() {
    }

    public Empresa(int id, String nombre, String sector, String web, LocalDate fechaRegistro) {
        this.id = id;
        this.nombre = nombre;
        this.sector = sector;
        this.web = web;
        this.fechaRegistro = fechaRegistro;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }
    public String getWeb() { return web; }
    public void setWeb(String web) { this.web = web; }
    public LocalDate getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDate fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public List<Oferta> getOfertas() { return ofertas; }
    public List<Contacto> getContactos() { return contactos; }
    public int getNumCandidaturas() { return numCandidaturas; }
    public void setNumCandidaturas(int numCandidaturas) { this.numCandidaturas = numCandidaturas; }

    /** Añade una oferta y mantiene sincronizados los dos lados de la relación. */
    public void addOferta(Oferta oferta) {
        ofertas.add(oferta);
        oferta.setEmpresa(this);
    }

    /** Añade un contacto y mantiene sincronizados los dos lados de la relación. */
    public void addContacto(Contacto contacto) {
        contactos.add(contacto);
        contacto.setEmpresaActual(this);
    }

    /** Iniciales para el avatar (IN, NT...). */
    public String getIniciales() {
        String n = nombre == null ? "" : nombre.trim();
        return n.length() >= 2 ? n.substring(0, 2).toUpperCase() : n.toUpperCase();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
