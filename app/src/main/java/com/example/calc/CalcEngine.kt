package com.example.calc

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

sealed interface EvalResult {
  data object Empty : EvalResult

  data class Value(val number: BigDecimal, val formatted: String) : EvalResult

  data class Error(val kind: CalcErrorKind) : EvalResult
}

enum class CalcErrorKind {
  DIVIDE_BY_ZERO,
  INVALID,
}

object CalcEngine {
  private val MC = MathContext(16, RoundingMode.HALF_UP)
  private val DISPLAY_SCALE_MAX = 8
  private val BIG_THRESHOLD = BigDecimal("1E12")
  private val SMALL_THRESHOLD = BigDecimal("1E-7")
  private val HUNDRED = BigDecimal(100)

  private val OPERATORS = setOf('+', '-', '*', '/')

  private val symbols = DecimalFormatSymbols(Locale.US)
  private val groupingFormat =
    DecimalFormat("#,##0.########", symbols).apply {
      roundingMode = RoundingMode.HALF_UP
      isGroupingUsed = true
    }
  private val scientificFormat =
    DecimalFormat("0.######E0", symbols).apply {
      roundingMode = RoundingMode.HALF_UP
    }

  fun evaluate(rawExpression: String): EvalResult {
    val trimmed = rawExpression.trim()
    if (trimmed.isEmpty()) return EvalResult.Empty

    val normalized =
      trimmed
        .replace('×', '*')
        .replace('÷', '/')
        .replace('−', '-')
        .replace(",", "")
        .replace(" ", "")

    // Drop trailing binary operators so live preview stays calm while typing
    var safeExpr = normalized
    while (safeExpr.isNotEmpty() && safeExpr.last() in OPERATORS) {
      safeExpr = safeExpr.dropLast(1)
    }
    if (safeExpr.isEmpty()) return EvalResult.Empty

    // Auto-close unmatched opening parentheses for calm live preview
    val openCount = safeExpr.count { it == '(' }
    val closeCount = safeExpr.count { it == ')' }
    if (openCount > closeCount) {
      safeExpr += ")".repeat(openCount - closeCount)
    }

    return try {
      val tokens = tokenize(safeExpr)
      if (tokens.isEmpty()) return EvalResult.Empty
      val value = parseExpression(tokens)
      val clean = normalizeZero(value)
      EvalResult.Value(clean, formatNumber(clean))
    } catch (_: ArithmeticException) {
      EvalResult.Error(CalcErrorKind.DIVIDE_BY_ZERO)
    } catch (_: IllegalArgumentException) {
      EvalResult.Error(CalcErrorKind.INVALID)
    }
  }

  fun formatNumber(value: BigDecimal): String {
    val clean = normalizeZero(value)
    if (clean.compareTo(BigDecimal.ZERO) == 0) return "0"

    val abs = clean.abs()
    if (abs >= BIG_THRESHOLD || abs < SMALL_THRESHOLD) {
      return scientificFormat.format(clean)
    }

    val rounded = clean.setScale(DISPLAY_SCALE_MAX, RoundingMode.HALF_UP).stripTrailingZeros()
    return groupingFormat.format(normalizeZero(rounded))
  }

  fun toPlainToken(value: BigDecimal): String {
    val clean = normalizeZero(value)
    if (clean.compareTo(BigDecimal.ZERO) == 0) return "0"
    val rounded = clean.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
    return normalizeZero(rounded).toPlainString()
  }

  fun formatExpressionForDisplay(rawExpression: String): String {
    if (rawExpression.isEmpty()) return ""
    val sb = StringBuilder()
    var i = 0
    while (i < rawExpression.length) {
      val ch = rawExpression[i]
      when {
        ch.isDigit() || ch == '.' -> {
          val start = i
          while (i < rawExpression.length && (rawExpression[i].isDigit() || rawExpression[i] == '.')) {
            i++
          }
          sb.append(formatNumberToken(rawExpression.substring(start, i)))
          continue
        }
        ch == '+' -> sb.append(" + ")
        ch == '−' || ch == '-' -> {
          val isUnary =
            i == 0 || rawExpression[i - 1] in setOf('+', '−', '-', '×', '*', '÷', '/', '(')
          if (isUnary) sb.append('−') else sb.append(" − ")
        }
        ch == '×' || ch == '*' -> sb.append(" × ")
        ch == '÷' || ch == '/' -> sb.append(" ÷ ")
        ch == '%' -> sb.append('%')
        ch == '(' -> sb.append('(')
        ch == ')' -> sb.append(')')
        else -> sb.append(ch)
      }
      i++
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
  }

  private fun formatNumberToken(token: String): String {
    if (token.isEmpty()) return token
    val parts = token.split('.')
    val intPart = parts[0]
    val groupedInt =
      if (intPart.length > 3) {
        buildString {
          intPart.forEachIndexed { idx, c ->
            if (idx > 0 && (intPart.length - idx) % 3 == 0) append(',')
            append(c)
          }
        }
      } else {
        intPart
      }
    return if (parts.size > 1) "$groupedInt.${parts[1]}" else groupedInt
  }

  private fun normalizeZero(value: BigDecimal): BigDecimal =
    if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value

  private sealed interface Token {
    data class Num(val value: BigDecimal, val hasPercent: Boolean = false) : Token

    data class Op(val symbol: Char) : Token

    data object LParen : Token

    data object RParen : Token
  }

  private fun tokenize(input: String): List<Token> {
    val tokens = mutableListOf<Token>()
    var i = 0
    while (i < input.length) {
      val ch = input[i]
      when {
        ch.isWhitespace() -> i++
        ch == '(' -> {
          // Implicit multiplication when preceded by number, percent, or ')'
          val prev = tokens.lastOrNull()
          if (prev is Token.Num || prev is Token.RParen) {
            tokens.add(Token.Op('*'))
          }
          tokens.add(Token.LParen)
          i++
        }
        ch == ')' -> {
          tokens.add(Token.RParen)
          i++
        }
        ch in OPERATORS -> {
          val prev = tokens.lastOrNull()
          val isUnaryMinus =
            ch == '-' && (prev == null || prev is Token.Op || prev is Token.LParen)
          if (isUnaryMinus) {
            // Parse signed number or negated parenthesized expression
            if (i + 1 < input.length && input[i + 1] == '(') {
              tokens.add(Token.Num(BigDecimal.ONE.negate()))
              tokens.add(Token.Op('*'))
              i++
            } else {
              val (numToken, nextIdx) = readNumber(input, i + 1, negative = true)
              tokens.add(numToken)
              i = nextIdx
            }
          } else {
            tokens.add(Token.Op(ch))
            i++
          }
        }
        ch.isDigit() || ch == '.' -> {
          val prev = tokens.lastOrNull()
          if (prev is Token.RParen || (prev is Token.Num && prev.hasPercent)) {
            tokens.add(Token.Op('*'))
          }
          val (numToken, nextIdx) = readNumber(input, i, negative = false)
          tokens.add(numToken)
          i = nextIdx
        }
        ch == '%' -> {
          val prev = tokens.lastOrNull()
          if (prev is Token.Num && !prev.hasPercent) {
            tokens[tokens.lastIndex] = prev.copy(hasPercent = true)
          } else {
            throw IllegalArgumentException("Misplaced percent")
          }
          i++
        }
        else -> throw IllegalArgumentException("Unexpected character: $ch")
      }
    }
    return tokens
  }

  private fun readNumber(input: String, startIndex: Int, negative: Boolean): Pair<Token.Num, Int> {
    var i = startIndex
    var sawDot = false
    while (i < input.length) {
      val c = input[i]
      if (c.isDigit()) {
        i++
      } else if (c == '.' && !sawDot) {
        sawDot = true
        i++
      } else {
        break
      }
    }
    val raw = input.substring(startIndex, i)
    if (raw.isEmpty() || raw == ".") throw IllegalArgumentException("Invalid number")
    val parsed =
      BigDecimal(if (raw.startsWith(".")) "0$raw" else raw).let {
        if (negative) it.negate() else it
      }
    var hasPercent = false
    if (i < input.length && input[i] == '%') {
      hasPercent = true
      i++
    }
    return Token.Num(parsed, hasPercent) to i
  }

  private fun parseExpression(tokens: List<Token>): BigDecimal {
    val parser = Parser(tokens)
    val result = parser.parseAddSub()
    if (!parser.isAtEnd()) throw IllegalArgumentException("Unexpected trailing tokens")
    return result
  }

  private class Parser(private val tokens: List<Token>) {
    private var pos = 0

    fun isAtEnd(): Boolean = pos >= tokens.size

    private fun peek(): Token? = tokens.getOrNull(pos)

    private fun advance(): Token = tokens[pos++]

    fun parseAddSub(): BigDecimal {
      var left = parseMulDiv()
      while (true) {
        val op = peek() as? Token.Op ?: break
        if (op.symbol != '+' && op.symbol != '-') break
        advance()

        // Smart percentage for addition/subtraction: e.g. 100 + 10% = 100 + (100 * 0.10) = 110
        val next = peek()
        val right =
          if (next is Token.Num && next.hasPercent && lookAheadNotMulDiv()) {
            advance()
            left.multiply(next.value, MC).divide(HUNDRED, MC)
          } else {
            parseMulDiv()
          }

        left =
          when (op.symbol) {
            '+' -> left.add(right, MC)
            else -> left.subtract(right, MC)
          }
      }
      return left
    }

    private fun lookAheadNotMulDiv(): Boolean {
      val after = tokens.getOrNull(pos + 1) as? Token.Op ?: return true
      return after.symbol != '*' && after.symbol != '/'
    }

    private fun parseMulDiv(): BigDecimal {
      var left = parsePrimary()
      while (true) {
        val op = peek() as? Token.Op ?: break
        if (op.symbol != '*' && op.symbol != '/') break
        advance()
        val right = parsePrimary()
        left =
          when (op.symbol) {
            '*' -> left.multiply(right, MC)
            else -> {
              if (right.compareTo(BigDecimal.ZERO) == 0) {
                throw ArithmeticException("Division by zero")
              }
              left.divide(right, MC)
            }
          }
      }
      return left
    }

    private fun parsePrimary(): BigDecimal {
      val token = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
      return when (token) {
        is Token.Num -> {
          advance()
          if (token.hasPercent) token.value.divide(HUNDRED, MC) else token.value
        }
        is Token.LParen -> {
          advance()
          val inner = parseAddSub()
          if (peek() !is Token.RParen) {
            throw IllegalArgumentException("Missing closing parenthesis")
          }
          advance()
          inner
        }
        else -> throw IllegalArgumentException("Unexpected token: $token")
      }
    }
  }
}
