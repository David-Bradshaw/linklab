package ie.ul.cs4297.linklab.kafka

/**
 * OPTIONAL TASK 2 — Dead letter queue for events a consumer fails to process.
 *
 * Right now, LinkCreatedConsumer.consume() and LinkClickedConsumer.consume()
 * catch exceptions internally and just log them — the event is silently
 * dropped. A dead letter queue keeps it instead: after retries are
 * exhausted, the failed record is published to a "*.DLQ" topic so it can
 * be inspected or replayed later, rather than vanishing.
 *
 * TASK:
 *   1. Remove the try/catch from LinkCreatedConsumer.consume() and
 *      LinkClickedConsumer.consume() — for this to work, failures need to
 *      propagate as exceptions so Spring Kafka's error handler (not your
 *      own try/catch) decides what happens next.
 *   2. Build a DeadLetterPublishingRecoverer that maps each topic to its
 *      DLQ topic:
 *        DeadLetterPublishingRecoverer(kafkaTemplate) { record, _ ->
 *            when (record.topic()) {
 *                KafkaTopics.LINK_CREATED -> TopicPartition(KafkaTopics.LINK_CREATED_DLQ, record.partition())
 *                KafkaTopics.LINK_CLICKED -> TopicPartition(KafkaTopics.LINK_CLICKED_DLQ, record.partition())
 *                else -> TopicPartition("${record.topic()}.DLQ", record.partition())
 *            }
 *        }
 *   3. Wrap it in a DefaultErrorHandler with a small fixed number of
 *      retries (e.g. FixedBackOff(1000L, 3L)) before giving up and
 *      publishing to the DLQ.
 *   4. Add this as an actual @Bean once implemented, and set it on
 *      kafkaListenerContainerFactory in KafkaConfig via
 *      setCommonErrorHandler(...). It isn't wired in yet — annotating a
 *      TODO()-throwing method with @Bean would crash the whole app at
 *      startup for every student, not just this optional task.
 *
 * THINK ABOUT:
 *   - Who reads from the DLQ topics, and when? A human via
 *     kafka-console-consumer? Another consumer that retries later on a
 *     delay? A dashboard alert?
 *   - What happens if the DLQ publish itself fails (Kafka is down)?
 */
object KafkaDlqConfig {

    // TODO: implement buildErrorHandler(kafkaTemplate) returning a
    // DefaultErrorHandler backed by DeadLetterPublishingRecoverer, then
    // wire it into KafkaConfig.kafkaListenerContainerFactory() and add
    // @Bean back to a proper @Configuration class.
}
