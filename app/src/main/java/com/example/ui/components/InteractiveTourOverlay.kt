package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldMint
import kotlin.math.roundToInt

enum class TourTargetId {
    HERO_BALANCE,
    QUICK_ACTIONS,
    SHORTCUT_STRIP,
    NAV_TRANSACTIONS,
    NAV_ANALYTICS,
    TOP_PROFILE_SETTINGS
}

data class TourStepSpec(
    val targetId: TourTargetId,
    val badge: String,
    val title: String,
    val description: String,
    val actionHint: String,
    val icon: ImageVector,
    val requiresHomeTab: Boolean = true
)

class TourAnchorRegistry {
    val anchors = mutableStateMapOf<TourTargetId, Rect>()

    fun update(id: TourTargetId, rect: Rect) {
        if (rect.width > 0f && rect.height > 0f) {
            anchors[id] = rect
        }
    }
}

fun Modifier.tourTarget(
    id: TourTargetId,
    registry: TourAnchorRegistry?
): Modifier = if (registry == null) {
    this
} else {
    this.onGloballyPositioned { coords ->
        registry.update(id, coords.boundsInRoot())
    }
}

private val DefaultTourSteps = listOf(
    TourStepSpec(
        targetId = TourTargetId.HERO_BALANCE,
        badge = "Bước 1 / 6",
        title = "Xem Tổng tiền hiện có",
        description = "Thẻ này cộng dồn toàn bộ tiền mặt, ngân hàng và ví điện tử của bạn. Mức chi an toàn mỗi ngày giúp bạn tiêu vừa đủ trong tháng.",
        actionHint = "Chạm biểu tượng con mắt góc phải để ẩn/hiện số tiền khi ở chỗ đông người.",
        icon = Icons.Rounded.AccountBalanceWallet
    ),
    TourStepSpec(
        targetId = TourTargetId.QUICK_ACTIONS,
        badge = "Bước 2 / 6",
        title = "Ghi Tiền vào & Tiền ra trong 3 giây",
        description = "Có tiền lương, làm thêm hay bán hàng thì bấm nút xanh Tiền vào (+). Đi chợ, ăn uống, đóng tiền thì bấm nút đỏ Tiền ra (-).",
        actionHint = "Bên trong có sẵn nút bấm nhanh +50k, +100k, +500k để bạn không cần gõ nhiều.",
        icon = Icons.Rounded.EditNote
    ),
    TourStepSpec(
        targetId = TourTargetId.SHORTCUT_STRIP,
        badge = "Bước 3 / 6",
        title = "Lối tắt nhanh: Ví, Ngân sách & Trợ lý AI",
        description = "Không cần tìm kiếm phức tạp: chạm vào đây để thêm nguồn tiền (Lương công ty, Làm thêm...), đặt hạn mức chi tiêu hoặc hỏi AI tư vấn tiết kiệm.",
        actionHint = "Nếu mới dùng từ 0 ₫, hãy vào Ví & Nguồn tiền để tạo chiếc ví đầu tiên.",
        icon = Icons.Rounded.AutoAwesome
    ),
    TourStepSpec(
        targetId = TourTargetId.NAV_TRANSACTIONS,
        badge = "Bước 4 / 6",
        title = "Sổ Thu Chi & Xuất PDF / Excel",
        description = "Mục Thu chi lưu mọi khoản đã ghi theo ngày giờ. Bạn có thể tìm theo ghi chú, lọc theo từng ví hoặc xuất báo cáo PDF / Excel.",
        actionHint = "Chạm vào bất kỳ dòng giao dịch nào để xem lại hoặc xóa hoàn số dư.",
        icon = Icons.Rounded.ReceiptLong,
        requiresHomeTab = false
    ),
    TourStepSpec(
        targetId = TourTargetId.NAV_ANALYTICS,
        badge = "Bước 5 / 6",
        title = "Biểu đồ Tròn, Cột, Đường & Thói quen",
        description = "Xem tiền đi đâu nhiều nhất qua biểu đồ Tròn, so sánh Thu – Chi các tháng qua biểu đồ Cột và theo dõi tài sản qua biểu đồ Đường.",
        actionHint = "Chạm trực tiếp vào lát cắt biểu đồ để xem các khoản chi của nhóm đó.",
        icon = Icons.Rounded.BarChart,
        requiresHomeTab = false
    ),
    TourStepSpec(
        targetId = TourTargetId.TOP_PROFILE_SETTINGS,
        badge = "Bước 6 / 6",
        title = "Hồ sơ cá nhân & Chế độ Người lớn tuổi",
        description = "Chạm thanh trên cùng để đổi ảnh đại diện, cập nhật nguồn thu nhập của riêng bạn và bật/tắt Chế độ Người lớn tuổi (chữ to, nút bấm lớn).",
        actionHint = "Bạn có thể mở lại hướng dẫn này bất kỳ lúc nào bằng nút Hướng dẫn.",
        icon = Icons.Rounded.ManageAccounts
    )
)

@Composable
fun InteractiveTourOverlay(
    registry: TourAnchorRegistry,
    onEnsureHomeVisible: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    onFinish: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val steps = DefaultTourSteps
    val currentStep = steps[stepIndex]

    BackHandler {
        if (stepIndex > 0) stepIndex-- else onFinish()
    }

    LaunchedEffect(stepIndex) {
        if (currentStep.requiresHomeTab) {
            onEnsureHomeVisible()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "tour_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )
    val bounceOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pointer_bounce"
    )

    val density = LocalDensity.current
    val padPx = with(density) { 8.dp.toPx() }
    val cornerPx = with(density) { 18.dp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val screenWidthPx = with(density) { maxWidth.toPx() }

        val rawRect = registry.anchors[currentStep.targetId]
            ?: Rect(
                left = screenWidthPx * 0.12f,
                top = screenHeightPx * 0.28f,
                right = screenWidthPx * 0.88f,
                bottom = screenHeightPx * 0.42f
            )

        val paddedRect = Rect(
            left = (rawRect.left - padPx).coerceAtLeast(8f),
            top = (rawRect.top - padPx).coerceAtLeast(8f),
            right = (rawRect.right + padPx).coerceAtMost(screenWidthPx - 8f),
            bottom = (rawRect.bottom + padPx).coerceAtMost(screenHeightPx - 8f)
        )

        val animatedRect by animateRectAsState(
            targetValue = paddedRect,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "spotlight_rect"
        )

        // 1. Dimmed background with smooth cutout spotlight + pulsing halo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.68f))

            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                blendMode = BlendMode.Clear
            )

            // Crisp highlight border
            drawRoundRect(
                color = EmeraldMint,
                topLeft = Offset(animatedRect.left, animatedRect.top),
                size = Size(animatedRect.width, animatedRect.height),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = 3.dp.toPx())
            )

            // Expanding animated halo ring
            val expand = pulseProgress * 14.dp.toPx()
            drawRoundRect(
                color = EmeraldMint.copy(alpha = (1f - pulseProgress) * 0.72f),
                topLeft = Offset(animatedRect.left - expand, animatedRect.top - expand),
                size = Size(animatedRect.width + expand * 2, animatedRect.height + expand * 2),
                cornerRadius = CornerRadius(cornerPx + expand, cornerPx + expand),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // 2. Animated bouncing finger badge pointing at target
        val targetIsInBottomHalf = animatedRect.center.y > screenHeightPx * 0.52f
        val pointerX = (animatedRect.center.x - with(density) { 22.dp.toPx() })
            .coerceIn(16f, screenWidthPx - with(density) { 60.dp.toPx() })
        val pointerY = if (targetIsInBottomHalf) {
            (animatedRect.top - with(density) { 52.dp.toPx() } - with(density) { bounceOffset.dp.toPx() })
                .coerceAtLeast(16f)
        } else {
            (animatedRect.bottom + with(density) { 8.dp.toPx() } + with(density) { bounceOffset.dp.toPx() })
                .coerceAtMost(screenHeightPx - with(density) { 64.dp.toPx() })
        }

        Surface(
            shape = CircleShape,
            color = EmeraldMint,
            shadowElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset(pointerX.roundToInt(), pointerY.roundToInt()) }
                .size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = Color(0xFF022C22),
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // 3. Auto-positioned animated coachmark card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = if (targetIsInBottomHalf) Alignment.TopCenter else Alignment.BottomCenter
        ) {
            AnimatedContent(
                targetState = stepIndex,
                transitionSpec = {
                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 8 }) togetherWith
                        (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 8 })
                },
                label = "tour_card_transition"
            ) { idx ->
                val step = steps[idx]
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .testTag("tour_guide_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = step.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onFinish,
                                modifier = Modifier.size(36.dp).testTag("tour_close_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Đóng hướng dẫn")
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (idx + 1) / steps.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = step.actionHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        if (idx == 2) {
                            TextButton(
                                onClick = {
                                    onFinish()
                                    onOpenSetupWizard()
                                },
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mở Trình thiết lập Ví & Nguồn tiền")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (idx > 0) {
                                OutlinedButton(
                                    onClick = { stepIndex = idx - 1 },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Trước", maxLines = 1, softWrap = false)
                                }
                            } else {
                                TextButton(
                                    onClick = onFinish,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Bỏ qua", maxLines = 1, softWrap = false)
                                }
                            }

                            Button(
                                onClick = {
                                    if (idx < steps.lastIndex) {
                                        stepIndex = idx + 1
                                    } else {
                                        onFinish()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("tour_next_button")
                            ) {
                                Text(
                                    text = if (idx < steps.lastIndex) "Tiếp theo" else "Bắt đầu dùng",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (idx < steps.lastIndex) {
                                        Icons.AutoMirrored.Rounded.ArrowForward
                                    } else {
                                        Icons.Rounded.CheckCircle
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
