package ie.ul.cs4297.linklab.repository

import ie.ul.cs4297.linklab.model.ClickEventSql
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ClickEventSqlRepository : JpaRepository<ClickEventSql, Long> {
    fun countByCode(code: String): Long

    @Query("SELECT COUNT(e) FROM ClickEventSql e")
    fun countAll(): Long
}
