package app.muka.project.kquickjs

import app.muka.project.kquickjs.memory.Memory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class MemoryTest {
    
    @Test
    fun testMemoryBasics() {
        val mem = Memory(1024)
        
        mem.putU8(0, 0x42)
        assertEquals(0x42, mem.getU8(0))
        
        mem.putU16(2, 0x1234)
        assertEquals(0x1234, mem.getU16(2))
        
        mem.putU32(4, 0xDEADBEEF)
        assertEquals(0xDEADBEEFL, mem.getU32(4))
        
        mem.putU64(8, 0x0123456789ABCDEF)
        assertEquals(0x0123456789ABCDEF, mem.getU64(8))
    }
    
    @Test
    fun testFloat64() {
        val mem = Memory(1024)
        
        val d = 3.14159265358979
        mem.putFloat64(0, d)
        assertEquals(d, mem.getFloat64(0), 1e-15)
        
        mem.putFloat64(8, -0.0)
        assertEquals(-0.0, mem.getFloat64(8))
        
        mem.putFloat64(16, Double.NaN)
        assertTrue(mem.getFloat64(16).isNaN())
    }
    
    @Test
    fun testJSValue() {
        val mem = Memory(1024)
        
        mem.putJSValue(0, JS_NULL)
        assertEquals(JS_NULL, mem.getJSValue(0))
        
        mem.putJSValue(8, JS_NewShortInt(42))
        assertEquals(JS_NewShortInt(42), mem.getJSValue(8))
    }
    
    @Test
    fun testAlignment() {
        val mem = Memory(1024)
        
        assertEquals(0, mem.align(0, 8))
        assertEquals(8, mem.align(1, 8))
        assertEquals(8, mem.align(7, 8))
        assertEquals(16, mem.align(9, 8))
        assertEquals(16, mem.align(16, 8))
    }
    
    @Test
    fun testString() {
        val mem = Memory(1024)

        val str = "Hello, World!"
        val len = mem.putString(0, str)
        assertEquals(str, mem.getString(0))
        assertTrue(len > str.length)
    }

    /** 逐字符比对并给出首个差异码点的失败证据（便于定位乱码形态） */
    private fun assertCharsEqual(expected: String, actual: String, what: String) {
        if (expected == actual) return
        val n = minOf(expected.length, actual.length)
        for (i in 0 until n) {
            val e = expected[i]
            val a = actual[i]
            if (e != a) {
                fail("$what 第 $i 个字符不等：期望 U+${e.code.toString(16)}（'$e'），" +
                     "实际 U+${a.code.toString(16)}（'$a'）；期望长度 ${expected.length}，实际长度 ${actual.length}")
            }
        }
        fail("$what 长度不等：期望 ${expected.length}，实际 ${actual.length}")
    }

    @Test
    fun testStringUtf8RoundTrip() {
        val mem = Memory(4096)

        /* 全角标点相邻对「！（」是本次事故的回归关键：U+FF09 的低 8 位
         * 恰为 0x09（TAB），单字节展宽读取会把中文串退化为 U+FF80–U+FFFF
         * 乱码段。emoji 覆盖 4 字节 UTF-8（UTF-16 代理对），控制字符覆盖
         * 1 字节原样往返，混合串覆盖多字节与 ASCII 交错布局。 */
        val cases = listOf(
            "统计一下！（质量部）",
            "你好,KQuickJS",
            "全角！？（：）；、。「」『』",
            "emoji 🚀🎉 与 𝕏𝕐 数学字母",
            "控制\t字符\n与\u000B\u001B混合",
            "混合 ASCII with 中文！And emoji 🌏."
        )
        var offset = 0
        for (str in cases) {
            val len = mem.putString(offset, str)
            assertCharsEqual(str, mem.getString(offset), "putString→getString 往返失配")
            /* NUL 截断语义：连续布放的串互不越界 */
            if (offset > 0) {
                assertCharsEqual(
                    cases.first(), mem.getString(0),
                    "前序串被后续写入破坏"
                )
            }
            offset += len + 16
        }

        /* maxLength 按解码后的字符数截断（与历史语义一致） */
        assertCharsEqual("统计", mem.getString(0, 2), "maxLength 字符截断")
    }
}
