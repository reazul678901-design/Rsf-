package com.example.core

import kotlin.random.Random

object TicTacToeEngine {
    private val winLines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun checkWinner(board: List<String>): String? {
        for (line in winLines) {
            val a = board[line[0]]
            if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) return a
        }
        return if (board.none { it.isEmpty() }) "DRAW" else null
    }

    fun bestAiMove(board: List<String>, aiMark: String = "O", humanMark: String = "X"): Int {
        var bestScore = Int.MIN_VALUE
        var bestIdx = -1
        for (i in board.indices) {
            if (board[i].isEmpty()) {
                val next = board.toMutableList().apply { set(i, aiMark) }
                val score = minimax(next, 0, false, aiMark, humanMark)
                if (score > bestScore) {
                    bestScore = score
                    bestIdx = i
                }
            }
        }
        return bestIdx
    }

    private fun minimax(
        board: List<String>,
        depth: Int,
        isMaximizing: Boolean,
        aiMark: String,
        humanMark: String
    ): Int {
        when (checkWinner(board)) {
            aiMark -> return 10 - depth
            humanMark -> return depth - 10
            "DRAW" -> return 0
        }
        if (isMaximizing) {
            var best = Int.MIN_VALUE
            for (i in board.indices) {
                if (board[i].isEmpty()) {
                    val next = board.toMutableList().apply { set(i, aiMark) }
                    best = maxOf(best, minimax(next, depth + 1, false, aiMark, humanMark))
                }
            }
            return best
        } else {
            var best = Int.MAX_VALUE
            for (i in board.indices) {
                if (board[i].isEmpty()) {
                    val next = board.toMutableList().apply { set(i, humanMark) }
                    best = minOf(best, minimax(next, depth + 1, true, aiMark, humanMark))
                }
            }
            return best
        }
    }
}

enum class MoveDir { UP, DOWN, LEFT, RIGHT }

data class Game2048State(
    val grid: List<Int> = List(16) { 0 },
    val score: Int = 0,
    val isGameOver: Boolean = false
)

object Game2048Engine {
    fun newGame(random: Random = Random.Default): Game2048State {
        val g1 = spawnTile(List(16) { 0 }, random)
        val g2 = spawnTile(g1, random)
        return Game2048State(grid = g2, score = 0, isGameOver = false)
    }

    fun slide(state: Game2048State, dir: MoveDir, random: Random = Random.Default): Game2048State {
        if (state.isGameOver) return state
        val rows = List(4) { r -> List(4) { c -> state.grid[r * 4 + c] } }
        var gained = 0
        val newRows = when (dir) {
            MoveDir.LEFT -> rows.map { row ->
                val (merged, pts) = collapseLeft(row)
                gained += pts
                merged
            }
            MoveDir.RIGHT -> rows.map { row ->
                val (merged, pts) = collapseLeft(row.reversed())
                gained += pts
                merged.reversed()
            }
            MoveDir.UP -> {
                val cols = List(4) { c -> List(4) { r -> rows[r][c] } }
                val mergedCols = cols.map { col ->
                    val (m, pts) = collapseLeft(col)
                    gained += pts
                    m
                }
                List(4) { r -> List(4) { c -> mergedCols[c][r] } }
            }
            MoveDir.DOWN -> {
                val cols = List(4) { c -> List(4) { r -> rows[r][c] } }
                val mergedCols = cols.map { col ->
                    val (m, pts) = collapseLeft(col.reversed())
                    gained += pts
                    m.reversed()
                }
                List(4) { r -> List(4) { c -> mergedCols[c][r] } }
            }
        }
        val flat = newRows.flatten()
        val changed = flat != state.grid
        val nextGrid = if (changed) spawnTile(flat, random) else flat
        return Game2048State(
            grid = nextGrid,
            score = state.score + gained,
            isGameOver = !canMove(nextGrid)
        )
    }

    private fun collapseLeft(line: List<Int>): Pair<List<Int>, Int> {
        val nonZero = line.filter { it != 0 }
        val result = mutableListOf<Int>()
        var pts = 0
        var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val doubled = nonZero[i] * 2
                result.add(doubled)
                pts += doubled
                i += 2
            } else {
                result.add(nonZero[i])
                i += 1
            }
        }
        while (result.size < 4) result.add(0)
        return result to pts
    }

    private fun spawnTile(grid: List<Int>, random: Random): List<Int> {
        val empty = grid.indices.filter { grid[it] == 0 }
        if (empty.isEmpty()) return grid
        val chosen = empty[random.nextInt(empty.size)]
        val value = if (random.nextFloat() < 0.9f) 2 else 4
        return grid.toMutableList().apply { set(chosen, value) }
    }

    private fun canMove(grid: List<Int>): Boolean {
        if (grid.any { it == 0 }) return true
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                val v = grid[r * 4 + c]
                if (c + 1 < 4 && grid[r * 4 + c + 1] == v) return true
                if (r + 1 < 4 && grid[(r + 1) * 4 + c] == v) return true
            }
        }
        return false
    }
}
