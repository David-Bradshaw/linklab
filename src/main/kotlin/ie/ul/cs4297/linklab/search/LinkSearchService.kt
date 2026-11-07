package ie.ul.cs4297.linklab.search

import ie.ul.cs4297.linklab.model.Link
import ie.ul.cs4297.linklab.repository.LinkRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class LinkSearchService(
    private val linkSearchRepository: LinkSearchRepository,
    private val linkRepository: LinkRepository,
    @Value("\${linklab.base-url}") private val baseUrl: String
) {
    private val log = LoggerFactory.getLogger(LinkSearchService::class.java)

    fun index(link: Link, shortUrl: String) {
        try {
            val doc = LinkDocument(
                code = link.code,
                originalUrl = link.originalUrl,
                shortUrl = shortUrl,
                createdAt = Instant.now().toString()
            )
            linkSearchRepository.save(doc)
        } catch (e: Exception) {
            log.warn("Failed to index link in ElasticSearch: {}", e.message)
        }
    }

    fun search(query: String): List<LinkDocument> {
        return try {
            linkSearchRepository.findByOriginalUrlContaining(query)
        } catch (e: Exception) {
            log.warn("ElasticSearch unavailable: {}", e.message)
            emptyList()
        }
    }

    fun reindexAll(): Int {
        val links = linkRepository.findAll()
        var count = 0
        links.forEach { link ->
            index(link, "$baseUrl/${link.code}")
            count++
        }
        return count
    }
}
