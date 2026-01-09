package br.com.pablo.techchallenge.service;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.model.Urgency;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class ReportService {

    private static final Logger LOGGER = Logger.getLogger(ReportService.class.getName());

    private final String timeZone;

    public ReportService(String timeZone) {
        this.timeZone = timeZone;
        LOGGER.info("ReportService initialized with time zone: " + timeZone);
    }

    public double calculateAverageScore(List<Feedback> feedbacks) {
        if (feedbacks == null || feedbacks.isEmpty()) {
            return 0;
        }

        double sum = feedbacks.stream()
                .mapToInt(Feedback::getNota)
                .sum();

        double average = sum / feedbacks.size();
        LOGGER.info("Calculated average score: " + average + " from " + feedbacks.size() + " feedbacks");

        return average;
    }

    public Map<String, Long> countFeedbacksByDay(List<Feedback> feedbacks) {
        if (feedbacks == null || feedbacks.isEmpty()) {
            return new HashMap<>();
        }

        Map<String, Long> countsByDay = feedbacks.stream()
                .collect(Collectors.groupingBy(
                        feedback -> formatDay(Instant.parse(feedback.getCreatedAt())),
                        Collectors.counting()
                ));

        LOGGER.info("Counted feedbacks by day: " + countsByDay);
        return countsByDay;
    }

    public Map<String, Long> countFeedbacksByUrgency(List<Feedback> feedbacks) {
        if (feedbacks == null || feedbacks.isEmpty()) {
            return new HashMap<>();
        }

        Map<String, Long> countsByUrgency = feedbacks.stream()
                .collect(Collectors.groupingBy(
                        feedback -> feedback.getUrgencia().name(),
                        Collectors.counting()
                ));

        // Ensure all urgency levels are included in the map, even if count is 0
        for (Urgency urgency : Urgency.values()) {
            countsByUrgency.putIfAbsent(urgency.name(), 0L);
        }

        LOGGER.info("Counted feedbacks by urgency: " + countsByUrgency);
        return countsByUrgency;
    }

    private String formatDay(Instant instant) {
        return DateTimeFormatter
                .ofPattern("yyyy-MM-dd")
                .withZone(ZoneId.of(timeZone))
                .format(instant);
    }
}
