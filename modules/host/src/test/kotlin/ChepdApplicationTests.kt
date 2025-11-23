package chepd.host

import org.hibernate.validator.internal.util.Contracts.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext

@SpringBootTest
class ChepdApplicationTests {

    @Autowired
    lateinit var ctx: ApplicationContext

    @Test
    fun contextLoads() {
    }

    @Test
    fun essentialBeansArePresent() {
        val passwordEncoder = ctx.getBean("passwordEncoder")
        assertNotNull(passwordEncoder)

        val tokenEncoder = ctx.getBean("tokenEncoder")
        assertNotNull(tokenEncoder)

        val clock = ctx.getBean("clock")
        assertNotNull(clock)

        val usersCfg = ctx.getBean("usersDomainConfig")
        assertNotNull(usersCfg)
    }
}
