package io.github.lumklar.sortrss.server.infrastructure.config.database

import io.github.lumklar.sortrss.server.infrastructure.config.database.DatabaseTypeDetector.isSQLite
import jakarta.persistence.EntityManagerFactory
import jakarta.persistence.Table
import org.slf4j.LoggerFactory
import org.springframework.aot.hint.MemberCategory
import org.springframework.aot.hint.RuntimeHints
import org.springframework.aot.hint.RuntimeHintsRegistrar
import org.springframework.aot.hint.TypeReference
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.ImportRuntimeHints
import org.springframework.stereotype.Component
import javax.sql.DataSource

/**
 * Hibernate 的 SQLite 社区方言不输出 UNIQUE 约束 DDL：
 * create table 语句里没有 unique 子句，也不会为 @Table(uniqueConstraints) /
 * @Table(indexes(unique = true)) 生成 create unique index（日志里只看到 drop constraint）。
 * 因此 SQLite 下所有业务唯一约束实际都是缺失的，去重只能靠应用层先查后写。
 *
 * 本初始化器在 Hibernate 完成建表后，从 JPA Metamodel 自动发现所有实体上声明的
 * @Table(uniqueConstraints) 与 @Table(indexes(unique = true))，用 SQLite 原生
 * CREATE UNIQUE INDEX 幂等补齐。新增或修改约束只需改实体注解，这里无需维护清单。
 *
 * 仅对 SQLite 生效；PostgreSQL / MySQL 下 Hibernate 会正常生成约束，无需介入。
 */
@Component
@ImportRuntimeHints(SqliteUniqueIndexInitializer.Hints::class)
class SqliteUniqueIndexInitializer(
    private val dataSource: DataSource,
    private val entityManagerFactory: EntityManagerFactory,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (!dataSource.isSQLite()) return

        val definitions = discoverUniqueKeys(entityManagerFactory.metamodel)
        dataSource.connection.use { conn ->
            conn.createStatement().use { statement ->
                definitions.forEach { (name, table, columns) ->
                    statement.executeUpdate(
                        "CREATE UNIQUE INDEX IF NOT EXISTS $name ON $table (${columns.joinToString(", ")})"
                    )
                }
            }
        }
        log.info("SQLite 业务唯一索引已就绪（{} 项）", definitions.size)
    }

    /**
     * 从 JPA Metamodel 拿到全部受管实体类，反射读取 @Table 上的两类唯一声明：
     *  - uniqueConstraints（可命名，未命名时生成稳定的 fallback 名）
     *  - indexes 中 unique = true 的项
     *
     * @EmbeddedId 复合主键不在此列——它们已由 PRIMARY KEY 天然保证唯一，
     * SQLite 会为主键自动创建 sqlite_autoindex。
     */
    private fun discoverUniqueKeys(metamodel: jakarta.persistence.metamodel.Metamodel): List<Definition> {
        val result = mutableListOf<Definition>()
        metamodel.entities.forEach { entity ->
            val javaType = entity.javaType
            val table = javaType.getAnnotation(Table::class.java) ?: return@forEach
            val tableName = table.name.ifBlank { javaType.simpleName }

            table.uniqueConstraints.forEach { constraint ->
                val columns = constraint.columnNames.toList()
                result += Definition(
                    name = constraint.name.ifBlank { "uk_${tableName}_${columns.joinToString("_")}" },
                    table = tableName,
                    columns = columns,
                )
            }
            table.indexes.filter { it.unique }.forEach { uniqueIndex ->
                result += Definition(
                    name = uniqueIndex.name,
                    table = tableName,
                    columns = uniqueIndex.columnList
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                )
            }
        }
        return result
    }

    private data class Definition(val name: String, val table: String, val columns: List<String>)

    /** native 镜像下反射读取实体类上的 @Table 注解需要注册其方法。 */
    class Hints : RuntimeHintsRegistrar {
        override fun registerHints(hints: RuntimeHints, classLoader: ClassLoader?) {
            hints.reflection().registerType(
                TypeReference.of(Table::class.java),
                MemberCategory.INVOKE_DECLARED_METHODS
            )
        }
    }

    private companion object {
        val log = LoggerFactory.getLogger(SqliteUniqueIndexInitializer::class.java)
    }
}
