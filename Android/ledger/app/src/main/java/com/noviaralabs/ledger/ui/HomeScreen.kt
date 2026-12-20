package com.noviaralabs.ledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noviaralabs.ledger.data.CardSummary
import com.noviaralabs.ledger.data.Txn
import com.noviaralabs.ledger.data.User
import com.noviaralabs.ledger.data.UserBank
import com.noviaralabs.ledger.ui.theme.Charcoal
import com.noviaralabs.ledger.ui.theme.Cream
import com.noviaralabs.ledger.ui.theme.CreditGreen
import com.noviaralabs.ledger.ui.theme.CreditGreenSoft
import com.noviaralabs.ledger.ui.theme.DebitRed
import com.noviaralabs.ledger.ui.theme.DebitRedSoft
import com.noviaralabs.ledger.ui.theme.Sand
import com.noviaralabs.ledger.ui.theme.WarmWhite
import java.time.LocalDate

@Composable
fun HomeScreen(state: UiState, vm: LedgerViewModel) {
    val d = state.dashboard
    var showAdd by remember { mutableStateOf(false) }
    var txnId by remember { mutableStateOf<Long?>(null) }
    var bankId by remember { mutableStateOf<Long?>(null) }
    var cardId by remember { mutableStateOf<Long?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }

    val selectedTxn = d?.transactions?.find { it.transactionId == txnId }
        ?: state.cardDetail?.transactions?.find { it.transactionId == txnId }
    val selectedBank = d?.banks?.find { it.bankUserId == bankId }

    if (showAdd && d != null) {
        AddScreen(state, vm) { showAdd = false }
        return
    }

    if (cardId != null) {
        CardDetailScreen(
            cardId = cardId!!,
            state = state,
            vm = vm,
            onBack = {
                cardId = null
                vm.clearCardDetail()
            },
            onTxn = { txnId = it.transactionId }
        )
        if (selectedTxn != null) TxnSheet(selectedTxn, state, vm) { txnId = null }
        return
    }

    Box(Modifier.fillMaxSize().background(Cream)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 112.dp)) {
            item {
                Header(
                    user = d?.user,
                    lastUpdated = state.lastUpdated,
                    loading = state.loading,
                    transactions = d?.transactions.orEmpty(),
                    onRefresh = { vm.refresh() },
                    onLogout = { confirmLogout = true }
                )
            }

            item { SectionTitle("Banks") }
            if (d == null || d.banks.isEmpty()) {
                item { EmptyText(if (d == null) "Nothing loaded yet. Tap refresh." else "No banks linked. Tap + to add one.") }
            } else {
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(d.banks, key = { it.bankUserId }) { b -> BankCard(b) { bankId = b.bankUserId } }
                    }
                }
            }

            item { SectionTitle("Cards") }
            item {
                Text(
                    "This month",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)
                )
            }
            if (state.cards.isEmpty()) {
                item { EmptyText("No cards yet. Tap + and open Cards to group categories.") }
            } else {
                items(state.cards, key = { "card-${it.cardId}" }) { card ->
                    InsightCard(card) { cardId = card.cardId }
                }
            }

            item { SectionTitle("Transactions") }
            if (d != null && d.transactions.isEmpty()) {
                item { EmptyText("No transactions yet.") }
            }
            if (d != null) {
                items(d.transactions, key = { it.transactionId }) { t -> TxnRow(t) { txnId = t.transactionId } }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = Charcoal,
            contentColor = Cream,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp)
        ) { Icon(Icons.Default.Add, contentDescription = "Add") }
    }

    if (selectedTxn != null) TxnSheet(selectedTxn, state, vm) { txnId = null }
    if (selectedBank != null) BankDialog(selectedBank, state.loading, vm) { bankId = null }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = WarmWhite,
            title = { Text("Log out?") },
            text = { Text("You can log in again with another mobile number.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    vm.logout()
                }) { Text("Log out") }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Header(
    user: User?,
    lastUpdated: Long?,
    loading: Boolean,
    transactions: List<Txn>,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    val today = LocalDate.now()
    val monthTxns = transactions.filter {
        val date = LocalDate.parse(it.transactionDate)
        date.year == today.year && date.month == today.month
    }
    val credit = monthTxns.filter { it.isCredit }.sumOf { it.amount }
    val debit = monthTxns.filter { !it.isCredit }.sumOf { it.amount }

    Column(
        Modifier
            .fillMaxWidth()
            .background(Charcoal, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(user?.name ?: "Ledger", style = MaterialTheme.typography.headlineSmall, color = Cream, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(user?.mobileNumber ?: "", style = MaterialTheme.typography.bodyMedium, color = Sand)
                Text(
                    if (lastUpdated != null) "Updated ${fmtMillis(lastUpdated)}" else "Not updated",
                    style = MaterialTheme.typography.bodySmall,
                    color = Sand.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = onRefresh, enabled = !loading) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Sand)
                else Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Cream)
            }
            TextButton(onClick = onLogout) { Text("Log out", color = Sand) }
        }

        Spacer(Modifier.height(16.dp))
        Text("This month", style = MaterialTheme.typography.labelLarge, color = Sand)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MonthStat("Credit", rupees(credit), CreditGreen, Modifier.weight(1f))
            MonthStat("Debit", rupees(debit), DebitRed, Modifier.weight(1f))
            MonthStat("Net", rupees(credit - debit), if (credit - debit >= 0) CreditGreen else DebitRed, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MonthStat(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Cream.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Sand)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 10.dp)
    )
}

@Composable
private fun EmptyText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
}

@Composable
private fun InsightCard(card: CardSummary, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val activity = (card.credit + card.debit).coerceAtLeast(0.01)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(card.card, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${card.categories.size} categories · ${card.transactionCount} txns",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    rupees(card.net),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (card.net >= 0) CreditGreen else DebitRed
                )
            }
            Spacer(Modifier.height(12.dp))
            SplitBar(card.credit / activity, card.debit / activity)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("Credit ${rupees(card.credit)}", color = CreditGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text("Debit ${rupees(card.debit)}", color = DebitRed, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun BankCard(bank: UserBank, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.width(176.dp).clip(shape).clickable(onClick = onClick)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(5.dp).background(Sand))
            Column(Modifier.padding(16.dp)) {
                Text(bank.bankName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(rupees(bank.currentBalance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TxnRow(t: Txn, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val accent = if (t.isCredit) CreditGreen else DebitRed
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = WarmWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(shape)
            .clickable(onClick = onClick)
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
                Spacer(Modifier.height(2.dp))
                Text(
                    "${fmtDate(t.transactionDate)} • ${t.bankName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                signedRupees(t.amount, t.isCredit),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun SplitBar(creditShare: Double, debitShare: Double) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(Sand.copy(alpha = 0.35f))
    ) {
        if (creditShare > 0) {
            Box(Modifier.weight(creditShare.toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(CreditGreen))
        }
        if (debitShare > 0) {
            Box(Modifier.weight(debitShare.toFloat().coerceAtLeast(0.01f)).fillMaxHeight().background(DebitRed))
        }
    }
}
