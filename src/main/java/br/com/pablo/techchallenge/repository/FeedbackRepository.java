package br.com.pablo.techchallenge.repository;

import br.com.pablo.techchallenge.model.Feedback;

import java.time.Instant;
import java.util.List;

public interface FeedbackRepository {

    Feedback save(Feedback feedback);

    List<Feedback> findBetween(Instant start, Instant end);
}
