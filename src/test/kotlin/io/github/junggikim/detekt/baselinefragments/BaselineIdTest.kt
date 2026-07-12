package io.github.junggikim.detekt.baselinefragments

import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class BaselineIdTest {

    @Test
    fun `uses detekt's rule ID file name and entity signature format`() {
        val id = BaselineId.of(
            ruleId = "complexity:LongMethod",
            path = Path.of("src/main/kotlin/example/Example.kt"),
            signature = "Example${'$'}execute()",
        )

        assertEquals("complexity:LongMethod:Example.kt:Example${'$'}execute()", id)
    }
}
