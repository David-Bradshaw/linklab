package ie.ul.cs4297.linklab.kafka

import com.fasterxml.jackson.annotation.JsonProperty
import java.time.Instant

data class LinkCreatedEvent(
    @JsonProperty("code") val code: String,
    @JsonProperty("originalUrl") val originalUrl: String,
    @JsonProperty("shortUrl") val shortUrl: String,
    @JsonProperty("createdAt") val createdAt: String = Instant.now().toString()
)

data class LinkClickedEvent(
    @JsonProperty("code") val code: String,
    @JsonProperty("clickedAt") val clickedAt: String = Instant.now().toString(),
    @JsonProperty("referrer") val referrer: String? = null,
    @JsonProperty("userAgent") val userAgent: String? = null
)
