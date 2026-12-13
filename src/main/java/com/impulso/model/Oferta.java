package com.impulso.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Candidatura a una oferta de empleo. */
@Entity
@Table(name = "oferta")
public class Oferta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_empresa", nullable = false)
    private Empresa empresa;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado = Estado.PENDIENTE;

    @Column(name = "fecha_postulacion", nullable = false)
    private LocalDate fechaPostulacion;

    @Column(length = 500)
    private String enlace;

    private Double salario;

    @OneToMany(mappedBy = "oferta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Entrevista> entrevistas = new ArrayList<>();

    @OneToMany(mappedBy = "oferta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha DESC, id DESC")
    private List<Nota> notas = new ArrayList<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Empresa getEmpresa() { return empresa; }
    public void setEmpresa(Empresa empresa) { this.empresa = empresa; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }
    public LocalDate getFechaPostulacion() { return fechaPostulacion; }
    public void setFechaPostulacion(LocalDate fechaPostulacion) { this.fechaPostulacion = fechaPostulacion; }
    public String getEnlace() { return enlace; }
    public void setEnlace(String enlace) { this.enlace = enlace; }
    public Double getSalario() { return salario; }
    public void setSalario(Double salario) { this.salario = salario; }
    public List<Entrevista> getEntrevistas() { return entrevistas; }
    public List<Nota> getNotas() { return notas; }

    /** Identificador de la empresa, o 0 si todavía no tiene empresa asignada. */
    public int getIdEmpresa() {
        return empresa == null ? 0 : empresa.getId();
    }

    /** Asigna una empresa por su identificador; el servicio la resuelve antes de guardar. */
    public void setIdEmpresa(int idEmpresa) {
        Empresa e = new Empresa();
        e.setId(idEmpresa);
        this.empresa = e;
    }

    public String getEmpresaNombre() { return empresa == null ? null : empresa.getNombre(); }
    public String getEmpresaSector() { return empresa == null ? null : empresa.getSector(); }
    public String getEmpresaWeb() { return empresa == null ? null : empresa.getWeb(); }

    /** Añade una entrevista y mantiene sincronizados los dos lados de la relación. */
    public void addEntrevista(Entrevista entrevista) {
        entrevistas.add(entrevista);
        entrevista.setOferta(this);
    }

    /** Añade una nota y mantiene sincronizados los dos lados de la relación. */
    public void addNota(Nota nota) {
        notas.add(nota);
        nota.setOferta(this);
    }
}
