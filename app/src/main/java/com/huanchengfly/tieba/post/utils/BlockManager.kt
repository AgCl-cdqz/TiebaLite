package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Block.Companion.getKeywords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.CopyOnWriteArrayList
import java.util.regex.Pattern

object BlockManager {
    private val blockList: CopyOnWriteArrayList<Block> = CopyOnWriteArrayList()

    private val _blockListVersion = MutableStateFlow(0)
    val blockListVersion: StateFlow<Int> = _blockListVersion.asStateFlow()

    val blackList: List<Block>
        get() = blockList.filter { it.category == Block.CATEGORY_BLACK_LIST }

    val keywordBlockList: List<Block>
        get() = blackList.filter { it.type == Block.TYPE_KEYWORD }

    val userBlockList: List<Block>
        get() = blackList.filter { it.type == Block.TYPE_USER }

    private fun findExistingUserBlock(block: Block): Block? {
        if (block.type != Block.TYPE_USER || block.category != Block.CATEGORY_BLACK_LIST) {
            return null
        }
        val normalizedUid = block.uid?.trim().orEmpty()
        val normalizedUsername = block.username?.trim().orEmpty()
        return userBlockList.firstOrNull { existing ->
            (normalizedUid.isNotEmpty() && existing.uid?.trim() == normalizedUid) ||
                (normalizedUid.isEmpty() && normalizedUsername.isNotEmpty() && existing.username?.trim() == normalizedUsername)
        }
    }

    suspend fun addBlock(block: Block): Block {
        findExistingUserBlock(block)?.let { return it }
        val id = DatabaseUtil.insertBlock(block)
        val savedBlock = block.copy(id = id)
        blockList.add(savedBlock)
        _blockListVersion.value += 1
        return savedBlock
    }

    fun addBlockAsync(
        block: Block,
        callback: ((Boolean) -> Unit)? = null,
    ) {
        GlobalScope.launch(Dispatchers.IO) {
            if (findExistingUserBlock(block) != null) {
                if (callback != null) {
                    withContext(Dispatchers.Main) { callback.invoke(true) }
                }
                return@launch
            }
            val id = DatabaseUtil.insertBlock(block)
            val savedBlock = block.copy(id = id)
            blockList.add(savedBlock)
            _blockListVersion.value += 1
            if (callback != null) {
                withContext(Dispatchers.Main) { callback.invoke(true) }
            }
        }
    }

    suspend fun removeBlock(id: Long) {
        DatabaseUtil.deleteBlockById(id)
        blockList.removeAll { it.id == id }
        _blockListVersion.value += 1
    }

    suspend fun init() {
        blockList.clear()
        blockList.addAll(DatabaseUtil.getAllBlocks())
        _blockListVersion.value += 1
    }

    fun shouldBlock(content: String): Boolean {
        return keywordBlockList.any { block ->
            block.getKeywords().any { keyword ->
                if (keyword.isEmpty()) {
                    false
                } else if (block.isRegex) {
                    try {
                        Pattern.compile(keyword).matcher(content).find()
                    } catch (_: Exception) {
                        false
                    }
                } else {
                    content.contains(keyword)
                }
            }
        }
    }

    fun shouldBlock(
        userId: Long = 0L,
        userName: String? = null,
        nameShow: String? = null,
        tiebaUid: String? = null,
    ): Boolean {
        val uidStr = userId.takeIf { it > 0L }?.toString()
        val tiebaUidStr = tiebaUid?.trim()?.takeIf { it.isNotEmpty() }
        val nameStr = userName?.trim()?.takeIf { it.isNotEmpty() }
        val nameShowStr = nameShow?.trim()?.takeIf { it.isNotEmpty() }
        return userBlockList.any { block ->
            val blockUid = block.uid?.trim()?.takeIf { it.isNotEmpty() }
            val blockUsername = block.username?.trim()?.takeIf { it.isNotEmpty() }
            val uidMatched = blockUid != null && (blockUid == uidStr || blockUid == tiebaUidStr)
            val nameMatched = blockUsername != null && (blockUsername == nameStr || blockUsername == nameShowStr)
            uidMatched || nameMatched
        }
    }

    fun isUserBlocked(user: User?): Boolean {
        if (user == null) return false
        return shouldBlock(
            userId = user.id,
            userName = user.name,
            nameShow = user.nameShow,
            tiebaUid = user.tieba_uid,
        )
    }

    fun ThreadInfo.shouldBlock(): Boolean =
        shouldBlock(title) || shouldBlock(abstractText) || shouldBlock(
            userId = authorId.takeIf { it > 0L } ?: (author?.id ?: 0L),
            userName = author?.name,
            nameShow = author?.nameShow,
            tiebaUid = author?.tieba_uid,
        )

    fun Post.shouldBlock(): Boolean =
        shouldBlock(content.plainText) || shouldBlock(
            userId = author_id.takeIf { it > 0L } ?: (author?.id ?: 0L),
            userName = author?.name,
            nameShow = author?.nameShow,
            tiebaUid = author?.tieba_uid,
        )

    fun SubPostList.shouldBlock(): Boolean =
        shouldBlock(content.plainText) || shouldBlock(
            userId = author_id.takeIf { it > 0L } ?: (author?.id ?: 0L),
            userName = author?.name,
            nameShow = author?.nameShow,
            tiebaUid = author?.tieba_uid,
        )

    fun MessageListBean.MessageInfoBean.shouldBlock(): Boolean =
        shouldBlock(content.orEmpty()) || shouldBlock(
            userId = this.replyer?.id?.toLongOrNull() ?: 0L,
            userName = this.replyer?.name,
            nameShow = this.replyer?.nameShow,
        )
}
