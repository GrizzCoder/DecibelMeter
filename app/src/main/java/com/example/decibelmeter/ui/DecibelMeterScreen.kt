package com.example.decibelmeter.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.decibelmeter.DecibelUiState
import com.example.decibelmeter.DecibelViewModel
import com.example.decibelmeter.ui.components.DecibelGauge
import com.example.decibelmeter.ui.components.decibelStatusColor
import com.example.decibelmeter.ui.theme.CautionAmber
import com.example.decibelmeter.ui.theme.DangerRed
import com.example.decibelmeter.ui.theme.InstrumentBackground
import com.example.decibelmeter.ui.theme.InstrumentOutline
import com.example.decibelmeter.ui.theme.InstrumentSurface
import com.example.decibelmeter.ui.theme.InstrumentSurfaceVariant
import com.example.decibelmeter.ui.theme.SafeGreen
import com.example.decibelmeter.ui.theme.TextPrimary
import com.example.decibelmeter.ui.theme.TextSecondary
import java.util.Locale

private data class DecibelRangeSpec(
    val rangeLabel: String,
    val title: String,
    val description: String,
    val minInclusive: Float,
    val maxExclusive: Float,
    val accentColor: Color
)

private val DECIBEL_RANGES = listOf(
    DecibelRangeSpec(
        rangeLabel = "0–20 dB",
        title = "非常安静",
        description = "如深夜卧室、消音室，适合深度休息与睡眠。",
        minInclusive = 0f,
        maxExclusive = 20f,
        accentColor = SafeGreen
    ),
    DecibelRangeSpec(
        rangeLabel = "20–40 dB",
        title = "轻柔安静",
        description = "如轻声耳语、安静图书馆，环境舒适宜人。",
        minInclusive = 20f,
        maxExclusive = 40f,
        accentColor = SafeGreen
    ),
    DecibelRangeSpec(
        rangeLabel = "40–60 dB",
        title = "日常适中",
        description = "如正常室内交谈、办公室，处于安全舒适区间。",
        minInclusive = 40f,
        maxExclusive = 60f,
        accentColor = SafeGreen
    ),
    DecibelRangeSpec(
        rangeLabel = "60–70 dB",
        title = "环境嘈杂",
        description = "如热闹街道、餐厅，长时间停留可能感到轻微烦躁。",
        minInclusive = 60f,
        maxExclusive = 70f,
        accentColor = CautionAmber
    ),
    DecibelRangeSpec(
        rangeLabel = "70–85 dB",
        title = "声音偏大",
        description = "长时间处于该环境可能影响舒适度，建议适当远离声源。",
        minInclusive = 70f,
        maxExclusive = 85f,
        accentColor = DangerRed
    ),
    DecibelRangeSpec(
        rangeLabel = "85 dB 以上",
        title = "高分贝提示",
        description = "注意保护听力，建议尽快远离噪音源或佩戴防护耳塞。",
        minInclusive = 85f,
        maxExclusive = Float.POSITIVE_INFINITY,
        accentColor = DangerRed
    )
)

private fun getCurrentDecibelRange(db: Float): DecibelRangeSpec {
    val safeDb = db.coerceAtLeast(0f)
    return DECIBEL_RANGES.firstOrNull {
        safeDb >= it.minInclusive && safeDb < it.maxExclusive
    } ?: DECIBEL_RANGES.last()
}

@Composable
fun DecibelMeterScreen(
    viewModel: DecibelViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        hasRequestedOnce = true
        if (granted) {
            viewModel.startMonitoring()
        }
    }

    // 从系统设置页返回时自动刷新权限状态
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = granted
        if (granted && !uiState.isMonitoring && uiState.errorMessage == null) {
            viewModel.startMonitoring()
        }
    }

    // 首次进入且已授权时自动开始监测
    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission && !uiState.isMonitoring) {
            viewModel.startMonitoring()
        }
    }

    Scaffold(
        containerColor = InstrumentBackground
    ) { innerPadding ->
        if (!hasAudioPermission) {
            PermissionGuideContent(
                hasRequestedOnce = hasRequestedOnce,
                onRequestPermission = {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onOpenSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            MeterDashboardContent(
                uiState = uiState,
                onToggleMonitoring = viewModel::toggleMonitoring,
                onResetStats = viewModel::resetStats,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }
}

@Composable
private fun PermissionGuideContent(
    hasRequestedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = InstrumentSurface),
            border = BorderStroke(1.dp, InstrumentOutline),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = SafeGreen,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "需要麦克风权限",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "「分贝计」需要通过麦克风实时采集环境声音振幅来估算当前分贝值。音频仅在本地实时计算，不会录制或上传任何声音。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafeGreen,
                        contentColor = Color(0xFF052E16)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (hasRequestedOnce) "重新申请权限" else "授予麦克风权限",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (hasRequestedOnce) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(1.dp, InstrumentOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "前往系统设置开启", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun MeterDashboardContent(
    uiState: DecibelUiState,
    onToggleMonitoring: () -> Unit,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentRange = getCurrentDecibelRange(uiState.currentDb)
    val accentColor = decibelStatusColor(uiState.currentDb)
    var showDetails by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 顶部标题
        Text(
            text = "分贝计",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )

        // 中心仪表盘：自适应剩余空间；展开底部详情时自然被顶上去并按剩余高度缩放
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val gaugeSize = minOf(maxWidth, maxHeight)
            DecibelGauge(
                currentDb = uiState.currentDb,
                isMonitoring = uiState.isMonitoring,
                modifier = Modifier.size(gaugeSize)
            )
        }

        // 错误提示（若有）
        if (uiState.errorMessage != null) {
            Text(
                text = uiState.errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // MIN / AVG / MAX 指标栏
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = "MIN",
                value = uiState.minDb,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "AVG",
                value = uiState.avgDb,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "MAX",
                value = uiState.maxDb,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 底部动态温馨提示卡片（支持右上角点击详情展开所有区间）
        Card(
            colors = CardDefaults.cardColors(containerColor = InstrumentSurface),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .background(accentColor, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentRange.title,
                            color = accentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentRange.description,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    // 右上角详情切换按钮
                    Row(
                        modifier = Modifier
                            .align(Alignment.Top)
                            .clip(RoundedCornerShape(8.dp))
                            .background(InstrumentSurfaceVariant)
                            .clickable { showDetails = !showDetails }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showDetails) "收起" else "详情",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = if (showDetails) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = if (showDetails) "收起分贝区间说明" else "查看全部区间详情",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (showDetails) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = InstrumentOutline.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DECIBEL_RANGES.forEach { spec ->
                            val isCurrent = spec == currentRange
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isCurrent) {
                                            spec.accentColor.copy(alpha = 0.14f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(7.dp)
                                        .background(spec.accentColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = spec.rangeLabel,
                                    color = if (isCurrent) spec.accentColor else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.width(82.dp)
                                )
                                Text(
                                    text = "${spec.title}：${spec.description}",
                                    color = if (isCurrent) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 底部控制按钮：暂停/继续 + 重置
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onToggleMonitoring,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isMonitoring) InstrumentSurface else SafeGreen,
                    contentColor = if (uiState.isMonitoring) TextPrimary else Color(0xFF052E16)
                ),
                border = if (uiState.isMonitoring) BorderStroke(1.dp, InstrumentOutline) else null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = if (uiState.isMonitoring) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (uiState.isMonitoring) "暂停监测" else "继续监测",
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onResetStats,
                border = BorderStroke(1.dp, InstrumentOutline),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "重置",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "重置", color = TextPrimary)
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Float?,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = InstrumentSurface),
        border = BorderStroke(1.dp, InstrumentOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value?.let { String.format(Locale.US, "%.1f", it) } ?: "--.-",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
