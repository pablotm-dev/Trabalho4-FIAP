package br.com.pablo.techchallenge.dto;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.model.Urgency;

public class CreateFeedbackResponse {
    private String id;
    private Urgency urgencia;
    private String createdAt;

    public CreateFeedbackResponse() {
    }

    public CreateFeedbackResponse(String id, Urgency urgencia, String createdAt) {
        this.id = id;
        this.urgencia = urgencia;
        this.createdAt = createdAt;
    }

    public static CreateFeedbackResponse fromFeedback(Feedback feedback) {
        return new CreateFeedbackResponse(
                feedback.getId(),
                feedback.getUrgencia(),
                feedback.getCreatedAt()
        );
    }

    // Getters and setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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
