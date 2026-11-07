package ie.ul.cs4297.linklab.model

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "links")
class Link(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, unique = true, length = 10)
    val code: String,

    @Column(nullable = false, length = 2048)
    val originalUrl: String,

    @Column(nullable = false)
    val createdAt: Instant = Instant.now()
)
