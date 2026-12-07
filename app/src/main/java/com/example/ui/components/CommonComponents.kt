package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpiryStatus
import com.example.data.model.MedicineEntity
import com.example.data.model.StockStatus
import com.example.data.model.expiryStatus
import com.example.data.model.stockStatus
import com.example.ui.theme.StatusDemoBg
import com.example.ui.theme.StatusDemoFg
import com.example.ui.theme.StatusExpiredBg
import com.example.ui.theme.StatusExpiredFg
import com.example.ui.theme.StatusInStockBg
import com.example.ui.theme.StatusInStockFg
import com.example.ui.theme.StatusLowStockBg
import com.example.ui.theme.StatusLowStockFg
import com.example.ui.theme.StatusRxBg
import com.example.ui.theme.StatusRxFg

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun MedicineStatusBadges(
    medicine: MedicineEntity,
    alertDays: Int = 60,
    showDemoBadge: Boolean = true
) {
    val expStatus = medicine.expiryStatus(alertDays = alertDays)
    val stkStatus = medicine.stockStatus()

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDemoBadge && medicine.isDemo) {
            StatusPill("DEMO", StatusDemoBg, StatusDemoFg)
        }
        if (medicine.requiresPrescription) {
            StatusPill("Rx • पर्चा जरूरी", StatusRxBg, StatusRxFg)
        }
        when (expStatus) {
            ExpiryStatus.EXPIRED -> StatusPill("EXPIRED • बिक्री वर्जित", StatusExpiredBg, StatusExpiredFg)
            ExpiryStatus.EXPIRING_SOON -> StatusPill("EXPIRING SOON", StatusLowStockBg, StatusLowStockFg)
            ExpiryStatus.VALID -> {}
        }
        if (expStatus != ExpiryStatus.EXPIRED) {
            when (stkStatus) {
                StockStatus.OUT_OF_STOCK -> StatusPill("Out of Stock • खत्म", StatusExpiredBg, StatusExpiredFg)
                StockStatus.LOW_STOCK -> StatusPill("Low (${medicine.availableStock})", StatusLowStockBg, StatusLowStockFg)
                StockStatus.IN_STOCK -> StatusPill("In Stock (${medicine.availableStock})", StatusInStockBg, StatusInStockFg)
            }
        }
    }
}

@Composable
fun DemoModeBanner(
    onClearDemo: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, StatusDemoFg.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
        color = StatusDemoBg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = "Demo mode active",
                tint = StatusDemoFg,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "DEMO DATA ACTIVE — Sample records are marked DEMO and are not real store inventory.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusDemoFg,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (onClearDemo != null) {
                Spacer(Modifier.width(8.dp))
                androidx.compose.material3.TextButton(onClick = onClearDemo) {
                    Text("Clear", color = StatusDemoFg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EmptyInventoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Filled.LocalPharmacy,
    action: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(Modifier.height(14.dp))
                action()
            }
        }
    }
}

@Composable
fun RxComplianceNoticeCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StatusRxBg.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = "Pharmacist verification required",
                tint = StatusRxFg,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Pharmacist Review Mandatory • फार्मासिस्ट जांच अनिवार्य",
                    style = MaterialTheme.typography.labelLarge,
                    color = StatusRxFg
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Under Indian Pharmacy Laws, prescription (Rx / Schedule H) medicines require a valid prescription upload and approval by a registered pharmacist before dispensing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusRxFg
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    hindiSubtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!hindiSubtitle.isNullOrBlank()) {
                Text(
                    text = hindiSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun BimalOfficialLogo(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.bimal_official_logo),
            contentDescription = "Bimal Medical Hall official logo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
fun BimalSplashScreen(
    shopName: String,
    shopAddress: String,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .clickable(onClick = onSkip)
            .testTag("bimal_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BimalOfficialLogo(size = 230.dp)
            Text(
                text = shopName,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            Text(
                text = shopAddress,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Aapka Bharosa Hi Hamari Pehchan Hai",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
