package com.impulso.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/** Persona de contacto (reclutador, responsable técnico...) vinculada a una empresa. */
@Entity
@Table(name = "contacto")
public class Contacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(length = 30)
    private String telefono;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_empresa", nullable = false)
    private Empresa empresaActual;

    @Column(length = 100)
    private String puesto;

    @Column(name = "fecha_contacto", nullable = false)
    private LocalDate fechaContacto;

    @Column(columnDefinition = "TEXT")
    private String notas;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public Empresa getEmpresaActual() { return empresaActual; }
    public void setEmpresaActual(Empresa empresaActual) { this.empresaActual = empresaActual; }
    public String getPuesto() { return puesto; }
    public void setPuesto(String puesto) { this.puesto = puesto; }
    public LocalDate getFechaContacto() { return fechaContacto; }
    public void setFechaContacto(LocalDate fechaContacto) { this.fechaContacto = fechaContacto; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }

    /** Nombre de la empresa, para mostrarlo en tablas. */
    public String getEmpresaNombre() {
        return empresaActual == null ? null : empresaActual.getNombre();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
