package chepd.host.pt.isel.chepd.app

import chepd.domain.pt.isel.chepd.domain.Sha256TokenEncoder
import chepd.domain.pt.isel.chepd.domain.UsersDomainConfig
import pt.isel.chepd.repository.TransactionManager
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.TransactionManagerJdbi
import chepd.repositoryJdbi.pt.isel.chepd.jdbi.utils.Environment
import pt.isel.chepd.jdbi.utils.configureWithAppRequirements
import chepd.repositoryMem.pt.isel.chepd.mem.TransactionManagerInMem
import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Profile
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Clock
import java.time.Duration

@SpringBootApplication(scanBasePackages = ["middleware"])
class ChepdApplication {
    @Bean
    fun jdbi() =
        Jdbi
            .create(
                PGSimpleDataSource().apply {
                    setURL(Environment.getDbUrl())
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
