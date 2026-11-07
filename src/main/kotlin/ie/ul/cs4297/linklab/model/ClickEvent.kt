package ie.ul.cs4297.linklab.model

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey

/**
 * Represents a single click event stored in DynamoDB.
 * Week 4 solution — complete, do not modify.
 */
@DynamoDbBean
class ClickEvent {

    @get:DynamoDbPartitionKey
    var code: String = ""

    @get:DynamoDbSortKey
    var clickedAt: String = ""

    var referrer: String? = null
    var userAgent: String? = null

    companion object {
        const val TABLE_NAME = "linklab-click-events"
    }
}
