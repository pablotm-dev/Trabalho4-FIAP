package br.com.pablo.techchallenge.functions;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.repository.CosmosFeedbackRepository;
import br.com.pablo.techchallenge.repository.FeedbackRepository;
import br.com.pablo.techchallenge.service.FeedbackService;
import br.com.pablo.techchallenge.service.NotificationService;
import br.com.pablo.techchallenge.service.ReportService;
import br.com.pablo.techchallenge.util.Env;
import com.microsoft.azure.functions.ExecutionContext;
import com.microsoft.azure.functions.annotation.FunctionName;
import com.microsoft.azure.functions.annotation.TimerTrigger;

import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Azure Function with Timer Trigger to generate and send weekly reports.
 * This function is triggered every Sunday at 20:00 (8:00 PM) in the America/Sao_Paulo time zone.
 */
public class WeeklyReportFunction {

    private static final Logger LOGGER = Logger.getLogger(WeeklyReportFunction.class.getName());
    private static final int REPORT_DAYS = 7; // Last 7 days

    /**
     * This function is triggered by a timer to generate and send weekly reports.
     * It retrieves feedbacks from the last 7 days, generates statistics, and sends
     * a report to administrators.
     *
     * @param timerInfo The timer information
     * @param context The execution context
     */
    @FunctionName("WeeklyReport")
    public void run(
            @TimerTrigger(
                name = "timerInfo",
                schedule = "0 0 20 * * 0") // Every Sunday at 8:00 PM
                String timerInfo,
            final ExecutionContext context) {

        LOGGER.info("Weekly report timer trigger function executed at: " + java.time.LocalDateTime.now());

        // Skip processing if Cosmos DB is not configured
        if (!Env.has("COSMOS_ENDPOINT") || !Env.has("COSMOS_KEY") || 
            !Env.has("COSMOS_DATABASE") || !Env.has("COSMOS_CONTAINER")) {
            LOGGER.info("Cosmos DB not configured; WeeklyReport skipped in local.");
            return;
        }

        try {
            // Initialize services
            FeedbackRepository repository = initializeRepository();
            FeedbackService feedbackService = new FeedbackService(repository);
            ReportService reportService = initializeReportService();
            NotificationService notificationService = initializeNotificationService();

            // Get feedbacks from the last 7 days
            List<Feedback> feedbacks = feedbackService.getFeedbacksFromLastDays(REPORT_DAYS);
            LOGGER.info("Retrieved " + feedbacks.size() + " feedbacks from the last " + REPORT_DAYS + " days");

            // Generate statistics
            double averageScore = reportService.calculateAverageScore(feedbacks);
            Map<String, Long> countsByDay = reportService.countFeedbacksByDay(feedbacks);
            Map<String, Long> countsByUrgency = reportService.countFeedbacksByUrgency(feedbacks);

            LOGGER.info("Generated statistics: average score = " + averageScore);

            // Send report to administrators
            notificationService.sendWeeklyReport(feedbacks, averageScore, countsByDay, countsByUrgency);

            LOGGER.info("Weekly report sent successfully");

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error generating and sending weekly report: " + e.getMessage(), e);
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

        LOGGER.info("Initializing ReportService with time zone: " + timeZone);

        return new ReportService(timeZone);
    }

    /**
     * Initializes the notification service.
     *
     * @return the initialized notification service
     */
    private NotificationService initializeNotificationService() {
        String sendgridApiKey = System.getenv("SENDGRID_API_KEY");
        String adminEmails = System.getenv("ADMIN_EMAILS");
        String timeZone = System.getenv("TIMEZONE");

        LOGGER.info("Initializing NotificationService with time zone: " + timeZone);

        return new NotificationService(sendgridApiKey, adminEmails, timeZone);
    }
}
