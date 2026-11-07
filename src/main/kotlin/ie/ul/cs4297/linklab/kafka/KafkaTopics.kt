package ie.ul.cs4297.linklab.kafka

object KafkaTopics {
    const val LINK_CREATED = "link-created"
    const val LINK_CLICKED = "link-clicked"

    // OPTIONAL TASK 2 — dead letter topics for events a consumer failed to
    // process after retries are exhausted. See KafkaDlqConfig.
    const val LINK_CREATED_DLQ = "link-created.DLQ"
    const val LINK_CLICKED_DLQ = "link-clicked.DLQ"
}
