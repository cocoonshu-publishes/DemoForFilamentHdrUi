package com.kmpabilities.business.exampleprovider

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.kmpabilities.foundation.logger.Logger

/**
 * ContentProvider 类业务模块示例。
 *
 * 仅演示模块布局，方法以最小实现返回。真实业务里可以在 query/insert 中
 * 通过 [com.kmpabilities.foundation.libabilities.registry.AbilityRegistry] 拉起能力做读写。
 *
 * 业务隔离：本模块仅依赖 :framework:abilityapi 与 :foundation:* —— 满足白名单约束。
 */
class ExampleProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        Logger.i(TAG, "ExampleProvider onCreate")
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = MatrixCursor(arrayOf("id", "title")).apply {
        addRow(arrayOf<Any?>("demo", "Hello from ExampleProvider"))
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.kmpabilities.example"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private companion object {
        const val TAG = "ExampleProvider"
    }
}
