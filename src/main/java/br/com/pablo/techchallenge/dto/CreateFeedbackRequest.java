package br.com.pablo.techchallenge.dto;

public class CreateFeedbackRequest {
    private String descricao;
    private Integer nota;

    public CreateFeedbackRequest() {
    }

    public CreateFeedbackRequest(String descricao, Integer nota) {
        this.descricao = descricao;
        this.nota = nota;
    }

    public boolean isValid() {
        return descricao != null && !descricao.trim().isEmpty() &&
               nota != null && nota >= 0 && nota <= 10;
    }

    // Getters and setters

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Integer getNota() {
        return nota;
    }

    public void setNota(Integer nota) {
        this.nota = nota;
    }
}
