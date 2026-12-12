/**
 * CoverColorArgbTest.kt — 封面色值转换单元测试（feature:bookshelf）
 *
 * 职责：回归防护——coverColor 是"普通 ARGB 十六进制的宽整数"，
 * 转换必须只取低 32 位；若有人改回 Color.toArgb(long) / toColorInt()
 * 这类"扩展色彩空间 long"API，高位被误读为 ColorSpace ID 导致
 * IllegalArgumentException 崩溃，本测试用高位污染样本锁死该行为。
 */
package com.hfcypm.reader.feature.bookshelf

import org.junit.Assert.assertEquals
import org.junit.Test

/** 封面色值转换的回归测试。 */
class CoverColorArgbTest {

    @Test
    fun `plain ARGB hex keeps its exact bit pattern`() {
        // 预置书调色板的典型值：0xFF3F5968 → 低 32 位原样保留
        assertEquals(0xFF3F5968.toInt(), coverColorArgb(0xFF3F5968L))
    }

    @Test
    fun `high bits are truncated and never treated as a color space id`() {
        // 高 32 位有污染的样本：Color.toArgb(long) 会把高位当 ColorSpace ID
        // 解析而崩溃（Invalid ID）；正确行为是仅取低 32 位。
        assertEquals(0x7A5C48, coverColorArgb(0x1234_0000_007A_5C48L))
    }

    @Test
    fun `zero and palette values convert deterministically`() {
        assertEquals(0, coverColorArgb(0L))
        // 含 alpha 的调色板值：低 32 位（含 0xFF alpha）原样保留
        assertEquals(0xFF2F5D7C.toInt(), coverColorArgb(0xFF2F5D7CL))
    }
}
