package com.example.engine

import kotlin.math.abs
import kotlin.math.sqrt

data class WhiteboardStep(
    val number: Int,
    val title: String,
    val expression: String,
    val spokenExplanation: String
)

/**
 * Step-by-step Whiteboard Teacher solver for mathematics & study questions.
 * Works 100% offline for arithmetic, percentages, linear equations (ax + b = c),
 * quadratic equations (ax^2 + bx + c = 0), and multiplication tables.
 */
object WhiteboardSolver {

    fun solve(rawQuestion: String): List<WhiteboardStep> {
        val q = rawQuestion.trim()
        if (q.isBlank()) {
            return listOf(
                WhiteboardStep(1, "Ask a question", "Example: 2x + 6 = 14", "Type or speak any math question and I will solve it step by step on this whiteboard!")
            )
        }
        val lower = q.lowercase()

        // 1. Percentage: e.g. "20% of 500"
        Regex("""(\d+(?:\.\d+)?)\s*%\s*of\s*(\d+(?:\.\d+)?)""").find(lower)?.let { m ->
            val p = m.groupValues[1].toDouble()
            val total = m.groupValues[2].toDouble()
            val ans = (p / 100.0) * total
            return listOf(
                WhiteboardStep(1, "Write formula", "Percentage = (P / 100) × Total", "We want $p percent of $total."),
                WhiteboardStep(2, "Substitute values", "($p / 100) × $total", "First divide $p by 100 to get ${p / 100.0}."),
                WhiteboardStep(3, "Multiply", "${p / 100.0} × $total = $ans", "Multiply by $total — final answer is $ans!")
            )
        }

        // 2. Linear equation: e.g. "2x + 6 = 14" or "3x - 5 = 10"
        Regex("""(-?\d*)x\s*([+-])\s*(\d+(?:\.\d+)?)\s*=\s*(-?\d+(?:\.\d+)?)""").find(lower.replace(" ", ""))?.let { m ->
            val aStr = m.groupValues[1]
            val a = when (aStr) { "", "+" -> 1.0; "-" -> -1.0; else -> aStr.toDoubleOrNull() ?: 1.0 }
            val op = m.groupValues[2]
            val b = m.groupValues[3].toDouble()
            val c = m.groupValues[4].toDouble()
            val rhs = if (op == "+") c - b else c + b
            val x = rhs / a
            return listOf(
                WhiteboardStep(1, "Given equation", "${a}x $op $b = $c", "Let's isolate x step by step."),
                WhiteboardStep(2, "Move constant", "${a}x = $c ${if (op == "+") "-" else "+"} $b = $rhs", "Move $b to the other side by flipping its sign."),
                WhiteboardStep(3, "Divide by $a", "x = $rhs / $a = $x", "Now divide both sides by $a. So x equals $x!")
            )
        }

        // 3. Quadratic formula: "ax^2 + bx + c = 0"
        Regex("""(-?\d*)x\^2([+-]\d*)x([+-]\d+)=0""").find(lower.replace(" ", ""))?.let { m ->
            val a = when (m.groupValues[1]) { "", "+" -> 1.0; "-" -> -1.0; else -> m.groupValues[1].toDouble() }
            val b = when (m.groupValues[2]) { "", "+" -> 1.0; "-" -> -1.0; else -> m.groupValues[2].toDouble() }
            val c = m.groupValues[3].toDouble()
            val disc = b * b - 4 * a * c
            val steps = mutableListOf(
                WhiteboardStep(1, "Identify coefficients", "a = $a,  b = $b,  c = $c", "Using quadratic formula: x = (-b ± √D) / 2a."),
                WhiteboardStep(2, "Discriminant D = b² - 4ac", "D = ($b)² - 4($a)($c) = $disc", "Discriminant equals $disc.")
            )
            if (disc >= 0) {
                val r1 = (-b + sqrt(disc)) / (2 * a)
                val r2 = (-b - sqrt(disc)) / (2 * a)
                steps.add(WhiteboardStep(3, "Compute roots", "x₁ = $r1 ,  x₂ = $r2", "Two real solutions are $r1 and $r2!"))
            } else {
                steps.add(WhiteboardStep(3, "Complex roots", "D < 0 → imaginary roots", "Since D is negative, roots are complex numbers involving i√${abs(disc)}."))
            }
            return steps
        }

        // 4. Table: e.g. "table of 7"
        Regex("""table\s+(?:of\s+)?(\d+)""").find(lower)?.let { m ->
            val n = m.groupValues[1].toInt()
            val first5 = (1..5).joinToString("  |  ") { "$n×$it=${n * it}" }
            val next5 = (6..10).joinToString("  |  ") { "$n×$it=${n * it}" }
            return listOf(
                WhiteboardStep(1, "Multiplication Table of $n", first5, "Here is the table of $n from 1 to 5."),
                WhiteboardStep(2, "Continued (6 to 10)", next5, "And from 6 to 10. Practice reading it aloud!")
            )
        }

        // 5. Simple arithmetic: a + b, a - b, a * b, a / b
        Regex("""(-?\d+(?:\.\d+)?)\s*([+\-*/x×÷])\s*(-?\d+(?:\.\d+)?)""").find(lower)?.let { m ->
            val a = m.groupValues[1].toDouble()
            val op = m.groupValues[2]
            val b = m.groupValues[3].toDouble()
            val ans = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*", "x", "×" -> a * b
                "/", "÷" -> if (b != 0.0) a / b else Double.NaN
                else -> Double.NaN
            }
            return listOf(
                WhiteboardStep(1, "Write expression", "$a $op $b", "Let's calculate $a $op $b carefully."),
                WhiteboardStep(2, "Final Result", "$a $op $b = $ans", if (ans.isNaN()) "Cannot divide by zero!" else "The answer is $ans.")
            )
        }

        // 6. General study question breakdown
        return listOf(
            WhiteboardStep(1, "Understand the Question", q, "Let's break down this question into clear ideas."),
            WhiteboardStep(2, "Key Concept", "Identify definitions, formulas, or facts related to: \"$q\"", "Think about what main rule or chapter applies here."),
            WhiteboardStep(3, "Teacher Tip", "Add a free Gemini/Groq key in Settings for full AI-written lessons on any topic.", "You can also ask me to explain this in Urdu or English!")
        )
    }
}
