package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Checkbox
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Block
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eygraber.compose.placeholder.material.placeholder
import com.google.gson.reflect.TypeToken
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.main.BottomNavigationDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.GsonUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination
@Composable
fun BlockListPage(
    viewModel: BlockListViewModel = pageViewModel<BlockListUiIntent, BlockListViewModel>(
        listOf(BlockListUiIntent.Load)
    ),
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val keywordDialogState = rememberDialogState()
    val userDialogState = rememberDialogState()
    var isRegex by remember { mutableStateOf(false) }

    PromptDialog(
        onConfirm = {
            if (it.isNotBlank()) {
                viewModel.send(
                    BlockListUiIntent.AddKeyword(
                        keywords = if (isRegex) listOf(it) else it.split(" ").filter { kw -> kw.isNotBlank() },
                        isRegex = isRegex
                    )
                )
            }
            isRegex = false
        },
        dialogState = keywordDialogState,
        title = {
            Text(text = stringResource(id = R.string.title_add_block_keyword))
        }
    ) {
        Column {
            Text(text = stringResource(id = R.string.tip_add_block))
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isRegex,
                    onCheckedChange = { isRegex = it }
                )
                Text(text = "作为正则表达式")
            }
        }
    }

    var inputUid by remember { mutableStateOf("") }
    var inputUsername by remember { mutableStateOf("") }
    LaunchedEffect(userDialogState.show) {
        if (userDialogState.show) {
            inputUid = ""
            inputUsername = ""
        }
    }
    Dialog(
        dialogState = userDialogState,
        title = {
            Text(text = stringResource(id = R.string.title_add_block_user))
        },
        buttons = {
            DialogPositiveButton(
                text = stringResource(id = R.string.button_sure_default),
                onClick = {
                    val trimmedUid = inputUid.trim()
                    if (trimmedUid.isEmpty()) {
                        context.toastShort(R.string.toast_block_user_uid_empty)
                    } else {
                        viewModel.send(
                            BlockListUiIntent.AddUser(
                                uid = trimmedUid,
                                username = inputUsername.trim().ifBlank { null }
                            )
                        )
                    }
                }
            )
            DialogNegativeButton(text = stringResource(id = R.string.button_cancel))
        }
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(id = R.string.tip_add_block_user),
                style = MaterialTheme.typography.body2
            )
            OutlinedTextField(
                value = inputUid,
                onValueChange = { inputUid = it },
                label = { Text(text = stringResource(id = R.string.hint_block_user_uid)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    cursorColor = ExtendedTheme.colors.primary,
                    focusedBorderColor = ExtendedTheme.colors.primary,
                    focusedLabelColor = ExtendedTheme.colors.primary
                )
            )
            OutlinedTextField(
                value = inputUsername,
                onValueChange = { inputUsername = it },
                label = { Text(text = stringResource(id = R.string.hint_block_user_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    cursorColor = ExtendedTheme.colors.primary,
                    focusedBorderColor = ExtendedTheme.colors.primary,
                    focusedLabelColor = ExtendedTheme.colors.primary
                )
            )
        }
    }

    val pagerState = rememberPagerState { 2 }
    val coroutineScope = rememberCoroutineScope()
    val keywordList by viewModel.uiState.collectPartialAsState(
        prop1 = BlockListUiState::keywordList,
        initial = emptyList()
    )
    val userList by viewModel.uiState.collectPartialAsState(
        prop1 = BlockListUiState::userList,
        initial = emptyList()
    )
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = BlockListUiState::isLoading,
        initial = false
    )
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_block_list),
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                },
                content = {
                    TabRow(
                        selectedTabIndex = pagerState.currentPage,
                        indicator = { tabPositions ->
                            PagerTabIndicator(
                                pagerState = pagerState,
                                tabPositions = tabPositions
                            )
                        },
                        divider = {},
                        backgroundColor = Color.Transparent,
                        contentColor = ExtendedTheme.colors.onTopBar,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(96.dp * 2),
                    ) {
                        Tab(
                            selected = pagerState.currentPage == 0,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                            text = { Text(text = stringResource(id = R.string.title_block_keywords)) },
                        )
                        Tab(
                            selected = pagerState.currentPage == 1,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                            text = { Text(text = stringResource(id = R.string.title_block_users)) },
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                BottomNavigationDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                keywordDialogState.show()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(id = R.string.title_add_block_keyword),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                userDialogState.show()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(id = R.string.title_add_block_user),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        val snackBarHostState = LocalSnackbarHostState.current
        viewModel.onEvent<BlockListUiEvent.Success> {
            snackBarHostState.showSnackbar(
                when (it) {
                    is BlockListUiEvent.Success.Add -> context.getString(R.string.toast_add_success)
                    is BlockListUiEvent.Success.Delete -> context.getString(R.string.toast_delete_success)
                }
            )
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { it },
            contentPadding = paddingValues,
            verticalAlignment = Alignment.Top
        ) { position ->
            val items by remember {
                derivedStateOf {
                    if (position == 0) keywordList else userList
                }
            }
            StateScreen(
                isEmpty = items.isEmpty(),
                isError = false,
                isLoading = isLoading,
                loadingScreen = {
                    MyLazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(4) {
                            BlockItemPlaceholder()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            ) {
                MyLazyColumn(Modifier.fillMaxSize()) {
                    items(items, key = { it.id }) { item ->
                        LongClickMenu(menuContent = {
                            DropdownMenuItem(onClick = {
                                val copyContent = if (item.type == Block.TYPE_USER) {
                                    item.uid?.takeIf { it.isNotBlank() } ?: item.username.orEmpty()
                                } else {
                                    val keywordsList: List<String> = runCatching {
                                        GsonUtil.getGson().fromJson<List<String>>(
                                            item.keywords ?: "[]",
                                            object : TypeToken<List<String>>() {}.type
                                        )
                                    }.getOrDefault(emptyList())
                                    if (item.isRegex) {
                                        keywordsList.joinToString(separator = "")
                                    } else {
                                        keywordsList.joinToString(separator = " ")
                                    }
                                }
                                TiebaUtil.copyText(context, copyContent)
                            }) {
                                Text(text = stringResource(id = R.string.title_copy))
                            }
                            DropdownMenuItem(onClick = {
                                viewModel.send(
                                    BlockListUiIntent.Delete(item.id)
                                )
                            }) {
                                Text(text = stringResource(id = R.string.title_delete))
                            }
                        }) {
                            BlockItem(item = item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockItemPlaceholder() {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Block,
            contentDescription = null,
            modifier = Modifier.placeholder(visible = true, color = MaterialTheme.colors.surface)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = stringResource(id = R.string.title_block_settings),
            modifier = Modifier.placeholder(visible = true, color = MaterialTheme.colors.surface)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockItem(
    item: Block,
) {
    Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (item.type == Block.TYPE_USER) Icons.Outlined.AccountCircle else ImageVector.vectorResource(
                id = R.drawable.ic_comment_new
            ),
            contentDescription = if (item.type == Block.TYPE_USER) stringResource(
                id = R.string.block_type_user
            ) else stringResource(
                id = R.string.block_type_keywords
            ),
            tint = if (item.isRegex)
                MaterialTheme.colors.secondary
            else
                MaterialTheme.colors.onSurface
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (item.type == Block.TYPE_USER) {
                val hasName = !item.username.isNullOrBlank()
                val hasUid = !item.uid.isNullOrBlank()
                if (hasName) {
                    Text(
                        text = item.username!!,
                        style = MaterialTheme.typography.subtitle1
                    )
                    if (hasUid) {
                        Text(
                            text = "UID: ${item.uid}",
                            style = MaterialTheme.typography.caption
                        )
                    }
                } else {
                    Text(
                        text = "UID: ${item.uid.orEmpty()}",
                        style = MaterialTheme.typography.subtitle1
                    )
                }
            } else {
                val keywordsList: List<String> = runCatching {
                    GsonUtil.getGson()
                        .fromJson<List<String>>(
                            item.keywords ?: "[]",
                            object : TypeToken<List<String>>() {}.type
                        )
                }.getOrDefault(emptyList())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = keywordsList.joinToString(" "),
                        style = MaterialTheme.typography.subtitle1,
                        color = if (item.isRegex)
                            MaterialTheme.colors.secondary
                        else
                            MaterialTheme.colors.onSurface,
                        maxLines = Int.MAX_VALUE,
                        overflow = TextOverflow.Visible
                    )
                    if (item.isRegex) {
                        Text(
                            text = "正则",
                            color = MaterialTheme.colors.secondary,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colors.secondary.copy(alpha = 0.13f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
