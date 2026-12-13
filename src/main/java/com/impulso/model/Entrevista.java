package com.impulso.model;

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
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalTime;

/** Entrevista asociada a una candidatura. */
@Entity
@Table(name = "entrevista")
public class Entrevista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_oferta", nullable = false)
    private Oferta oferta;

    @Column(nullable = false)
    private LocalDate fecha;

    private LocalTime hora;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoEntrevista tipo = TipoEntrevista.TELEFONICA;

    @Column(columnDefinition = "TEXT")
    private String notas;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultadoEntrevista resultado = ResultadoEntrevista.PENDIENTE;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public Oferta getOferta() { return oferta; }
    public void setOferta(Oferta oferta) { this.oferta = oferta; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHora() { return hora; }
    public void setHora(LocalTime hora) { this.hora = hora; }
    public TipoEntrevista getTipo() { return tipo; }
    public void setTipo(TipoEntrevista tipo) { this.tipo = tipo; }
    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
    public ResultadoEntrevista getResultado() { return resultado; }
    public void setResultado(ResultadoEntrevista resultado) { this.resultado = resultado; }

    /** Identificador de la oferta, o 0 si todavía no tiene oferta asignada. */
    public int getIdOferta() {
        return oferta == null ? 0 : oferta.getId();
    }

    /** Asigna una oferta por su identificador; el servicio la resuelve antes de guardar. */
    public void setIdOferta(int idOferta) {
        Oferta o = new Oferta();
        o.setId(idOferta);
        this.oferta = o;
    }
}
