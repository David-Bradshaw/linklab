package ie.ul.cs4297.linklab.repository

import ie.ul.cs4297.linklab.model.Link
import org.springframework.data.jpa.repository.JpaRepository
import java.util.Optional

interface LinkRepository : JpaRepository<Link, Long> {
    fun findByCode(code: String): Optional<Link>
}
