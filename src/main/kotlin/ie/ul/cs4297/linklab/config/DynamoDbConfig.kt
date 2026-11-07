package ie.ul.cs4297.linklab.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.dynamodb.DynamoDbClient
import java.net.URI

/**
 * DynamoDB client configuration.
 *
 * Supports two modes controlled by application.properties:
 *
 *   linklab.dynamodb.local=true   → connects to DynamoDB Local running in Docker
 *   linklab.dynamodb.local=false  → connects to real AWS DynamoDB
 *
 * For real AWS (exploration, Part C):
 *   - Set AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY environment variables, OR
 *   - Configure ~/.aws/credentials (aws configure)
 *   - Set linklab.dynamodb.region to your AWS region
 *
 * WEEK 4 TASK: Read this file. Understand what DynamoDbEnhancedClient is and
 * how it differs from the low-level DynamoDbClient.
 */
@Configuration
class DynamoDbConfig(
    @Value("\${linklab.dynamodb.local:true}") private val useLocal: Boolean,
    @Value("\${linklab.dynamodb.endpoint:http://localhost:8000}") private val endpoint: String,
    @Value("\${linklab.dynamodb.region:eu-west-1}") private val region: String
) {

    @Bean
    fun dynamoDbClient(): DynamoDbClient {
        return if (useLocal) {
            // DynamoDB Local — fake credentials required but not validated
            DynamoDbClient.builder()
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(
                    StaticCredentialsProvider.create(
                        AwsBasicCredentials.create("local", "local")
                    )
                )
                .region(Region.of(region))
                .build()
        } else {
            // Real AWS — uses ~/.aws/credentials or environment variables
            DynamoDbClient.builder()
                .credentialsProvider(DefaultCredentialsProvider.create())
                .region(Region.of(region))
                .build()
        }
    }

    @Bean
    fun dynamoDbEnhancedClient(dynamoDbClient: DynamoDbClient): DynamoDbEnhancedClient =
        DynamoDbEnhancedClient.builder()
            .dynamoDbClient(dynamoDbClient)
            .build()
}
