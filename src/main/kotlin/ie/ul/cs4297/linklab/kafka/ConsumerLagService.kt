package ie.ul.cs4297.linklab.kafka

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

/**
 * OPTIONAL TASK 1 — Consumer lag monitoring.
 *
 * Consumer lag = how many messages a consumer group hasn't processed yet
 * (the latest offset produced minus the offset the group has committed).
 * A growing lag means the consumer can't keep up with the producer — often
 * the earliest visible sign of a struggling pipeline.
 *
 * TASK:
 *   1. Build an AdminClient: AdminClient.create(mapOf(AdminClientConfig
 *      .BOOTSTRAP_SERVERS_CONFIG to bootstrapServers))
 *   2. adminClient.listConsumerGroupOffsets(groupId).partitionsToOffsetAndMetadata()
 *      .get() gives you the committed offset per TopicPartition.
 *   3. adminClient.listOffsets(partitions.associateWith { OffsetSpec.latest() })
 *      .all().get() gives you the latest (end) offset per TopicPartition.
 *   4. lag per partition = end offset - committed offset. Sum across
 *      partitions for the group's total lag.
 *
 * THINK ABOUT:
 *   - The consumer groups here are "linklab-created-consumer" and
 *     "linklab-clicked-consumer" (see LinkCreatedConsumer / LinkClickedConsumer).
 *   - Compare your result to the README's CLI command:
 *     docker exec linklab-kafka kafka-consumer-groups --bootstrap-server
 *     localhost:9092 --describe --group linklab-created-consumer
 *   - Once this works, expose it as a Micrometer gauge instead of only a
 *     REST endpoint, so it shows up in /actuator/prometheus and can be
 *     graphed in Grafana over time — a single point-in-time number here
 *     can't show a trend.
 */
@Service
class ConsumerLagService(
    @Value("\${spring.kafka.bootstrap-servers}") private val bootstrapServers: String
) {
    private val log = LoggerFactory.getLogger(ConsumerLagService::class.java)

    /**
     * TODO: Return total lag (summed across all partitions) for groupId.
     * See class-level comment for the AdminClient calls you need.
     */
    fun getLag(groupId: String): Long {
        TODO("Compute consumer lag for groupId using AdminClient")
    }
}
