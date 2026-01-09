package br.com.pablo.techchallenge.service;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.model.Urgency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the ReportService class.
 */
public class ReportServiceTest {

    private ReportService reportService;
    private List<Feedback> mockFeedbacks;

    @BeforeEach
    public void setUp() {
        // Initialize the ReportService with UTC timezone
        reportService = new ReportService("UTC");
        
        // Create mock feedbacks with different urgency levels
        mockFeedbacks = new ArrayList<>();
        
        // Create 3 HIGH urgency feedbacks
        for (int i = 0; i < 3; i++) {
            Feedback feedback = new Feedback();
            feedback.setId("high-" + i);
            feedback.setDescricao("High urgency feedback " + i);
            feedback.setNota(2); // Score that results in HIGH urgency
            feedback.setUrgencia(Urgency.HIGH);
            feedback.setCreatedAt(Instant.now().toString());
            mockFeedbacks.add(feedback);
        }
        
        // Create 2 MEDIUM urgency feedbacks
        for (int i = 0; i < 2; i++) {
            Feedback feedback = new Feedback();
            feedback.setId("medium-" + i);
            feedback.setDescricao("Medium urgency feedback " + i);
            feedback.setNota(5); // Score that results in MEDIUM urgency
            feedback.setUrgencia(Urgency.MEDIUM);
            feedback.setCreatedAt(Instant.now().toString());
            mockFeedbacks.add(feedback);
        }
        
        // Create 4 LOW urgency feedbacks
        for (int i = 0; i < 4; i++) {
            Feedback feedback = new Feedback();
            feedback.setId("low-" + i);
            feedback.setDescricao("Low urgency feedback " + i);
            feedback.setNota(8); // Score that results in LOW urgency
            feedback.setUrgencia(Urgency.LOW);
            feedback.setCreatedAt(Instant.now().toString());
            mockFeedbacks.add(feedback);
        }
    }

    @Test
    public void testCountFeedbacksByUrgency() {
        // Call the method under test
        Map<String, Long> countsByUrgency = reportService.countFeedbacksByUrgency(mockFeedbacks);
        
        // Verify the results
        assertEquals(3, countsByUrgency.get("HIGH"));
        assertEquals(2, countsByUrgency.get("MEDIUM"));
        assertEquals(4, countsByUrgency.get("LOW"));
        
        // Verify that all urgency levels are included
        assertTrue(countsByUrgency.containsKey("HIGH"));
        assertTrue(countsByUrgency.containsKey("MEDIUM"));
        assertTrue(countsByUrgency.containsKey("LOW"));
        
        // Verify the total count
        long totalCount = countsByUrgency.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(9, totalCount);
    }

    @Test
    public void testCalculateAverageScore() {
        // Call the method under test
        double averageScore = reportService.calculateAverageScore(mockFeedbacks);
        
        // Calculate expected average: (3*2 + 2*5 + 4*8) / 9 = (6 + 10 + 32) / 9 = 48 / 9 = 5.33
        double expectedAverage = (3.0 * 2 + 2.0 * 5 + 4.0 * 8) / 9.0;
        
        // Verify the result with a small delta for floating-point comparison
        assertEquals(expectedAverage, averageScore, 0.01);
    }
}