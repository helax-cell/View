package com.example.ui.paywall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterFrames
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SubscriptionTier
import com.example.ui.MainViewModel
import com.example.ui.theme.ChalkText
import com.example.ui.theme.EditorialSerif
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.MatteCarbon
import com.example.ui.theme.ObsidianStage
import com.example.ui.theme.OpticalMono
import com.example.ui.theme.OpticalVermilion
import com.example.ui.theme.PewterMeta
import com.example.ui.theme.ScanGold
import kotlinx.coroutines.delay

@Composable
fun PaywallScreen(
    currentTier: SubscriptionTier,
    triggerLabel: String,
    promoFailedAttempts: Int = 0,
    promoCooldownUntilMs: Long = 0L,
    onDismiss: () -> Unit,
    onSelectPlan: (SubscriptionTier) -> Unit,
    onRedeemCode: (String, () -> Unit) -> Unit = { _, _ -> },
    onCooldownExpired: () -> Unit = {},
    onRestore: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var selectedTier by remember {
        mutableStateOf(
            if (currentTier == SubscriptionTier.MONTHLY) SubscriptionTier.MONTHLY
            else SubscriptionTier.YEARLY
        )
    }
    var accessCode by remember { mutableStateOf("") }
    var cooldownSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(promoCooldownUntilMs) {
        while (true) {
            val remainingMs = promoCooldownUntilMs - System.currentTimeMillis()
            if (remainingMs > 0L) {
                cooldownSeconds = ((remainingMs + 999L) / 1000L).toInt()
                delay(250L)
            } else {
                if (cooldownSeconds > 0 || promoCooldownUntilMs > 0L) {
                    cooldownSeconds = 0
                    onCooldownExpired()
                }
                break
            }
        }
    }

    val isCoolingDown = cooldownSeconds > 0
    val triesLeft = (MainViewModel.MAX_UNLOCK_ATTEMPTS - promoFailedAttempts)
        .coerceIn(0, MainViewModel.MAX_UNLOCK_ATTEMPTS)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_paywall_hero)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianStage)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            // ── Editorial Camera Hero Banner ────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                AsyncImage(
                    model = R.drawable.img_paywall_hero,
                    contentDescription = "Analog rangefinder camera on stone plinth",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianStage.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    ObsidianStage
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .testTag("paywall_close_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(ObsidianStage.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close paywall",
                            tint = ChalkText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(OpticalVermilion, CircleShape)
                        )
                        Text(
                            text = triggerLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChalkText.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Shoot with intention.",
                        fontFamily = EditorialSerif,
                        fontSize = 38.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Medium,
                        color = ChalkText
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Unlock the complete Viewfinder studio—unlimited AI composition scans, every analog film emulsion, and archival gallery mats.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PewterMeta
                )

                // ── Benefits List ───────────────────────────────────────────────
                Surface(
                    color = MatteCarbon,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, HairlineDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        BenefitRow(
                            icon = Icons.Outlined.AutoAwesome,
                            title = "Unlimited AI Scene Scans",
                            subtitle = "Light, subject & framing reads before every shot"
                        )
                        HorizontalDivider(color = HairlineDark, modifier = Modifier.padding(vertical = 10.dp))
                        BenefitRow(
                            icon = Icons.Outlined.Palette,
                            title = "All Analog Film Stocks",
                            subtitle = "Tri-X 400, CineStill 800T, Acros 100, Gold & Velvia"
                        )
                        HorizontalDivider(color = HairlineDark, modifier = Modifier.padding(vertical = 10.dp))
                        BenefitRow(
                            icon = Icons.Outlined.FilterFrames,
                            title = "Gallery Mats & Contact Strips",
                            subtitle = "Charcoal exhibition frames & Instant Polaroid captions"
                        )
                        HorizontalDivider(color = HairlineDark, modifier = Modifier.padding(vertical = 10.dp))
                        BenefitRow(
                            icon = Icons.Outlined.HighQuality,
                            title = "Full-Resolution Exports",
                            subtitle = "Crisp print-ready JPEGs with zero watermarks"
                        )
                    }
                }

                // ── Plan Cards (Yearly $29.99 & Monthly $6.99) ──────────────────
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlanOptionCard(
                        title = "Viewfinder Pro Yearly",
                        subtitle = "$2.50 / month · Billed annually",
                        price = "$29.99",
                        period = "/ year",
                        badge = "SAVE 64%",
                        selected = selectedTier == SubscriptionTier.YEARLY,
                        isCurrent = currentTier == SubscriptionTier.YEARLY,
                        testTag = "plan_yearly_card",
                        onClick = { selectedTier = SubscriptionTier.YEARLY }
                    )

                    PlanOptionCard(
                        title = "Viewfinder Pro Monthly",
                        subtitle = "Flexible month-to-month access",
                        price = "$6.99",
                        period = "/ month",
                        badge = null,
                        selected = selectedTier == SubscriptionTier.MONTHLY,
                        isCurrent = currentTier == SubscriptionTier.MONTHLY,
                        testTag = "plan_monthly_card",
                        onClick = { selectedTier = SubscriptionTier.MONTHLY }
                    )
                }

                // ── Access Code Unlock Card (5 tries, 30s recycling cooldown) ──
                Surface(
                    color = MatteCarbon,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            currentTier == SubscriptionTier.UNLOCKED -> ScanGold
                            isCoolingDown -> OpticalVermilion.copy(alpha = 0.7f)
                            else -> HairlineDark
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promo_code_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = if (currentTier == SubscriptionTier.UNLOCKED) ScanGold else ChalkText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "HAVE AN ACCESS CODE?",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChalkText
                                )
                            }

                            val badgeText = when {
                                currentTier == SubscriptionTier.UNLOCKED -> "UNLOCKED"
                                isCoolingDown -> "WAIT ${cooldownSeconds}s"
                                else -> "$triesLeft / ${MainViewModel.MAX_UNLOCK_ATTEMPTS} TRIES"
                            }
                            Text(
                                text = badgeText,
                                fontFamily = OpticalMono,
                                fontSize = 10.sp,
                                color = when {
                                    currentTier == SubscriptionTier.UNLOCKED -> ScanGold
                                    isCoolingDown || promoFailedAttempts > 0 -> OpticalVermilion
                                    else -> PewterMeta
                                },
                                modifier = Modifier.testTag("promo_code_status")
                            )
                        }

                        if (currentTier != SubscriptionTier.UNLOCKED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = accessCode,
                                    onValueChange = { input ->
                                        accessCode = input.filter { it.isDigit() }.take(6)
                                    },
                                    enabled = !isCoolingDown,
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = if (isCoolingDown) "Locked (${cooldownSeconds}s)" else "6-digit code",
                                            fontFamily = OpticalMono,
                                            fontSize = 14.sp,
                                            color = PewterMeta.copy(alpha = 0.6f)
                                        )
                                    },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = OpticalMono,
                                        letterSpacing = 3.sp,
                                        color = ChalkText
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.NumberPassword,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (!isCoolingDown && accessCode.length == 6) {
                                                val submitted = accessCode
                                                accessCode = ""
                                                onRedeemCode(submitted) { onDismiss() }
                                            }
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ScanGold,
                                        unfocusedBorderColor = HairlineDark,
                                        disabledBorderColor = OpticalVermilion.copy(alpha = 0.45f),
                                        cursorColor = ScanGold,
                                        focusedTextColor = ChalkText,
                                        unfocusedTextColor = ChalkText
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("promo_code_input")
                                )

                                Button(
                                    onClick = {
                                        val submitted = accessCode
                                        accessCode = ""
                                        onRedeemCode(submitted) { onDismiss() }
                                    },
                                    enabled = !isCoolingDown && accessCode.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ScanGold,
                                        contentColor = ObsidianStage,
                                        disabledContainerColor = ElevatedGraphite,
                                        disabledContentColor = PewterMeta
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("promo_code_submit_button")
                                ) {
                                    Text(
                                        text = if (isCoolingDown) "${cooldownSeconds}s" else "UNLOCK",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }

                            if (isCoolingDown) {
                                Text(
                                    text = "Maximum attempts reached. ${MainViewModel.MAX_UNLOCK_ATTEMPTS} fresh tries will unlock in ${cooldownSeconds}s.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OpticalVermilion
                                )
                            }
                        } else {
                            Text(
                                text = "All Viewfinder Pro film stocks, gallery mats, and exports are unlocked on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMeta
                            )
                        }
                    }
                }

                // Transparent preview billing disclosure
                Text(
                    text = stringResource(R.string.paywall_disclosure),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMeta.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ── Bottom Fixed Action Bar ─────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MatteCarbon)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = {
                    onSelectPlan(selectedTier)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChalkText,
                    contentColor = ObsidianStage
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("paywall_cta_button")
            ) {
                Text(
                    text = if (currentTier == selectedTier) {
                        "ACTIVE PLAN"
                    } else if (selectedTier == SubscriptionTier.YEARLY) {
                        "CONTINUE · $29.99 / YEAR"
                    } else {
                        "CONTINUE · $6.99 / MONTH"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onRestore,
                    modifier = Modifier.testTag("paywall_restore_button")
                ) {
                    Text("Restore Purchases", style = MaterialTheme.typography.labelSmall, color = PewterMeta)
                }
                if (currentTier != SubscriptionTier.NONE) {
                    Text("·", color = PewterMeta, modifier = Modifier.padding(horizontal = 4.dp))
                    TextButton(
                        onClick = {
                            onSelectPlan(SubscriptionTier.NONE)
                            onDismiss()
                        }
                    ) {
                        Text("Switch to Free", style = MaterialTheme.typography.labelSmall, color = PewterMeta)
                    }
                }
            }
        }
    }
}

@Composable
private fun BenefitRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ChalkText,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = ChalkText)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = PewterMeta)
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    subtitle: String,
    price: String,
    period: String,
    badge: String?,
    selected: Boolean,
    isCurrent: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) ElevatedGraphite else MatteCarbon,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ChalkText else HairlineDark
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(
                            color = if (selected) OpticalVermilion else Color.Transparent,
                            shape = CircleShape
                        )
                        .then(
                            if (!selected) Modifier.background(HairlineDark.copy(alpha = 0.5f), CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = ChalkText,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = title, style = MaterialTheme.typography.titleSmall, color = ChalkText)
                        if (badge != null) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ChalkText,
                                modifier = Modifier
                                    .background(OpticalVermilion, RoundedCornerShape(2.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        } else if (isCurrent) {
                            Text(
                                text = "CURRENT",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ObsidianStage,
                                modifier = Modifier
                                    .background(ChalkText, RoundedCornerShape(2.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = PewterMeta)
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = price,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ChalkText
                )
                Text(text = period, style = MaterialTheme.typography.labelSmall, color = PewterMeta)
            }
        }
    }
}
