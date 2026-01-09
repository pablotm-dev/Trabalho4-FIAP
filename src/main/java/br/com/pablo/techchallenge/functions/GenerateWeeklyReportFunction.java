package br.com.pablo.techchallenge.functions;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.model.Urgency;
import br.com.pablo.techchallenge.repository.CosmosFeedbackRepository;
import br.com.pablo.techchallenge.repository.FeedbackRepository;
import br.com.pablo.techchallenge.service.FeedbackService;
import br.com.pablo.techchallenge.service.ReportService;
import br.com.pablo.techchallenge.util.Env;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.azure.functions.*;
import com.microsoft.azure.functions.annotation.*;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Azure Function with HTTP Trigger to generate weekly reports on demand.
 * This function is triggered by HTTP POST requests to /relatorio/semanal.
 */
public class GenerateWeeklyReportFunction {

    private static final Logger LOGGER = Logger.getLogger(GenerateWeeklyReportFunction.class.getName());
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final int REPORT_DAYS = 7; // Last 7 days

    /**
     * This function listens at endpoint "/relatorio/semanal" and generates a weekly report on demand.
     * It retrieves feedbacks from the last 7 days and generates statistics.
     *
     * @param request The HTTP request
     * @param context The execution context
     * @return The HTTP response with the report data
     */
    @FunctionName("GenerateWeeklyReport")
    public HttpResponseMessage run(
            @HttpTrigger(
                name = "req",
                methods = {HttpMethod.POST},
                authLevel = AuthorizationLevel.ANONYMOUS,
                route = "relatorio/semanal")
                HttpRequestMessage<String> request,
            final ExecutionContext context) {

        LOGGER.info("Weekly report HTTP trigger function executed at: " + java.time.LocalDateTime.now());

        // Check if Cosmos DB is configured
        if (!Env.has("COSMOS_ENDPOINT") || !Env.has("COSMOS_KEY") || 
            !Env.has("COSMOS_DATABASE") || !Env.has("COSMOS_CONTAINER")) {
            LOGGER.warning("Cosmos DB not configured");
            return request.createResponseBuilder(HttpStatus.SERVICE_UNAVAILABLE)
                    .header("Content-Type", "application/json")
                    .body("{ \"error\": \"Cosmos DB not configured\" }")
                    .build();
        }

        try {
            // Initialize services
            FeedbackRepository repository = initializeRepository();
            FeedbackService feedbackService = new FeedbackService(repository);
            ReportService reportService = initializeReportService();

            // Get feedbacks from the last 7 days
            List<Feedback> feedbacks = feedbackService.getFeedbacksFromLastDays(REPORT_DAYS);
            LOGGER.info("Retrieved " + feedbacks.size() + " feedbacks from the last " + REPORT_DAYS + " days");

            // Calculate period
            Instant now = Instant.now();
            Instant startDate = now.minus(REPORT_DAYS, ChronoUnit.DAYS);
            
            // Generate statistics
            Map<String, Long> countsByUrgency = reportService.countFeedbacksByUrgency(feedbacks);
            
            // Create response object
            Map<String, Object> response = new HashMap<>();
            response.put("generatedAt", OffsetDateTime.now(ZoneOffset.UTC).toString());
            
            Map<String, String> period = new HashMap<>();
            period.put("from", OffsetDateTime.ofInstant(startDate, ZoneOffset.UTC).toString());
            period.put("to", OffsetDateTime.ofInstant(now, ZoneOffset.UTC).toString());
            response.put("period", period);
            
            response.put("totalFeedbacks", feedbacks.size());
            response.put("byUrgency", countsByUrgency);

            // Return success response
            return request.createResponseBuilder(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body(OBJECT_MAPPER.writeValueAsString(response))
                    .build();

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error generating weekly report: " + e.getMessage(), e);
            return request.createResponseBuilder(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao gerar relatório semanal: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Initializes the feedback repository.
     *
     * @return the initialized repository
     */
    private FeedbackRepository initializeRepository() {
        String cosmosEndpoint = System.getenv("COSMOS_ENDPOINT");
        String cosmosKey = System.getenv("COSMOS_KEY");
        String cosmosDatabase = System.getenv("COSMOS_DATABASE");
        String cosmosContainer = System.getenv("COSMOS_CONTAINER");

        LOGGER.info("Initializing Cosmos DB repository with database: " + cosmosDatabase + ", container: " + cosmosContainer);

        return new CosmosFeedbackRepository(cosmosEndpoint, cosmosKey, cosmosDatabase, cosmosContainer);
    }

    /**
     * Initializes the report service.
     *
     * @return the initialized report service
     */
    private ReportService initializeReportService() {
        String timeZone = System.getenv("TIMEZONE");
        if (timeZone == null || timeZone.isEmpty()) {
            timeZone = "UTC"; // Default to UTC if not specified
        }

        LOGGER.info("Initializing ReportService with time zone: " + timeZone);

        return new ReportService(timeZone);
    }
}