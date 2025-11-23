package pt.isel.chepd.app

import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Profile
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import pt.isel.chepd.domain.Sha256TokenEncoder
import pt.isel.chepd.domain.UsersDomainConfig
import pt.isel.chepd.jdbi.TransactionManagerJdbi
import pt.isel.chepd.jdbi.utils.configureWithAppRequirements
import pt.isel.chepd.mem.TransactionManagerInMem
import pt.isel.chepd.repository.TransactionManager
import java.time.Clock
import java.time.Duration

@SpringBootApplication(scanBasePackages = ["pt.isel.chepd"])
class ChepdApplication {

    @Value("\${spring.datasource.url}")
    private lateinit var dbUrl: String

    @Value("\${spring.datasource.username}")
    private lateinit var dbUsername: String

    @Value("\${spring.datasource.password}")
    private lateinit var dbPassword: String
    @Bean
    fun jdbi() =
        Jdbi
            .create(
                PGSimpleDataSource().apply {
                    setUrl(dbUrl)
                    user = dbUsername
                    password = dbPassword
                },
            ).configureWithAppRequirements()

    @Bean
    @Profile("jdbi")
    fun trxManagerJdbi(jdbi: Jdbi): TransactionManagerJdbi = TransactionManagerJdbi(jdbi)

    @Bean
    @Profile("mem")
    fun trxManagerInMem(): TransactionManager = TransactionManagerInMem()

    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    fun clock(): Clock = Clock.systemUTC()



    @Bean
    fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSizeInBytes = 256 / 8,
            tokenTtl = Duration.ofHours(24),
            tokenRollingTtl = Duration.ofHours(1),
            maxTokensPerUser = 3,
        )
}

fun main(args: Array<String>) {
    runApplication<ChepdApplication>(*args)
}
