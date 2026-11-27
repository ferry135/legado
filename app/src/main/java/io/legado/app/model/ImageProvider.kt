package io.legado.app.model

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Size
import androidx.collection.LruCache
import io.legado.app.R
import io.legado.app.constant.AppLog.putDebug
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.isEpub
import io.legado.app.help.book.isMobi
import io.legado.app.help.book.isPdf
import io.legado.app.help.config.AppConfig
import io.legado.app.model.localBook.EpubFile
import io.legado.app.model.localBook.MobiFile
import io.legado.app.model.localBook.PdfFile
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.FileUtils
import io.legado.app.utils.SvgUtils
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object ImageProvider {
    private val errorBitmap: Bitmap by lazy {
        BitmapFactory.decodeResource(appCtx.resources, R.drawable.image_loading_error)
    }

    /**
     * 缓存bitmap LruCache实现
     * filePath bitmap
     */
    private const val M = 1024 * 1024
    val cacheSize: Int
        get() {
            if (AppConfig.bitmapCacheSize <= 0 || AppConfig.bitmapCacheSize >= 2048) {
                AppConfig.bitmapCacheSize = 50
            }
            return AppConfig.bitmapCacheSize * M
        }

    val bitmapLruCache = BitmapLruCache()

    class BitmapLruCache : LruCache<String, Bitmap>(cacheSize) {
        private var removeCount = 0

        /** 正在绘制的 bitmap，绘制期间不回收 */
        private val pinned = HashSet<Bitmap>()

        /** 淘汰时仍被绘制持有，等待 unpin 后再回收 */
        private val pendingRecycle = HashSet<Bitmap>()

        val count get() = putCount() + createCount() - evictionCount() - removeCount

        override fun sizeOf(
            key: String,
            value: Bitmap,
        ): Int = value.byteCount

        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: Bitmap,
            newValue: Bitmap?,
        ) {
            if (!evicted) {
                synchronized(this) {
                    removeCount++
                }
            }
            // 错误图片不能释放,占位用,防止一直重复获取图片
            if (oldValue != errorBitmap) {
                val recycleNow =
                    synchronized(this) {
                        if (oldValue in pinned) {
                            pendingRecycle.add(oldValue)
                            false
                        } else {
                            true
                        }
                    }
                if (recycleNow) {
                    oldValue.recycle()
                }
            }
        }

        /**
         * 取图并在绘制期间锁定，防止绘制中 bitmap 被淘汰线程回收导致崩溃
         */
        fun getAndPin(key: String): Bitmap? {
            synchronized(this) {
                val bitmap = get(key) ?: return null
                if (bitmap.isRecycled) {
                    remove(key)
                    return null
                }
                pinned.add(bitmap)
                return bitmap
            }
        }

        fun pin(bitmap: Bitmap) {
            synchronized(this) {
                if (!bitmap.isRecycled) {
                    pinned.add(bitmap)
                }
            }
        }

        fun unpin(bitmap: Bitmap) {
            val recycle =
                synchronized(this) {
                    pinned.remove(bitmap) && pendingRecycle.remove(bitmap)
                }
            if (recycle) {
                bitmap.recycle()
            }
        }
    }

    fun put(
        key: String,
        bitmap: Bitmap,
    ) {
        ensureLruCacheSize(bitmap)
        bitmapLruCache.put(key, bitmap)
    }

    fun get(key: String): Bitmap? = bitmapLruCache[key]

    fun remove(key: String): Bitmap? = bitmapLruCache.remove(key)

    private fun getNotRecycled(key: String): Bitmap? {
        val bitmap = bitmapLruCache[key] ?: return null
        if (bitmap.isRecycled) {
            bitmapLruCache.remove(key)
            return null
        }
        return bitmap
    }

    private fun ensureLruCacheSize(bitmap: Bitmap) {
        val lruMaxSize = bitmapLruCache.maxSize()
        val lruSize = bitmapLruCache.size()
        val byteCount = bitmap.byteCount
        val size =
            if (byteCount > lruMaxSize) {
                min(256 * M, (byteCount * 1.3).toInt())
            } else if (lruSize + byteCount > lruMaxSize && bitmapLruCache.count < 5) {
                min(256 * M, (lruSize + byteCount * 1.3).toInt())
            } else {
                lruMaxSize
            }
        if (size > lruMaxSize) {
            bitmapLruCache.resize(size)
        }
    }

    /**
     * 正文 img 标签里的本地绝对路径（如 /sdcard/a.png）规整为 file:// URI，
     * 使正文加载与预览（Glide 可直接加载本地文件）行为一致
     */
    fun normalizeLocalPath(src: String): String {
        val path = src.trim()
        return if (path.startsWith("/") && !path.startsWith("//")) {
            "file://$path"
        } else {
            src
        }
    }

    /**
     *缓存网络图片和epub图片
     */
    suspend fun cacheImage(
        book: Book,
        src: String,
        bookSource: BookSource?,
    ): File {
        return withContext(IO) {
            val vFile = BookHelp.getImage(book, src)
            if (!BookHelp.isImageExist(book, src)) {
                val inputStream =
                    when {
                        book.isEpub -> EpubFile.getImage(book, src)
                        book.isPdf -> PdfFile.getImage(book, src)
                        book.isMobi -> MobiFile.getImage(book, src)
                        src.startsWith("file://") -> {
                            // 本地图片：直接复制文件，不走网络下载
                            File(src.removePrefix("file://"))
                                .takeIf { it.isFile }?.inputStream()
                        }
                        else -> {
                            BookHelp.saveImage(bookSource, book, src)
                            null
                        }
                    }
                inputStream?.use { input ->
                    val newFile = FileUtils.createFileIfNotExist(vFile.absolutePath)
                    FileOutputStream(newFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            return@withContext vFile
        }
    }

    /**
     *获取图片宽度高度信息
     */
    suspend fun getImageSize(
        book: Book,
        src: String,
        bookSource: BookSource?,
    ): Size {
        val file = cacheImage(book, src, bookSource)
        val op = BitmapFactory.Options()
        // inJustDecodeBounds如果设置为true,仅仅返回图片实际的宽和高,宽和高是赋值给opts.outWidth,opts.outHeight;
        op.inJustDecodeBounds = true
        BitmapFactory.decodeFile(file.absolutePath, op)
        if (op.outWidth < 1 && op.outHeight < 1) {
            // svg size
            val size = SvgUtils.getSize(file.absolutePath)
            if (size != null) return size
            putDebug("ImageProvider: $src Unsupported image type")
            // file.delete() 重复下载
            return Size(errorBitmap.width, errorBitmap.height)
        }
        return Size(op.outWidth, op.outHeight)
    }

    /**
     *获取bitmap 使用LruCache缓存
     */
    fun getImage(
        book: Book,
        src: String,
        width: Int,
        height: Int? = null,
    ): Bitmap {
        // src为空白时 可能被净化替换掉了 或者规则失效
        if (book.getUseReplaceRule() && src.isBlank()) {
            book.setUseReplaceRule(false)
            appCtx.toastOnUi(R.string.error_image_url_empty)
        }
        val vFile = BookHelp.getImage(book, src)
        if (!vFile.exists()) return errorBitmap
        // epub文件提供图片链接是相对链接，同时阅读多个epub文件，缓存命中错误
        // bitmapLruCache的key同一改成缓存文件的路径
        val cacheBitmap = getNotRecycled(vFile.absolutePath)
        if (cacheBitmap != null) return cacheBitmap
        return kotlin
            .runCatching {
                val bitmap =
                    BitmapUtils.decodeBitmap(vFile.absolutePath, width, height)
                        ?: SvgUtils.createBitmap(vFile.absolutePath, width, height)
                        ?: throw NoStackTraceException(appCtx.getString(R.string.error_decode_bitmap))
                put(vFile.absolutePath, bitmap)
                bitmap
            }.onFailure {
                // 错误图片占位,防止重复获取
                put(vFile.absolutePath, errorBitmap)
            }.getOrDefault(errorBitmap)
    }

    /**
     * 获取用于绘制的 bitmap，绘制期间锁定避免被淘汰回收
     * 用完必须调用 bitmapLruCache.unpin(bitmap)
     */
    fun getImageAndPin(
        book: Book,
        src: String,
        width: Int,
        height: Int? = null,
    ): Bitmap {
        val vFile = BookHelp.getImage(book, src)
        if (!vFile.exists()) return errorBitmap
        bitmapLruCache.getAndPin(vFile.absolutePath)?.let { return it }
        val bitmap = getImage(book, src, width, height)
        bitmapLruCache.pin(bitmap)
        if (bitmap.isRecycled) {
            // 极小概率：解码完成到 pin 之间被淘汰回收，重试一次
            bitmapLruCache.getAndPin(vFile.absolutePath)?.let { return it }
        }
        return bitmap
    }

    fun clear() {
        bitmapLruCache.evictAll()
    }
}
