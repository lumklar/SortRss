package io.github.lumklar.sortrss.common.domain.model.datasource

import io.github.lumklar.sortrss.common.domain.model.user.UserId
import io.github.lumklar.sortrss.common.domain.shared.ability.AccessKeyGenerator
import io.github.lumklar.sortrss.common.domain.shared.enums.DataSourceType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

private class StubAccessKeyGenerator(
    private var value: String = "key-1"
) : AccessKeyGenerator {
    var calls = 0
        private set

    override fun next(): String {
        calls++
        return value
    }

    fun setValue(next: String) {
        value = next
    }
}

private class StubConnectionDetails : DataSourceConnectionDetails {
    override val type: DataSourceType = DataSourceType.FEVER_API
    override val identityKey: String = "fever:http://example.com:user"
}

class DataSourceAccessKeyTest {

    private fun newDataSource(key: String) = DataSource.create(
        id = DataSourceId(Uuid.random()),
        userId = UserId(Uuid.random()),
        type = DataSourceType.FEVER_API,
        name = "test",
        connectionDetails = StubConnectionDetails(),
        accessKey = key
    )

    @Test
    fun `create keeps the issued access key`() {
        val ds = newDataSource("issued-key")
        assertEquals("issued-key", ds.accessKey)
    }

    @Test
    fun `ensureAccessKey signs only blank keys and never rotates`() {
        val generator = StubAccessKeyGenerator("key-1")
        val legacy = newDataSource("")

        assertTrue(legacy.ensureAccessKey(generator))
        assertEquals("key-1", legacy.accessKey)
        assertEquals(1, generator.calls)

        // 再次调用不再签发，已有凭证保持不变（D14）
        generator.setValue("key-2")
        assertFalse(legacy.ensureAccessKey(generator))
        assertEquals("key-1", legacy.accessKey)
        assertEquals(1, generator.calls)
    }
}
