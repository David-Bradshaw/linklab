package ie.ul.cs4297.linklab.search

import org.springframework.data.annotation.Id
import org.springframework.data.elasticsearch.annotations.Document
import org.springframework.data.elasticsearch.annotations.Field
import org.springframework.data.elasticsearch.annotations.FieldType

/**
 * Represents a link document stored in ElasticSearch.
 *
 * WEEK 5 TASK: This class is already complete — read it carefully.
 *
 * THINK ABOUT:
 *   - Why is originalUrl indexed as TEXT (analysed) but code as KEYWORD (not analysed)?
 *     (Hint: TEXT is tokenised and searchable by words. KEYWORD is exact-match only.)
 *   - What is an ElasticSearch index? How does it differ from a MySQL table?
 *   - We store the link in both MySQL (source of truth) and ElasticSearch (search index).
 *     What happens if they get out of sync? How would you detect and fix this?
 */
@Document(indexName = "linklab-links")
data class LinkDocument(

    @Id
    val code: String,

    @Field(type = FieldType.Text, analyzer = "standard")
    val originalUrl: String,

    @Field(type = FieldType.Keyword)
    val shortUrl: String,

    @Field(type = FieldType.Date)
    val createdAt: String
)
