package chepd.repositoryJdbi.utils

import chepd.domain.User
import chepd.repositoryJdbi.mapper.EmailMapper
import chepd.repositoryJdbi.mapper.NameMapper
import org.jdbi.v3.core.Jdbi
import org.jdbi.v3.core.argument.Argument
import org.jdbi.v3.core.argument.ArgumentFactory
import org.jdbi.v3.core.config.ConfigRegistry
import org.jdbi.v3.core.kotlin.KotlinPlugin
import org.jdbi.v3.postgres.PostgresPlugin
import org.jdbi.v3.core.mapper.reflect.ConstructorMapper
import pt.isel.mapper.PasswordValidationInfoMapper
import pt.isel.mapper.TokenValidationInfoMapper
import java.lang.reflect.Modifier
import java.lang.reflect.Type
import java.util.*

import java.time.Instant
import java.util.*

fun Jdbi.configureWithAppRequirements(): Jdbi {
    // install plugins first
    this.installPlugin(KotlinPlugin())
    this.installPlugin(PostgresPlugin())

    // register the domain-value argument factory so value objects bind as strings
    this.registerArgument(DomainValueArgumentFactory())
    this.registerColumnMapper(NameMapper())
    this.registerColumnMapper(EmailMapper())
    this.registerColumnMapper(PasswordValidationInfoMapper())
    this.registerColumnMapper(TokenValidationInfoMapper())

    // example: register constructor mapper for User (adjust as needed)
    this.registerRowMapper(ConstructorMapper.factory(User::class.java))

    return this
}

class DomainValueArgumentFactory : ArgumentFactory {
    override fun build(type: Type?, value: Any?, config: ConfigRegistry?): Optional<Argument> {
        if (value == null) return Optional.empty()

        val cls = value.javaClass
        if (!cls.packageName.startsWith("chepd.domain")) return Optional.empty()

        val fields = cls.declaredFields.filter { f ->
            !Modifier.isStatic(f.modifiers) && !f.isSynthetic
        }

        if (fields.size != 1) return Optional.empty()
        val field = fields[0]
        if (field.type != String::class.java) return Optional.empty()

        field.isAccessible = true
        val str = field.get(value) as? String ?: return Optional.empty()

        return Optional.of(Argument { position, statement, _ ->
            statement.setString(position, str)
        })
    }
}