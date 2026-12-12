/**
 * PdfPageRenderer.kt — PDF 影印页渲染器（core:reader）
 *
 * 职责：把扫描版 PDF 的单页渲染为位图，供阅读页影印页模式逐页显示。
 * 内部按文件缓存 [PDDocument]；渲染应在调用方的 IO 线程执行，
 * 用完调 [close] 释放文档。pdfbox 依赖为 implementation，故封装在
 * core:reader 内部，feature 层只依赖本类。
 */
package com.hfcypm.reader.core.reader

import android.content.Context
import android.graphics.Bitmap
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.rendering.PDFRenderer
import java.io.File

/** 扫描版 PDF 的按页位图渲染器（一页一图）。 */
class PdfPageRenderer(context: Context) {

    /** 应用上下文（pdfbox 资源初始化需要）。 */
    private val appContext = context.applicationContext

    /** 已打开的文档及其路径（同一本书内换页不重复打开）。 */
    private var document: PDDocument? = null
    private var documentPath: String? = null

    /**
     * 渲染 [file] 的第 [pageNumber] 页（1 起），位图宽约 [targetWidth] 像素。
     * 页码越界或渲染失败返回 null。
     */
    @Synchronized
    fun renderPage(file: File, pageNumber: Int, targetWidth: Int): Bitmap? {
        return runCatching {
            PDFBoxResourceLoader.init(appContext)
            val doc = if (documentPath == file.absolutePath && document != null) {
                document!!
            } else {
                document?.close()
                PDDocument.load(file).also {
                    document = it
                    documentPath = file.absolutePath
                }
            }
            if (pageNumber !in 1..doc.numberOfPages) return null
            // 以目标像素宽换算缩放（PDF 默认 72dpi，A4 约 595pt 宽）
            val mediaBox = doc.getPage(pageNumber - 1).mediaBox
            val scale = (targetWidth.coerceAtLeast(1) / mediaBox.width().coerceAtLeast(1f))
                .coerceIn(0.4f, 4f)
            PDFRenderer(doc).renderImage(pageNumber - 1, scale)
        }.getOrNull()
    }

    /** 释放文档资源。 */
    @Synchronized
    fun close() {
        runCatching { document?.close() }
        document = null
        documentPath = null
    }
}
