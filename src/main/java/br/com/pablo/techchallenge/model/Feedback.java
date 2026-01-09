package br.com.pablo.techchallenge.model;

import java.time.Instant;
import java.util.UUID;

public class Feedback {
    private String id;
    private String descricao;
    private int nota;
    private Urgency urgencia;
    private String createdAt;

    public Feedback() {
    }

    public Feedback(String descricao, int nota) {
        this.id = UUID.randomUUID().toString();
        this.descricao = descricao;
        this.nota = nota;
        this.urgencia = Urgency.fromScore(nota);
        this.createdAt = Instant.now().toString();
    }

    // Getters and setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public int getNota() {
        return nota;
    }

    public void setNota(int nota) {
        this.nota = nota;
    }

    public Urgency getUrgencia() {
        return urgencia;
    }

    public void setUrgencia(Urgency urgencia) {
        this.urgencia = urgencia;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
