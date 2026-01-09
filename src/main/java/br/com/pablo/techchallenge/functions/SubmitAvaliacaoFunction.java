package br.com.pablo.techchallenge.functions;

import br.com.pablo.techchallenge.dto.CreateFeedbackRequest;
import br.com.pablo.techchallenge.dto.CreateFeedbackResponse;
import br.com.pablo.techchallenge.model.Feedback;
import br.com.pablo.techchallenge.model.Urgency;
import br.com.pablo.techchallenge.repository.CosmosFeedbackRepository;
import br.com.pablo.techchallenge.repository.FeedbackRepository;
import br.com.pablo.techchallenge.service.FeedbackService;
import br.com.pablo.techchallenge.util.Env;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.azure.functions.*;
import com.microsoft.azure.functions.annotation.*;

import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Azure Function with HTTP Trigger to handle feedback submission.
 * This function is triggered by HTTP POST requests to /avaliacao.
 */
public class SubmitAvaliacaoFunction {

    private static final Logger LOGGER = Logger.getLogger(SubmitAvaliacaoFunction.class.getName());
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * This function listens at endpoint "/avaliacao" and handles feedback submission.
     * It validates the request, saves the feedback to Cosmos DB, and publishes a message
     * to the Service Bus Queue if the feedback is critical (HIGH urgency).
     *
     * @param request The HTTP request
     * @param context The execution context
     * @return The HTTP response
     */
    @FunctionName("SubmitAvaliacao")
    public HttpResponseMessage run(
            @HttpTrigger(
                name = "req",
                methods = {HttpMethod.POST},
                authLevel = AuthorizationLevel.ANONYMOUS,
                route = "avaliacao")
                HttpRequestMessage<Optional<String>> request,
            final ExecutionContext context) {

        LOGGER.info("Processing feedback submission request");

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
            // Parse request body
            String requestBody = request.getBody().orElse("");
            if (requestBody.isEmpty()) {
                LOGGER.warning("Request body is empty");
                return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
                        .body("O corpo da requisição não pode estar vazio")
                        .build();
            }

            // Deserialize request
            CreateFeedbackRequest feedbackRequest = OBJECT_MAPPER.readValue(requestBody, CreateFeedbackRequest.class);

            // Validate request
            if (!feedbackRequest.isValid()) {
                LOGGER.warning("Invalid feedback request: " + requestBody);
                return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
                        .body("Requisição inválida. A descrição é obrigatória e a nota deve ser um número entre 0 e 10")
                        .build();
            }

            // Initialize services
            FeedbackRepository repository = initializeRepository(context);
            FeedbackService feedbackService = new FeedbackService(repository);

            // Create feedback
            Feedback feedback = feedbackService.createFeedback(
                    feedbackRequest.getDescricao(),
                    feedbackRequest.getNota()
            );

            // Check if feedback is critical and publish message to Service Bus if needed
            if (feedbackService.isCritical(feedback)) {
                publishCriticalFeedbackMessage(feedback, context);
            }

            // Create response
            CreateFeedbackResponse response = CreateFeedbackResponse.fromFeedback(feedback);

            // Return success response
            return request.createResponseBuilder(HttpStatus.CREATED)
                    .header("Content-Type", "application/json")
                    .body(OBJECT_MAPPER.writeValueAsString(response))
                    .build();

        } catch (IllegalArgumentException e) {
            LOGGER.warning("Validation error: " + e.getMessage());
            return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
                    .body(e.getMessage())
                    .build();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error processing feedback submission: " + e.getMessage(), e);
            return request.createResponseBuilder(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erro ao processar a avaliação: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Initializes the feedback repository.
     *
     * @param context the execution context
     * @return the initialized repository
     */
    private FeedbackRepository initializeRepository(ExecutionContext context) {
        String cosmosEndpoint = System.getenv("COSMOS_ENDPOINT");
        String cosmosKey = System.getenv("COSMOS_KEY");
        String cosmosDatabase = System.getenv("COSMOS_DATABASE");
        String cosmosContainer = System.getenv("COSMOS_CONTAINER");

        LOGGER.info("Initializing Cosmos DB repository with database: " + cosmosDatabase + ", container: " + cosmosContainer);

        return new CosmosFeedbackRepository(cosmosEndpoint, cosmosKey, cosmosDatabase, cosmosContainer);
    }

    /**
     * Publishes a message to the Service Bus Queue for critical feedbacks.
     *
     * @param feedback the critical feedback
     * @param context the execution context
     * @throws Exception if there's an error publishing the message
     */
    private void publishCriticalFeedbackMessage(Feedback feedback, ExecutionContext context) throws Exception {
        String serviceBusConnectionString = System.getenv("SERVICEBUS_CONNECTION");
        String queueName = System.getenv("SERVICEBUS_QUEUE");

        // Skip if Service Bus is not configured
        if (!Env.has("SERVICEBUS_CONNECTION")) {
            LOGGER.info("Service Bus not configured; skipping enqueue.");
            return;
        }

        LOGGER.info("Publishing critical feedback message to queue: " + queueName);

        // Create a ServiceBusSenderClient
        ServiceBusSenderClient senderClient = new ServiceBusClientBuilder()
                .connectionString(serviceBusConnectionString)
                .sender()
                .queueName(queueName)
                .buildClient();

        try {
            // Serialize feedback to JSON
            String messageBody = OBJECT_MAPPER.writeValueAsString(feedback);

            // Send the message
            senderClient.sendMessage(new com.azure.messaging.servicebus.ServiceBusMessage(messageBody));

            LOGGER.info("Critical feedback message published successfully");
        } finally {
            // Close the sender client
            senderClient.close();
        }
    }
}
