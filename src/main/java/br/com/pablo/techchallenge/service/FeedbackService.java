package br.com.pablo.techchallenge.service;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.model.Urgency;
import br.com.pablo.techchallenge.repository.FeedbackRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.logging.Logger;

public class FeedbackService {

    private static final Logger LOGGER = Logger.getLogger(FeedbackService.class.getName());

    private final FeedbackRepository repository;

    public FeedbackService(FeedbackRepository repository) {
        this.repository = repository;
        LOGGER.info("FeedbackService initialized");
    }

    public Feedback createFeedback(String descricao, int nota) {
        // Validate input
        if (descricao == null || descricao.trim().isEmpty()) {
            LOGGER.warning("Invalid feedback description: " + descricao);
            throw new IllegalArgumentException("Descrição é obrigatória");
        }

        if (nota < 0 || nota > 10) {
            LOGGER.warning("Invalid feedback score: " + nota);
            throw new IllegalArgumentException("Nota deve ser um número entre 0 e 10");
        }

        // Create and save feedback
        Feedback feedback = new Feedback(descricao, nota);
        LOGGER.info("Created feedback with urgency: " + feedback.getUrgencia());

        return repository.save(feedback);
    }

    public List<Feedback> getFeedbacksFromLastDays(int days) {
        Instant end = Instant.now();
        Instant start = end.minus(days, ChronoUnit.DAYS);

        LOGGER.info("Getting feedbacks from last " + days + " days (from " + start + " to " + end + ")");
        return repository.findBetween(start, end);
    }

    public boolean isCritical(Feedback feedback) {
        return feedback.getUrgencia() == Urgency.HIGH;
    }
}
