package chepd.services

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import pt.isel.chepd.domain.Sha256TokenEncoder
import pt.isel.chepd.domain.UsersDomainConfig
import pt.isel.chepd.mem.TransactionManagerInMem
import pt.isel.chepd.services.event.EventNotificationsService
import java.time.Clock
import java.time.Duration

@Configuration
@ComponentScan("chepd")
open class TestConfiguration {
    @Bean
    open fun eventNotificationsService() = EventNotificationsService()

    @Bean
    open fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    open fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    open fun clock(): Clock = Clock.systemUTC()

    @Bean
    open fun trxManager() = TransactionManagerInMem()

    @Bean
    open fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSizeInBytes = 256 / 8,
            tokenTtl = Duration.ofHours(24),
            tokenRollingTtl = Duration.ofHours(1),
            maxTokensPerUser = 3,
        )
}
