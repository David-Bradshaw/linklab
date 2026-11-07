package ie.ul.cs4297.linklab.search

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository
import org.springframework.data.elasticsearch.annotations.Query

interface LinkSearchRepository : ElasticsearchRepository<LinkDocument, String> {
    // A plain derived "Containing" method compiles to a wildcard match
    // against individual analyzed tokens on a TEXT field — it only matches
    // single whole-word queries and silently returns nothing for multi-word
    // or hyphenated queries. @Query with a match query analyses the query
    // text the same way the field was analyzed at index time.
    @Query("{\"match\": {\"originalUrl\": \"?0\"}}")
    fun findByOriginalUrlContaining(query: String): List<LinkDocument>
}
