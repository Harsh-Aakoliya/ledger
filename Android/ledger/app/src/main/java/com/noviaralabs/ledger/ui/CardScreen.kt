package com.noviaralabs.ledger.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noviaralabs.ledger.data.CardCategoryBreakdown
import com.noviaralabs.ledger.data.CardDetail
import com.noviaralabs.ledger.data.Txn
import com.noviaralabs.ledger.ui.theme.Charcoal
import com.noviaralabs.ledger.ui.theme.Cream
import com.noviaralabs.ledger.ui.theme.CreditGreen
import com.noviaralabs.ledger.ui.theme.CreditGreenSoft
import com.noviaralabs.ledger.ui.theme.DebitRed
import com.noviaralabs.ledger.ui.theme.DebitRedSoft
import com.noviaralabs.ledger.ui.theme.Sand
import com.noviaralabs.ledger.ui.theme.WarmWhite
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    cardId: Long,
    state: UiState,
    vm: LedgerViewModel,
    onBack: () -> Unit,
    onTxn: (Txn) -> Unit
) {
    var thisMonth by remember { mutableStateOf(true) }
    val detail = state.cardDetail?.takeIf { it.cardId == cardId }

    BackHandler(onBack = onBack)
    LaunchedEffect(cardId, thisMonth, state.lastUpdated) { vm.loadCardDetail(cardId, thisMonth) }

    Scaffold(
        containerColor = Cream,
        topBar = {
            TopAppBar(
                title = { Text(detail?.card ?: "Card") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Charcoal,
                    titleContentColor = Cream,
                    navigationIconContentColor = Cream
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = thisMonth, onClick = { thisMonth = true }, label = { Text("This month") })
                FilterChip(selected = !thisMonth, onClick = { thisMonth = false }, label = { Text("All time") })
            }

            if (detail == null) {
                Text(
                    if (state.loading) "Loading card…" else "Card details are not available yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Charcoal),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Net", color = Sand, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            rupees(detail.net),
                            color = Cream,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "${detail.transactionCount} transactions · ${detail.categories.size} categories",
                            color = Sand,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                SummaryRow(detail)
                Text("Categories", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (detail.breakdown.isEmpty()) {
                    Text("No categories on this card.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    detail.breakdown.forEach { CategoryBreakdownRow(it) }
                }

                Text("Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (detail.transactions.isEmpty()) {
                    Text("No transactions in this period.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    detail.transactions.forEach { txn ->
                        CardTxnRow(txn) { onTxn(txn) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(detail: CardDetail) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SummaryTile("Credit", rupees(detail.credit), CreditGreen, Modifier.weight(1f))
        SummaryTile("Debit", rupees(detail.debit), DebitRed, Modifier.weight(1f))
        SummaryTile("Net", rupees(detail.net), if (detail.net >= 0) CreditGreen else DebitRed, Modifier.weight(1f))
    }
}

@Composable
private fun SummaryTile(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = WarmWhite), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
private fun CategoryBreakdownRow(row: CardCategoryBreakdown) {
    val activity = (row.credit + row.debit).coerceAtLeast(0.01)
    Card(
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(row.category, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(
                    rupees(row.net),
                    fontWeight = FontWeight.Bold,
                    color = if (row.net >= 0) CreditGreen else DebitRed
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Sand.copy(alpha = 0.35f))
            ) {
                if (row.credit > 0) {
                    Box(Modifier.weight((row.credit / activity).toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(CreditGreen))
                }
                if (row.debit > 0) {
                    Box(Modifier.weight((row.debit / activity).toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(DebitRed))
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Text("Credit ${rupees(row.credit)}", color = CreditGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text("Debit ${rupees(row.debit)}", color = DebitRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text("${row.transactionCount} txns", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CardTxnRow(t: Txn, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val accent = if (t.isCredit) CreditGreen else DebitRed
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (t.isCredit) CreditGreenSoft else DebitRedSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(if (t.isCredit) "+" else "−", color = accent, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t.category, fontWeight = FontWeight.SemiBold)
                Text(
                    "${fmtDate(t.transactionDate)} • ${t.bankName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(signedRupees(t.amount, t.isCredit), fontWeight = FontWeight.Bold, color = accent)
        }
    }
}
