package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.catalog.ArfinFeatureCatalog
import com.example.core.FinancialCalculators
import com.example.ui.components.NeumorphicSurface
import com.example.ui.theme.ArfinCoral
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaSkyBlue
import com.example.viewmodel.ArfinWorkspaceViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinMarketsScreen(
    viewModel: ArfinWorkspaceViewModel,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    val snapshot by viewModel.marketSnapshot.collectAsStateWithLifecycle()
    val isLoading by viewModel.isMarketsLoading.collectAsStateWithLifecycle()
    val marketBrief by viewModel.marketBrief.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Live Feeds, 1=Calculators, 2=AI Analyst
    var amountInput by remember { mutableStateOf("100") }
    var fromCurrency by remember { mutableStateOf("USD") }
    var toCurrency by remember { mutableStateOf("BDT") }

    // Calculators state
    var calcMode by remember { mutableStateOf("EMI") }
    var principalStr by remember { mutableStateOf("500000") }
    var rateStr by remember { mutableStateOf("9.5") }
    var tenureStr by remember { mutableStateOf("36") }
    var briefTopic by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Markets & Finance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        snapshot?.statusNote?.ifBlank { "Live FX, Crypto & Calculators" } ?: "Syncing live markets...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("markets_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { viewModel.refreshMarkets() }, enabled = !isLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Markets")
                }
            }
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Live FX & Crypto") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Calculators") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("AI Analyst") })
        }

        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (selectedTab == 0) {
                item {
                    NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Live Currency Converter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { amountInput = it },
                                label = { Text("Amount ($fromCurrency)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val currencies = remember(snapshot) {
                                val keys = snapshot?.fxRates?.keys?.toList().orEmpty()
                                if (keys.isEmpty()) listOf("USD", "BDT", "INR", "EUR", "GBP", "AED") else keys
                            }
                            Text("From:", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(currencies) { code ->
                                    FilterChip(selected = fromCurrency == code, onClick = { fromCurrency = code }, label = { Text(code) })
                                }
                            }
                            Text("To:", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(currencies) { code ->
                                    FilterChip(selected = toCurrency == code, onClick = { toCurrency = code }, label = { Text(code) })
                                }
                            }
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            val rates = snapshot?.fxRates.orEmpty()
                            val fromRate = rates[fromCurrency] ?: if (fromCurrency == "USD") 1.0 else 0.0
                            val toRate = rates[toCurrency] ?: if (toCurrency == "USD") 1.0 else 0.0
                            val converted = if (fromRate > 0.0 && toRate > 0.0) (amt / fromRate) * toRate else null
                            Text(
                                text = converted?.let {
                                    String.format(Locale.US, "%.2f %s = %.2f %s", amt, fromCurrency, it, toCurrency)
                                } ?: "Tap Refresh when online to sync live FX rates.",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MayaSkyBlue
                            )
                        }
                    }
                }

                item {
                    Text("Live Crypto Markets (USD)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                val tickers = snapshot?.cryptoTickers.orEmpty()
                if (tickers.isEmpty()) {
                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Crypto feed unavailable offline. Connect internet and tap Refresh.",
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(tickers, key = { it.id }) { t ->
                        val positive = t.change24hPct >= 0.0
                        NeumorphicSurface(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${t.name} (${t.symbol})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("CoinGecko Live Spot", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        String.format(Locale.US, "$%,.2f", t.priceUsd),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        String.format(Locale.US, "%+.2f%% (24h)", t.change24hPct),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (positive) ArfinEmerald else ArfinCoral
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("EMI", "SIP", "Compound").forEach { mode ->
                            FilterChip(
                                selected = calcMode == mode,
                                onClick = {
                                    calcMode = mode
                                    when (mode) {
                                        "EMI" -> { principalStr = "500000"; rateStr = "9.5"; tenureStr = "36" }
                                        "SIP" -> { principalStr = "5000"; rateStr = "12.0"; tenureStr = "10" }
                                        else -> { principalStr = "100000"; rateStr = "8.0"; tenureStr = "5" }
                                    }
                                },
                                label = { Text(mode) }
                            )
                        }
                    }
                }

                item {
                    NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = principalStr,
                                onValueChange = { principalStr = it },
                                label = {
                                    Text(if (calcMode == "SIP") "Monthly Investment" else "Principal Amount")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = rateStr,
                                onValueChange = { rateStr = it },
                                label = { Text("Annual Interest / Return (%)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = tenureStr,
                                onValueChange = { tenureStr = it },
                                label = { Text(if (calcMode == "EMI") "Tenure (Months)" else "Duration (Years)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val p = principalStr.toDoubleOrNull() ?: 0.0
                            val r = rateStr.toDoubleOrNull() ?: 0.0
                            val t = tenureStr.toIntOrNull() ?: 0

                            when (calcMode) {
                                "EMI" -> {
                                    val (emi, interest, total) = FinancialCalculators.calculateEmi(p, r, t)
                                    Text(String.format(Locale.US, "Monthly EMI: %,.2f", emi), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MayaSkyBlue)
                                    Text(String.format(Locale.US, "Total Interest: %,.2f • Total Payable: %,.2f", interest, total), style = MaterialTheme.typography.bodyMedium)
                                }
                                "SIP" -> {
                                    val (fv, invested, gain) = FinancialCalculators.calculateSipFutureValue(p, r, t)
                                    Text(String.format(Locale.US, "Estimated Value: %,.2f", fv), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ArfinEmerald)
                                    Text(String.format(Locale.US, "Invested: %,.2f • Est. Gain: %,.2f", invested, gain), style = MaterialTheme.typography.bodyMedium)
                                }
                                else -> {
                                    val (total, gain) = FinancialCalculators.calculateCompoundInterest(p, r, t)
                                    Text(String.format(Locale.US, "Maturity Amount: %,.2f", total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MayaSkyBlue)
                                    Text(String.format(Locale.US, "Interest Earned (Quarterly): %,.2f", gain), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = briefTopic,
                        onValueChange = { briefTopic = it },
                        label = { Text("Ask about Gold, USD/BDT, BTC, Stocks, or Macro...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.generateMarketBrief(briefTopic) },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Live AI Market Brief")
                    }
                }
                if (marketBrief.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(marketBrief, style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { onSpeakText(marketBrief) }) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Read Brief Aloud")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinMarketingScreen(
    viewModel: ArfinWorkspaceViewModel,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val marketingTools = remember {
        ArfinFeatureCatalog.allTools.filter { it.categoryId == "marketing_seo" && it.targetRoute == null }
    }
    var selectedTool by remember { mutableStateOf(marketingTools.first()) }
    var campaignInput by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Auto") }

    val output by viewModel.toolOutput.collectAsStateWithLifecycle()
    val isBusy by viewModel.isToolBusy.collectAsStateWithLifecycle()
    val error by viewModel.toolError.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Marketing & Growth Hub", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${marketingTools.size} interactive creator & SEO tools", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            navigationIcon = {
                IconButton(onClick = {
                    viewModel.clearToolOutput()
                    onBack()
                }, modifier = Modifier.testTag("marketing_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Text("Select Marketing Generator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(marketingTools, key = { it.id }) { tool ->
                        FilterChip(
                            selected = selectedTool.id == tool.id,
                            onClick = { selectedTool = tool },
                            label = { Text(tool.title) }
                        )
                    }
                }
            }

            item {
                NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(selectedTool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(selectedTool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Auto", "Bengali", "English", "Hindi").forEach { lang ->
                                FilterChip(selected = targetLanguage == lang, onClick = { targetLanguage = lang }, label = { Text(lang) })
                            }
                        }

                        OutlinedTextField(
                            value = campaignInput,
                            onValueChange = { campaignInput = it },
                            label = { Text(selectedTool.inputHint) },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("marketing_input")
                        )

                        Button(
                            onClick = { viewModel.runCatalogTool(selectedTool, campaignInput, targetLanguage) },
                            enabled = !isBusy && campaignInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Crafting Campaign...")
                            } else {
                                Icon(Icons.Default.Campaign, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate ${selectedTool.title}")
                            }
                        }
                    }
                }
            }

            error?.let { err ->
                item { Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }

            if (output.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(output, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onSpeakText(output) }) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Speak")
                                }
                                TextButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(selectedTool.title, output))
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
