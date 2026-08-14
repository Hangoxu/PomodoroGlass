package com.pomodoroglass.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoroglass.app.util.VibrationHelper
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * 滚轮选择器（iOS 风格）：滚动选择数字，中间项高亮，滚动停止后自动吸附到最近项。
 * 列表首尾各有一个占位项，保证最小值和最大值也能滚动到正中间。
 */
@Composable
fun WheelPicker(
    listState: LazyListState,
    start: Int,
    end: Int,
    initial: Int,
    colors: AuroraColors,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 34.dp
) {
    val context = LocalContext.current.applicationContext
    var currentValue by remember { mutableIntStateOf(initial.coerceIn(start, end)) }
    var ready by remember { mutableStateOf(false) }
    val visibleCount = 3

    // 初始定位：等待布局就绪后让初始值精确居中，就绪前不触发任何写入
    LaunchedEffect(Unit) {
        while (listState.layoutInfo.visibleItemsInfo.isEmpty()) {
            delay(20)
        }
        listState.scrollToItem((currentValue - start).coerceAtLeast(0))
        delay(80)
        ready = true
    }

    // 以视口中心为基准，轮询计算最近项（index 0 是顶部占位，跳过）
    LaunchedEffect(listState) {
        while (true) {
            if (ready) {
                val info = listState.layoutInfo
                if (info.visibleItemsInfo.isNotEmpty()) {
                    val center = info.viewportStartOffset + info.viewportSize.height / 2f
                    val nearest = info.visibleItemsInfo
                        .minByOrNull { abs(it.offset + it.size / 2f - center) }
                        ?.index
                    if (nearest != null && nearest >= 1) {
                        val value = start + nearest - 1
                        if (value != currentValue && value in start..end) {
                            currentValue = value
                            VibrationHelper.tick(context)
                            onValueChange(value)
                        }
                    }
                }
            }
            delay(40)
        }
    }

    // 滚动完全停止后吸附到最近项（值 v 居中 = 滚动到 v - start）
    LaunchedEffect(listState) {
        var wasScrolling = false
        var snappedValue = -1
        while (true) {
            if (ready) {
                val scrolling = listState.isScrollInProgress
                if (wasScrolling && !scrolling && currentValue != snappedValue) {
                    delay(90)
                    if (!listState.isScrollInProgress && currentValue != snappedValue) {
                        snappedValue = currentValue
                        listState.scrollToItem((currentValue - start).coerceAtLeast(0))
                    }
                }
                wasScrolling = scrolling
            } else {
                wasScrolling = false
            }
            delay(40)
        }
    }

    Box(
        modifier = modifier.height(itemHeight * visibleCount),
        contentAlignment = Alignment.Center
    ) {
        // 中间选中行背景（位于 LazyColumn 下层，避免遮挡滚动事件）
        Box(
            Modifier
                .height(itemHeight)
                .fillMaxWidth(0.72f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    colors.glassTint.copy(
                        alpha = (colors.glassTint.alpha + 0.10f).coerceAtMost(0.62f)
                    )
                )
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部占位：让最小值能滚到正中间
            item { Spacer(Modifier.height(itemHeight)) }
            items((start..end).toList()) { value ->
                val selected = value == currentValue
                Box(
                    Modifier.height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$value",
                        color = if (selected) colors.textPrimary
                        else colors.textSecondary.copy(alpha = 0.55f),
                        fontSize = if (selected) 19.sp else 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold
                        else FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            // 底部占位：让最大值能滚到正中间
            item { Spacer(Modifier.height(itemHeight)) }
        }
    }
}
