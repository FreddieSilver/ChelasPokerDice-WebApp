package chepd.http

import chepd.domain.pt.isel.chepd.domain.Sha256TokenEncoder
import chepd.domain.pt.isel.chepd.domain.UsersDomainConfig
import chepd.repositoryMem.pt.isel.chepd.mem.TransactionManagerInMem
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.Clock
import java.time.Duration


@Configuration
@ComponentScan("chepd")
class TestConfig {

    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun trxManager() = TransactionManagerInMem()

    @Bean
    fun usersDomainConfig(): UsersDomainConfig =
        UsersDomainConfig(
            tokenSizeInBytes = 256 / 8,
            tokenTtl = Duration.ofHours(24),
            tokenRollingTtl = Duration.ofHours(1),
            maxTokensPerUser = 3
        )
}