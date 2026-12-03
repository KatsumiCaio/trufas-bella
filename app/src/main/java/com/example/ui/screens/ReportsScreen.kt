package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.OrderModel
import com.example.ui.viewmodel.OrderViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MonthlyData(
    val month: String,
    val revenue: Double,
    val truffles: Int,
    val paid: Double,
    val pending: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(viewModel: OrderViewModel) {
    val orders by viewModel.allOrders.collectAsState()
    var selectedPeriod by remember { mutableStateOf("Mensal") } // "Diário", "Semanal", "Mensal"

    val totalRevenue = orders.sumOf { it.totalPrice }
    val totalTruffles = orders.sumOf { it.totalQuantity }
    val totalPaid = orders.filter { it.isPaid }.sumOf { it.totalPrice }
    val totalPending = orders.filter { !it.isPaid }.sumOf { it.totalPrice }

    // Period grouping logic
    val dateFormatDay = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    val dateFormatMonth = SimpleDateFormat("MM/yyyy", Locale("pt", "BR"))

    val monthlyList = remember(orders) {
        orders.groupBy {
            if (it.monthKey.isNotBlank()) it.monthKey else dateFormatMonth.format(Date(it.dateMillis))
        }.map { (month, list) ->
            MonthlyData(
                month = month,
                revenue = list.sumOf { it.totalPrice },
                truffles = list.sumOf { it.totalQuantity },
                paid = list.filter { it.isPaid }.sumOf { it.totalPrice },
                pending = list.filter { !it.isPaid }.sumOf { it.totalPrice }
            )
        }.sortedByDescending { it.month }
    }

    val availableMonths = remember(orders) {
        orders.map { 
            if (it.monthKey.isNotBlank()) it.monthKey else dateFormatMonth.format(Date(it.dateMillis))
        }.distinct().sortedDescending()
    }

    var selectedRankingMonth by remember { mutableStateOf("Geral") }

    LaunchedEffect(availableMonths) {
        if (selectedRankingMonth != "Geral" && !availableMonths.contains(selectedRankingMonth)) {
            selectedRankingMonth = "Geral"
        }
    }

    val filteredRankingOrders = remember(orders, selectedRankingMonth) {
        if (selectedRankingMonth == "Geral") {
            orders
        } else {
            orders.filter { 
                val mKey = if (it.monthKey.isNotBlank()) it.monthKey else dateFormatMonth.format(Date(it.dateMillis))
                mKey == selectedRankingMonth
            }
        }
    }

    // Aggregate client purchases (Ranking) for selected period
    val clientRanking = filteredRankingOrders.groupBy { it.clientName }
        .map { (client, list) ->
            client to list.sumOf { it.totalQuantity }
        }
        .sortedByDescending { it.second }

    val periodGroupedData = remember(orders, selectedPeriod) {
        when (selectedPeriod) {
            "Diário" -> {
                orders.groupBy { dateFormatDay.format(Date(it.dateMillis)) }
                    .mapValues { entry -> entry.value.sumOf { it.totalPrice } }
                    .toSortedMap(compareByDescending { it })
            }
            "Semanal" -> {
                orders.groupBy { "${it.monthKey} - Sem ${it.weekOfMonth}" }
                    .mapValues { entry -> entry.value.sumOf { it.totalPrice } }
                    .toSortedMap(compareByDescending { it })
            }
            else -> { // Mensal
                orders.groupBy {
                    if (it.monthKey.isNotBlank()) it.monthKey else dateFormatMonth.format(Date(it.dateMillis))
                }.mapValues { entry -> entry.value.sumOf { it.totalPrice } }
                .toSortedMap(compareByDescending { it })
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Relatórios & Vendas por Período", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General Revenue Summary Card with Monthly Breakdown
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Resumo Geral & Mensal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Geral", style = MaterialTheme.typography.bodySmall)
                                Text("R$ %.2f".format(totalRevenue), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Trufas", style = MaterialTheme.typography.bodySmall)
                                Text("$totalTruffles und", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF2E7D32)))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Recebido: R$ %.2f".format(totalPaid), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFE65100)))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pendente: R$ %.2f".format(totalPending), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("Faturamento e Lucro por Mês", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                        if (monthlyList.isEmpty()) {
                            Text("Nenhum registro mensal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                monthlyList.forEach { m ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Mês: ${m.month}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "R$ %.2f".format(m.revenue),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Black,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Trufas: ${m.truffles} und", style = MaterialTheme.typography.bodySmall)
                                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    Text("Rec: R$ %.2f".format(m.paid), style = MaterialTheme.typography.bodySmall, color = Color(0xFF2E7D32), fontWeight = FontWeight.Medium)
                                                    Text("Pend: R$ %.2f".format(m.pending), style = MaterialTheme.typography.bodySmall, color = Color(0xFFE65100), fontWeight = FontWeight.Medium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Period Selector & Chart Card (Diário / Semanal / Mensal)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Vendas por Período", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Period Filter Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Diário", "Semanal", "Mensal").forEach { period ->
                                FilterChip(
                                    selected = selectedPeriod == period,
                                    onClick = { selectedPeriod = period },
                                    label = { Text(period) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (periodGroupedData.isEmpty()) {
                            Text("Nenhum dado de vendas para o período selecionado.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        } else {
                            val maxPeriodValue = periodGroupedData.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                periodGroupedData.forEach { (label, revenue) ->
                                    val fraction = (revenue / maxPeriodValue).toFloat().coerceIn(0.05f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("R$ %.2f".format(revenue), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        LinearProgressIndicator(
                                            progress = { fraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(7.dp)),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Truffle Type Chart Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TruffleTypeChart(orders = orders)
                    }
                }
            }

            // Client Ranking Card (with Month Filter & Winner Highlight)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ranking de Clientes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        val chipOptions = listOf("Geral") + availableMonths
                        if (chipOptions.size > 1) {
                            ScrollableTabRow(
                                selectedTabIndex = chipOptions.indexOf(selectedRankingMonth).coerceAtLeast(0),
                                edgePadding = 0.dp,
                                containerColor = Color.Transparent,
                                divider = {}
                            ) {
                                chipOptions.forEach { month ->
                                    Tab(
                                        selected = selectedRankingMonth == month,
                                        onClick = { selectedRankingMonth = month },
                                        text = { 
                                            Text(
                                                text = if (month == "Geral") "Geral" else month,
                                                fontWeight = if (selectedRankingMonth == month) FontWeight.Bold else FontWeight.Normal
                                            ) 
                                        }
                                    )
                                }
                            }
                        }

                        if (clientRanking.isNotEmpty() && selectedRankingMonth != "Geral") {
                            val topClient = clientRanking.first()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "🏆 Vencedor(a) de $selectedRankingMonth:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = "${topClient.first} (${topClient.second} trufas) - Ganhou 1 trufa grátis!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (clientRanking.isEmpty()) {
                            Text("Nenhum dado de cliente para o período selecionado.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                clientRanking.forEachIndexed { index, (client, qty) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (index == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(8.dp))
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${index + 1}º",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.width(32.dp)
                                            )
                                            Text(
                                                text = client,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "$qty trufas",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TruffleTypeChart(orders: List<OrderModel>) {
    val flavorSalesMap = mutableMapOf<String, Int>()
    orders.forEach { order ->
        order.flavorQuantities.forEach { (name, qty) ->
            flavorSalesMap[name] = (flavorSalesMap[name] ?: 0) + qty
        }
    }
    val flavorList = flavorSalesMap.entries.map { it.key to it.value }.sortedByDescending { it.second }
    val maxFlavorCount = flavorList.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Vendas por Tipo de Trufa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (flavorList.isEmpty()) {
            Text("Nenhuma venda registrada ainda.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                flavorList.forEach { (flavor, count) ->
                    val fraction = (count.toFloat() / maxFlavorCount).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(flavor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("$count und", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}
