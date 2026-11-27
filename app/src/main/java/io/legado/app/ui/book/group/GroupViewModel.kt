package io.legado.app.ui.book.group

import android.app.Application
import io.legado.app.base.BaseViewModel
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookGroup

class GroupViewModel(
    application: Application,
) : BaseViewModel(application) {
    fun upGroup(
        vararg bookGroup: BookGroup,
        finally: (() -> Unit)? = null,
    ) {
        execute {
            appDb.bookGroupDao.update(*bookGroup)
        }.onFinally {
            finally?.invoke()
        }
    }

    /**
     * 分组选择弹窗拖动排序保存：写库前重新读取最新分组对象，仅按拖动结果重排 order，
     * 不整行覆盖旧对象（防 show 等字段回退）。弹窗列表只含用户分组（groupId>=0），
     * order 从弹窗外分组（特殊分组）最大 order 之后接排，保证全局唯一
     */
    fun upGroupOrder(groups: List<BookGroup>) {
        execute {
            val latest = appDb.bookGroupDao.all.associateBy { it.groupId }
            val groupIds = groups.mapTo(mutableSetOf()) { it.groupId }
            val base =
                latest.entries
                    .filter { it.key !in groupIds }
                    .maxOfOrNull { it.value.order } ?: 0
            appDb.bookGroupDao.update(
                *groups.mapIndexedNotNull { index, group ->
                    latest[group.groupId]?.copy(order = base + index + 1)
                }.toTypedArray(),
            )
        }
    }

    fun addGroup(
        groupName: String,
        bookSort: Int,
        enableRefresh: Boolean,
        cover: String?,
        finally: () -> Unit,
    ) {
        execute {
            val groupId = appDb.bookGroupDao.getUnusedId()
            val bookGroup =
                BookGroup(
                    groupId = groupId,
                    groupName = groupName,
                    cover = cover,
                    bookSort = bookSort,
                    enableRefresh = enableRefresh,
                    order = appDb.bookGroupDao.maxOrder.plus(1),
                )
            appDb.bookGroupDao.getByID(groupId) ?: appDb.bookDao.removeGroup(groupId)
            appDb.bookGroupDao.insert(bookGroup)
        }.onFinally {
            finally()
        }
    }

    fun delGroup(
        bookGroup: BookGroup,
        finally: () -> Unit,
    ) {
        execute {
            appDb.bookGroupDao.delete(bookGroup)
            appDb.bookDao.removeGroup(bookGroup.groupId)
        }.onFinally {
            finally()
        }
    }
}
