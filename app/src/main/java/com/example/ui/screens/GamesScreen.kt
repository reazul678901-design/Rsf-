package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.Game2048Engine
import com.example.core.MoveDir
import com.example.core.TicTacToeEngine
import com.example.ui.components.NeumorphicSurface
import com.example.ui.theme.ArfinAmber
import com.example.ui.theme.ArfinEmerald
import com.example.ui.theme.MayaSkyBlue
import com.example.viewmodel.ArfinWorkspaceViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArfinGamesScreen(
    viewModel: ArfinWorkspaceViewModel,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedGame by remember { mutableIntStateOf(0) } // 0=TTT, 1=2048, 2=Memory, 3=AI Trivia & RPG
    val gameAiOut by viewModel.gameAiOutput.collectAsStateWithLifecycle()
    val isGameAiBusy by viewModel.isGameAiBusy.collectAsStateWithLifecycle()

    // Tic-Tac-Toe state
    var tttBoard by remember { mutableStateOf(List(9) { "" }) }
    var tttWinner by remember { mutableStateOf<String?>(null) }
    var tttWins by remember { mutableIntStateOf(0) }
    var tttDraws by remember { mutableIntStateOf(0) }
    var tttLosses by remember { mutableIntStateOf(0) }

    // 2048 state
    var g2048 by remember { mutableStateOf(Game2048Engine.newGame()) }
    var best2048 by remember { mutableIntStateOf(0) }

    // Memory Flip state
    val symbols = remember { listOf("A", "B", "C", "D", "E", "F", "G", "H") }
    var memCards by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var matchedIndices by remember { mutableStateOf(setOf<Int>()) }
    var flippedIndices by remember { mutableStateOf(listOf<Int>()) }
    var memMoves by remember { mutableIntStateOf(0) }

    // AI Trivia & RPG
    var triviaTopic by remember { mutableStateOf("Science & World GK") }
    var rpgAction by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text("Games with ARFIN", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Tic-Tac-Toe • 2048 • Memory • AI Arena", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("games_back")) {
                    Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Back")
                }
            }
        )

        ScrollableTabRow(selectedTabIndex = selectedGame, edgePadding = 12.dp) {
            Tab(selected = selectedGame == 0, onClick = { selectedGame = 0 }, text = { Text("Tic-Tac-Toe") })
            Tab(selected = selectedGame == 1, onClick = { selectedGame = 1 }, text = { Text("2048 Puzzle") })
            Tab(selected = selectedGame == 2, onClick = { selectedGame = 2 }, text = { Text("Memory Flip") })
            Tab(selected = selectedGame == 3, onClick = { selectedGame = 3 }, text = { Text("AI Trivia & RPG") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            when (selectedGame) {
                0 -> {
                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("You (X) vs ARFIN Unbeatable AI (O)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Wins: $tttWins • Draws: $tttDraws • ARFIN: $tttLosses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (row in 0 until 3) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            for (col in 0 until 3) {
                                                val idx = row * 3 + col
                                                val mark = tttBoard[idx]
                                                Surface(
                                                    onClick = {
                                                        if (tttWinner == null && mark.isEmpty()) {
                                                            val afterHuman = tttBoard.toMutableList().apply { set(idx, "X") }
                                                            val w1 = TicTacToeEngine.checkWinner(afterHuman)
                                                            if (w1 != null) {
                                                                tttBoard = afterHuman
                                                                tttWinner = w1
                                                                if (w1 == "X") tttWins++ else if (w1 == "DRAW") tttDraws++
                                                            } else {
                                                                val aiIdx = TicTacToeEngine.bestAiMove(afterHuman)
                                                                val afterAi = if (aiIdx >= 0) afterHuman.toMutableList().apply { set(aiIdx, "O") } else afterHuman
                                                                val w2 = TicTacToeEngine.checkWinner(afterAi)
                                                                tttBoard = afterAi
                                                                tttWinner = w2
                                                                if (w2 == "O") tttLosses++ else if (w2 == "DRAW") tttDraws++
                                                            }
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.size(86.dp).testTag("ttt_cell_$idx")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = mark,
                                                            fontSize = 32.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (mark == "X") MayaSkyBlue else ArfinAmber
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                tttWinner?.let { w ->
                                    Text(
                                        text = when (w) {
                                            "X" -> "You Won!"
                                            "O" -> "ARFIN Wins!"
                                            else -> "It's a Draw!"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = ArfinEmerald
                                    )
                                }

                                Button(
                                    onClick = {
                                        tttBoard = List(9) { "" }
                                        tttWinner = null
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("New Round")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Score: ${g2048.score}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MayaSkyBlue)
                                    Text("Best: $best2048", style = MaterialTheme.typography.titleMedium)
                                }

                                val handleMove: (MoveDir) -> Unit = { dir ->
                                    val next = Game2048Engine.slide(g2048, dir)
                                    g2048 = next
                                    if (next.score > best2048) best2048 = next.score
                                }

                                var dragTotalX by remember { mutableFloatStateOf(0f) }
                                var dragTotalY by remember { mutableFloatStateOf(0f) }

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF1E293B))
                                        .padding(10.dp)
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { dragTotalX = 0f; dragTotalY = 0f },
                                                onDragEnd = {
                                                    if (abs(dragTotalX) > abs(dragTotalY) && abs(dragTotalX) > 30f) {
                                                        handleMove(if (dragTotalX > 0) MoveDir.RIGHT else MoveDir.LEFT)
                                                    } else if (abs(dragTotalY) > 30f) {
                                                        handleMove(if (dragTotalY > 0) MoveDir.DOWN else MoveDir.UP)
                                                    }
                                                },
                                                onDrag = { _, dragAmount ->
                                                    dragTotalX += dragAmount.x
                                                    dragTotalY += dragAmount.y
                                                }
                                            )
                                        }
                                ) {
                                    for (r in 0 until 4) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            for (c in 0 until 4) {
                                                val v = g2048.grid[r * 4 + c]
                                                val tileBg = when (v) {
                                                    0 -> Color(0xFF334155)
                                                    2 -> Color(0xFFE0F2FE)
                                                    4 -> Color(0xFFBAE6FD)
                                                    8 -> Color(0xFF7DD3FC)
                                                    16 -> Color(0xFF38BDF8)
                                                    32 -> Color(0xFFFDE68A)
                                                    64 -> Color(0xFFFBBF24)
                                                    128 -> Color(0xFFF97316)
                                                    else -> Color(0xFF10B981)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(66.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(tileBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (v > 0) {
                                                        Text(
                                                            text = "$v",
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = if (v >= 1000) 16.sp else 20.sp,
                                                            color = if (v <= 32) Color(0xFF0F172A) else Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Accessible Arrow Pad + Restart
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { handleMove(MoveDir.LEFT) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Left") }
                                    OutlinedButton(onClick = { handleMove(MoveDir.UP) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Up") }
                                    OutlinedButton(onClick = { handleMove(MoveDir.DOWN) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Down") }
                                    OutlinedButton(onClick = { handleMove(MoveDir.RIGHT) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Right") }
                                }

                                if (g2048.isGameOver) {
                                    Text("Game Over! Final Score: ${g2048.score}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { g2048 = Game2048Engine.newGame() },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Restart 2048")
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Memory Matrix Flip (8 Pairs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Moves: $memMoves • Matched: ${matchedIndices.size / 2}/8", style = MaterialTheme.typography.labelMedium)

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    for (r in 0 until 4) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            for (c in 0 until 4) {
                                                val idx = r * 4 + c
                                                val revealed = idx in matchedIndices || idx in flippedIndices
                                                Surface(
                                                    onClick = {
                                                        if (!revealed && flippedIndices.size < 2) {
                                                            val nextFlip = flippedIndices + idx
                                                            if (nextFlip.size == 2) {
                                                                memMoves++
                                                                val a = nextFlip[0]
                                                                val b = nextFlip[1]
                                                                if (memCards[a] == memCards[b]) {
                                                                    matchedIndices = matchedIndices + a + b
                                                                    flippedIndices = emptyList()
                                                                } else {
                                                                    flippedIndices = nextFlip
                                                                }
                                                            } else {
                                                                flippedIndices = nextFlip
                                                            }
                                                        } else if (flippedIndices.size == 2) {
                                                            flippedIndices = listOf(idx)
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = when {
                                                        idx in matchedIndices -> ArfinEmerald.copy(alpha = 0.25f)
                                                        revealed -> MayaSkyBlue.copy(alpha = 0.25f)
                                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                                    },
                                                    modifier = Modifier.size(68.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = if (revealed) memCards[idx] else "?",
                                                            fontSize = 24.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (matchedIndices.size == 16) {
                                    Text("Cleared in $memMoves moves!", color = ArfinEmerald, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        memCards = (symbols + symbols).shuffled()
                                        matchedIndices = emptySet()
                                        flippedIndices = emptyList()
                                        memMoves = 0
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Shuffle & Reset") }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("AI Trivia & Riddle Arena", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = triviaTopic,
                                    onValueChange = { triviaTopic = it },
                                    label = { Text("Quiz Topic (Cricket, Anime, Coding, History...)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            viewModel.runGameAiPrompt("Host a 5-question interactive quiz on \"$triviaTopic\" with 4 options each and answers hidden at the bottom.")
                                        },
                                        enabled = !isGameAiBusy,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Start Quiz") }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.runGameAiPrompt("Give 3 clever brain-teaser riddles on \"$triviaTopic\" with hints and solutions at the end.")
                                        },
                                        enabled = !isGameAiBusy,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Riddles") }
                                }
                            }
                        }
                    }

                    item {
                        NeumorphicSurface(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Text Adventure RPG with ARFIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = rpgAction,
                                    onValueChange = { rpgAction = it },
                                    label = { Text("Enter setting or next move (e.g. Open neon vault)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val prompt = if (gameAiOut.isBlank()) {
                                            "Start an immersive sci-fi/fantasy text RPG adventure for: \"${rpgAction.ifBlank { "Cyberpunk Dhaka detective" }}\". Track HP: 100 and give 3 numbered choices."
                                        } else {
                                            "Continue this text RPG adventure. Previous scene summary: ${gameAiOut.takeLast(500)}\nPlayer action: \"$rpgAction\". Update HP/inventory and give 3 next choices."
                                        }
                                        viewModel.runGameAiPrompt(prompt)
                                        rpgAction = ""
                                    },
                                    enabled = !isGameAiBusy,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(if (gameAiOut.isBlank()) "Start New RPG Adventure" else "Play Next Turn")
                                }
                            }
                        }
                    }

                    if (isGameAiBusy) {
                        item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                    }

                    if (gameAiOut.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(gameAiOut, style = MaterialTheme.typography.bodyMedium)
                                    TextButton(onClick = { onSpeakText(gameAiOut) }) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Narrate Aloud")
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
