package br.com.pablo.techchallenge.functions;

import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.service.NotificationService;
import br.com.pablo.techchallenge.util.Env;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.azure.functions.ExecutionContext;
import com.microsoft.azure.functions.annotation.FunctionName;
import com.microsoft.azure.functions.annotation.ServiceBusQueueTrigger;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Azure Function with Service Bus Queue Trigger to handle critical feedback notifications.
 * This function is triggered by messages in the "critical-feedback" queue.
 */
public class NotifyCriticalFunction {

    private static final Logger LOGGER = Logger.getLogger(NotifyCriticalFunction.class.getName());
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * This function is triggered by messages in the "critical-feedback" Service Bus Queue.
     * It sends notifications to administrators about critical feedbacks.
     *
     * @param message The message from the queue (JSON representation of a Feedback)
     * @param context The execution context
     */
    @FunctionName("NotifyCritical")
    public void run(
            @ServiceBusQueueTrigger(
                name = "message",
                queueName = "%SERVICEBUS_QUEUE%",
                connection = "SERVICEBUS_CONNECTION")
                String message,
            final ExecutionContext context) {

        LOGGER.info("Processing critical feedback notification");

        // Skip processing if Service Bus connection is not configured
        if (!Env.has("SERVICEBUS_CONNECTION")) {
            LOGGER.info("SERVICEBUS_CONNECTION not set; NotifyCritical disabled in local.");
            return;
        }

        try {
            // Deserialize the message to a Feedback object
            Feedback feedback = OBJECT_MAPPER.readValue(message, Feedback.class);

            LOGGER.info("Received critical feedback with id: " + feedback.getId() + ", score: " + feedback.getNota());

            // Initialize the notification service
            NotificationService notificationService = initializeNotificationService();

            // Send notification to administrators
            notificationService.notifyCriticalFeedback(feedback);

            LOGGER.info("Critical feedback notification sent successfully");

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error processing critical feedback notification: " + e.getMessage(), e);
            // We don't rethrow the exception to avoid the message being put back in the queue
            // In a production environment, we might want to implement a dead-letter queue or retry policy
        }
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
