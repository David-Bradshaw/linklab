package ie.ul.cs4297.linklab.service

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import software.amazon.awssdk.services.dynamodb.DynamoDbClient

/**
 * OPTIONAL TASK 3 — DynamoDB Streams: Real-Time Aggregation
 *
 * DynamoDB Streams captures a time-ordered sequence of every change made
 * to a DynamoDB table — inserts, updates, and deletes — as a stream of events.
 *
 * This is similar to Kafka (which you will implement in Week 6) but built
 * into DynamoDB itself. Every new ClickEvent written to the table appears
 * in the stream within milliseconds.
 *
 * USE CASE: maintain a real-time click count in Redis without querying DynamoDB.
 *   - ClickEvent is written to DynamoDB           → appears in stream
 *   - StreamProcessor reads the stream            → increments Redis counter
 *   - GET /api/links/{code}/stats reads Redis     → instant response, no DB query
 *
 * TASK:
 *   1. Enable DynamoDB Streams on the linklab-click-events table:
 *        aws dynamodb update-table \
 *          --table-name linklab-click-events \
 *          --stream-specification StreamEnabled=true,StreamViewType=NEW_IMAGE \
 *          --endpoint-url http://localhost:8000 \
 *          --region eu-west-1
 *
 *   2. Implement processStream() below to:
 *      a. Describe the table to get the stream ARN
 *      b. Use the AWS SDK DynamoDB Streams API to get a shard iterator
 *      c. Poll GetRecords every 5 seconds
 *      d. For each INSERT record, extract the 'code' attribute
 *      e. Increment a Redis counter: INCR linklab:stream-counter:{code}
 *
 *   3. Add a new endpoint:
 *      GET /api/links/{code}/stream-count
 *      Returns the Redis stream-driven count (compare against /stats)
 *
 * NOTE ON IMPORTS:
 *   DynamoDB Streams in AWS SDK v2 uses a separate client class but it is
 *   included in the same 'software.amazon.awssdk:dynamodb' artifact.
 *   Add this import when you implement:
 *     import software.amazon.awssdk.services.dynamodbstreams.DynamoDbStreamsClient
 *     import software.amazon.awssdk.services.dynamodbstreams.model.GetRecordsRequest
 *     import software.amazon.awssdk.services.dynamodbstreams.model.GetShardIteratorRequest
 *     import software.amazon.awssdk.services.dynamodbstreams.model.ShardIteratorType
 *   Build the client similarly to DynamoDbClient in DynamoDbConfig.
 *
 * THINK ABOUT:
 *   - What is the difference between this and calling INCR directly in recordClick()?
 *     (Hint: the stream is durable — if the processor crashes, it can resume)
 *   - DynamoDB Streams retains records for 24 hours. What happens if the processor
 *     is down for 25 hours?
 *   - How does DynamoDB Streams compare to Kafka? What can Kafka do that Streams cannot?
 *     Save this thought for Week 6.
 */
@Service
class StreamProcessor(private val dynamoDbClient: DynamoDbClient) {

    private val log = LoggerFactory.getLogger(StreamProcessor::class.java)

    /**
     * Poll the DynamoDB stream every 5 seconds and process new ClickEvent inserts.
     * @Scheduled runs this method on a background thread automatically.
     *
     * TODO: Implement stream polling.
     * Add the DynamoDbStreamsClient imports listed in the class comment when ready.
     */
    // Week 4 Optional Task 3 — DynamoDB Streams polling.
    // This method is a stub. Enable it by implementing the streaming logic
    // described in the class comment above.
    // fixedDelay is set to a long interval to avoid log noise until implemented.
    @Scheduled(fixedDelay = 3_600_000) // runs every hour — effectively disabled until implemented
    fun processStream() {
        // Optional Task 3: implement stream polling here
        // See class-level comment for full specification and import guidance
    }
}
