package br.com.pablo.techchallenge.service;

import br.com.pablo.techchallenge.model.Feedback;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Service for sending notifications about feedbacks.
 */
public class NotificationService {

    private static final Logger LOGGER = Logger.getLogger(NotificationService.class.getName());
    private static final String DEFAULT_TIMEZONE = "America/Sao_Paulo";

    private final String apiKey;
    private final List<String> adminEmails;
    private final String timeZone;
    private final String fromEmail;

    /**
     * Creates a new NotificationService with the specified configuration.
     *
     * @param apiKey the SendGrid API key
     * @param adminEmails comma-separated list of admin email addresses
     * @param timeZone the time zone for formatting dates (e.g., "America/Sao_Paulo")
     */
    public NotificationService(String apiKey, String adminEmails, String timeZone) {
        this.apiKey = apiKey;
        this.adminEmails = Arrays.asList(adminEmails.split(","));
        this.timeZone = timeZone;
        this.fromEmail = System.getenv("SENDGRID_FROM_EMAIL");

        if (this.fromEmail == null || this.fromEmail.trim().isEmpty()) {
            LOGGER.severe("SENDGRID_FROM_EMAIL environment variable is not set. Email sending will fail.");
        }

        LOGGER.info("NotificationService initialized with " + this.adminEmails.size() + " admin emails");
    }

    /**
     * Sends a notification about a critical feedback to all admin emails.
     *
     * @param feedback the critical feedback
     * @throws IOException if there's an error sending the email
     */
    public void notifyCriticalFeedback(Feedback feedback) throws IOException {
        LOGGER.info("Sending critical feedback notification for feedback id: " + feedback.getId());

        String subject = "ALERTA: Feedback Crítico Recebido";
        String textContent = buildCriticalFeedbackEmailContent(feedback);

        sendEmailToAdmins(subject, textContent);
    }

    /**
     * Sends a weekly report of feedbacks to all admin emails.
     *
     * @param feedbacks the list of feedbacks to include in the report
     * @param averageScore the average score of the feedbacks
     * @param countsByDay the count of feedbacks by day
     * @param countsByUrgency the count of feedbacks by urgency
     * @throws IOException if there's an error sending the email
     */
    public void sendWeeklyReport(List<Feedback> feedbacks, double averageScore, 
                                 java.util.Map<String, Long> countsByDay, 
                                 java.util.Map<String, Long> countsByUrgency) throws IOException {
        LOGGER.info("Sending weekly report with " + feedbacks.size() + " feedbacks");

        String subject = "Relatório Semanal de Feedbacks";
        String textContent = buildWeeklyReportEmailContent(feedbacks, averageScore, countsByDay, countsByUrgency);

        sendEmailToAdmins(subject, textContent);
    }

    /**
     * Sends an email to all admin emails.
     *
     * @param subject the email subject
     * @param textContent the email content (plain text)
     * @throws IOException if there's an error sending the email
     */
    private void sendEmailToAdmins(String subject, String textContent) throws IOException {
        // Check if fromEmail is configured
        if (fromEmail == null || fromEmail.trim().isEmpty()) {
            String errorMsg = "Cannot send email: SENDGRID_FROM_EMAIL environment variable is not set";
            LOGGER.severe(errorMsg);
            throw new IOException(errorMsg);
        }

        // Log API key prefix (first 8 chars only, for security)
        String apiKeyPrefix = apiKey != null && apiKey.length() > 8 ? apiKey.substring(0, 8) + "..." : "null or too short";
        LOGGER.info("Using SendGrid API Key prefix: " + apiKeyPrefix);

        SendGrid sg = new SendGrid(apiKey);

        for (String adminEmail : adminEmails) {
            // Log email details before sending
            LOGGER.info("Preparing to send email - FROM: " + fromEmail + ", TO: " + adminEmail);

            // Create a simple plain text email
            Email from = new Email(fromEmail);
            Email to = new Email(adminEmail.trim());
            Content content = new Content("text/plain", textContent);
            Mail mail = new Mail(from, subject, to, content);

            Request request = new Request();
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());

            try {
                Response response = sg.api(request);
                int statusCode = response.getStatusCode();

                // Log complete response details
                LOGGER.info("SendGrid Response - Status Code: " + statusCode);
                LOGGER.info("SendGrid Response - Body: " + response.getBody());
                LOGGER.info("SendGrid Response - Headers: " + response.getHeaders());

                // Check if the response indicates an error
                if (statusCode >= 400) {
                    String errorMsg = "SendGrid API error: HTTP " + statusCode + ", Body: " + response.getBody();
                    LOGGER.severe(errorMsg);
                    throw new IOException(errorMsg);
                }

                // Only log success if status code is 202 (SendGrid success code)
                if (statusCode == 202) {
                    LOGGER.info("Email sent successfully to " + adminEmail);
                } else {
                    LOGGER.warning("Unexpected status code " + statusCode + " when sending email to " + adminEmail);
                }
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Error sending email to " + adminEmail + ": " + e.getMessage(), e);
                throw e;
            }
        }
    }

    /**
     * Builds the email content for a critical feedback notification.
     *
     * @param feedback the critical feedback
     * @return the plain text content for the email
     */
    private String buildCriticalFeedbackEmailContent(Feedback feedback) {
        String formattedDate = formatInstant(Instant.parse(feedback.getCreatedAt()));

        StringBuilder text = new StringBuilder();
        text.append("ALERTA: FEEDBACK CRÍTICO RECEBIDO\n\n");
        text.append("Um feedback crítico foi recebido e requer sua atenção.\n\n");
        text.append("DETALHES DO FEEDBACK:\n");
        text.append("Descrição: ").append(feedback.getDescricao()).append("\n");
        text.append("Nota: ").append(feedback.getNota()).append("\n");
        text.append("Urgência: ").append(feedback.getUrgencia()).append("\n");
        text.append("Data de Envio: ").append(formattedDate).append("\n\n");
        text.append("Por favor, tome as medidas necessárias para resolver esta situação.");

        return text.toString();
    }

    /**
     * Builds the email content for a weekly report.
     *
     * @param feedbacks the list of feedbacks to include in the report
     * @param averageScore the average score of the feedbacks
     * @param countsByDay the count of feedbacks by day
     * @param countsByUrgency the count of feedbacks by urgency
     * @return the plain text content for the email
     */
    private String buildWeeklyReportEmailContent(List<Feedback> feedbacks, double averageScore, 
                                                java.util.Map<String, Long> countsByDay, 
                                                java.util.Map<String, Long> countsByUrgency) {
        StringBuilder text = new StringBuilder();
        text.append("RELATÓRIO SEMANAL DE FEEDBACKS\n\n");

        // Summary statistics
        text.append("RESUMO:\n");
        text.append("Total de Feedbacks: ").append(feedbacks.size()).append("\n");
        text.append("Média das Notas: ").append(String.format("%.2f", averageScore)).append("\n\n");

        // Counts by urgency
        text.append("QUANTIDADE POR URGÊNCIA:\n");
        for (java.util.Map.Entry<String, Long> entry : countsByUrgency.entrySet()) {
            text.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        text.append("\n");

        // Counts by day
        text.append("QUANTIDADE POR DIA:\n");
        for (java.util.Map.Entry<String, Long> entry : countsByDay.entrySet()) {
            text.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        text.append("\n");

        // List of feedbacks
        text.append("LISTA DE FEEDBACKS:\n");
        text.append("--------------------------------------------------\n");

        for (Feedback feedback : feedbacks) {
            String formattedDate = formatInstant(Instant.parse(feedback.getCreatedAt()));
            text.append("Descrição: ").append(feedback.getDescricao()).append("\n");
            text.append("Nota: ").append(feedback.getNota()).append("\n");
            text.append("Urgência: ").append(feedback.getUrgencia()).append("\n");
            text.append("Data: ").append(formattedDate).append("\n");
            text.append("--------------------------------------------------\n");
        }

        return text.toString();
    }

    /**
     * Resolves the ZoneId to use for formatting dates.
     * First tries to use the timeZone field, then falls back to environment variables,
     * and finally uses a default value if all else fails.
     *
     * @return the resolved ZoneId
     */
    private ZoneId resolveZoneId() {
        String zoneIdStr = timeZone;
        LOGGER.info("Resolving timezone. Initial value from constructor: " + (zoneIdStr != null ? zoneIdStr : "null"));

        // If timeZone is null or empty, try TIME_ZONE environment variable
        if (zoneIdStr == null || zoneIdStr.trim().isEmpty()) {
            zoneIdStr = System.getenv("TIME_ZONE");
            LOGGER.info("timeZone was empty, using TIME_ZONE env: " + (zoneIdStr != null ? zoneIdStr : "null"));
        }

        // If still null or empty, try TZ environment variable
        if (zoneIdStr == null || zoneIdStr.trim().isEmpty()) {
            zoneIdStr = System.getenv("TZ");
            LOGGER.info("TIME_ZONE was empty, using TZ env: " + (zoneIdStr != null ? zoneIdStr : "null"));
        }

        // If still null or empty, use default
        if (zoneIdStr == null || zoneIdStr.trim().isEmpty()) {
            zoneIdStr = DEFAULT_TIMEZONE;
            LOGGER.info("All timezone sources were empty, using default: " + DEFAULT_TIMEZONE);
        }

        // Try to create ZoneId, fall back to default if invalid
        try {
            ZoneId zoneId = ZoneId.of(zoneIdStr);
            LOGGER.info("Final timezone used: " + zoneId);
            return zoneId;
        } catch (Exception e) {
            LOGGER.warning("Invalid timezone: " + zoneIdStr + ". Falling back to default: " + DEFAULT_TIMEZONE);
            return ZoneId.of(DEFAULT_TIMEZONE);
        }
    }

    /**
     * Formats an Instant to a human-readable date and time string in the configured time zone.
     *
     * @param instant the instant to format
     * @return the formatted date and time string
     */
    private String formatInstant(Instant instant) {
        return DateTimeFormatter
                .ofPattern("dd/MM/yyyy HH:mm:ss")
                .withZone(resolveZoneId())
                .format(instant);
    }
}
