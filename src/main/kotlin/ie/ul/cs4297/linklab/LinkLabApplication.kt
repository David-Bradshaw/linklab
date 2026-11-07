package ie.ul.cs4297.linklab

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling  // Required for StreamProcessor @Scheduled — Optional Task 3
class LinkLabApplication

fun main(args: Array<String>) {
    runApplication<LinkLabApplication>(*args)
}
