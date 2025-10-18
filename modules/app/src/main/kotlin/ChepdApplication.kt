package chepd.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class ChepdApplication

fun main(args: Array<String>) {
    runApplication<ChepdApplication>(*args)
}
