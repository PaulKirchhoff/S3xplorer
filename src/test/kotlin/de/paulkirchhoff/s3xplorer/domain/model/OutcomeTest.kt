package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class OutcomeTest {

    @Test
    fun `Ok holds the value`() {
        val ok: Outcome<Int, String> = Outcome.ok(42)
        assertEquals(Outcome.Ok(42), ok)
    }

    @Test
    fun `Err holds the error`() {
        val err: Outcome<Int, String> = Outcome.err("boom")
        assertEquals(Outcome.Err("boom"), err)
    }

    @Test
    fun `fold selects the Ok branch`() {
        val ok: Outcome<Int, String> = Outcome.ok(7)
        val result = ok.fold(onOk = { it * 2 }, onErr = { -1 })
        assertEquals(14, result)
    }

    @Test
    fun `fold selects the Err branch`() {
        val err: Outcome<Int, String> = Outcome.err("bad")
        val result = err.fold(onOk = { it.toString() }, onErr = { "err:$it" })
        assertEquals("err:bad", result)
    }

    @Test
    fun `map transforms the Ok value`() {
        val ok: Outcome<Int, String> = Outcome.ok(3)
        val mapped = ok.map { it + 1 }
        assertEquals(Outcome.Ok(4), mapped)
    }

    @Test
    fun `map leaves Err unchanged`() {
        val original: Outcome<Int, String> = Outcome.err("nope")
        val mapped = original.map { it + 1 }
        assertSame(original, mapped)
    }

    @Test
    fun `flatMap chains on Ok`() {
        val ok: Outcome<Int, String> = Outcome.ok(3)
        val chained = ok.flatMap { Outcome.ok(it * 10) }
        assertEquals(Outcome.Ok(30), chained)
    }

    @Test
    fun `flatMap short-circuits on Err`() {
        val original: Outcome<Int, String> = Outcome.err("stop")
        val chained: Outcome<Int, String> = original.flatMap { Outcome.ok(it * 10) }
        assertSame(original, chained)
    }
}
