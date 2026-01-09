package br.com.pablo.techchallenge.repository;

import br.com.pablo.techchallenge.model.Feedback;
import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.util.CosmosPagedIterable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CosmosFeedbackRepository implements FeedbackRepository {

    private static final Logger LOGGER = Logger.getLogger(CosmosFeedbackRepository.class.getName());

    private final CosmosClient cosmosClient;
    private final CosmosContainer container;

    public CosmosFeedbackRepository(String endpoint, String key, String databaseName, String containerName) {
        this.cosmosClient = new CosmosClientBuilder()
                .endpoint(endpoint)
                .key(key)
                .buildClient();

        CosmosDatabase database = cosmosClient.getDatabase(databaseName);
        this.container = database.getContainer(containerName);

        LOGGER.info("CosmosFeedbackRepository initialized with database: " + databaseName + ", container: " + containerName);
    }

    @Override
    public Feedback save(Feedback feedback) {
        try {
            container.createItem(feedback);
            LOGGER.info("Feedback saved with id: " + feedback.getId());
            return feedback;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error saving feedback: " + e.getMessage(), e);
            throw new RuntimeException("Error saving feedback", e);
        }
    }

    @Override
    public List<Feedback> findBetween(Instant start, Instant end) {
        String query = "SELECT * FROM c WHERE c.createdAt >= @start AND c.createdAt < @end";

        List<Feedback> feedbacks = new ArrayList<>();

        try {
            CosmosQueryRequestOptions options = new CosmosQueryRequestOptions();

            // Parameters for the query
            List<com.azure.cosmos.models.SqlParameter> parameters = new ArrayList<>();
            parameters.add(new com.azure.cosmos.models.SqlParameter("@start", start.toString()));
            parameters.add(new com.azure.cosmos.models.SqlParameter("@end", end.toString()));

            // Execute the query
            com.azure.cosmos.models.SqlQuerySpec querySpec = new com.azure.cosmos.models.SqlQuerySpec(query, parameters);
            CosmosPagedIterable<Feedback> results = container.queryItems(
                    querySpec, 
                    options, 
                    Feedback.class);

            // Collect the results
            results.forEach(feedbacks::add);

            LOGGER.info("Found " + feedbacks.size() + " feedbacks between " + start + " and " + end);
            return feedbacks;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error finding feedbacks: " + e.getMessage(), e);
            throw new RuntimeException("Error finding feedbacks", e);
        }
    }

    public void close() {
        if (cosmosClient != null) {
            cosmosClient.close();
            LOGGER.info("CosmosClient closed");
        }
    }
}
