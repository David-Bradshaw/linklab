package ie.ul.cs4297.linklab.repository

import ie.ul.cs4297.linklab.model.ClickEvent
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Repository
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable
import software.amazon.awssdk.enhanced.dynamodb.Key
import software.amazon.awssdk.enhanced.dynamodb.TableSchema
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional
import software.amazon.awssdk.services.dynamodb.DynamoDbClient
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition
import software.amazon.awssdk.services.dynamodb.model.BillingMode
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement
import software.amazon.awssdk.services.dynamodb.model.KeyType
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType

@Repository
class ClickEventRepository(
    private val enhancedClient: DynamoDbEnhancedClient,
    private val dynamoDbClient: DynamoDbClient
) {
    private val log = LoggerFactory.getLogger(ClickEventRepository::class.java)

    private val table: DynamoDbTable<ClickEvent> by lazy {
        enhancedClient.table(ClickEvent.TABLE_NAME, TableSchema.fromBean(ClickEvent::class.java))
    }

    fun record(event: ClickEvent) {
        try {
            table.putItem(event)
        } catch (e: Exception) {
            log.warn("Failed to record click event: {}", e.message)
        }
    }

    fun countByCode(code: String): Long =
        table.query(QueryConditional.keyEqualTo(Key.builder().partitionValue(code).build()))
            .items()
            .count()
            .toLong()

    fun createTableIfNotExists() {
        try {
            dynamoDbClient.describeTable { it.tableName(ClickEvent.TABLE_NAME) }
            log.info("DynamoDB table '{}' already exists", ClickEvent.TABLE_NAME)
        } catch (e: ResourceNotFoundException) {
            log.info("Creating DynamoDB table '{}'", ClickEvent.TABLE_NAME)
            dynamoDbClient.createTable { req ->
                req.tableName(ClickEvent.TABLE_NAME)
                    .keySchema(
                        KeySchemaElement.builder().attributeName("code").keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("clickedAt").keyType(KeyType.RANGE).build()
                    )
                    .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("code").attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("clickedAt").attributeType(ScalarAttributeType.S).build()
                    )
                    .billingMode(BillingMode.PAY_PER_REQUEST)
                    .build()
            }
            log.info("DynamoDB table '{}' created", ClickEvent.TABLE_NAME)
        }
    }
}
