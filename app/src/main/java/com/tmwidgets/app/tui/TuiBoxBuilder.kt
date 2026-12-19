package com.tmwidgets.app.tui

class TuiBoxBuilder(
    requestedColumns: Int,
    val borderStyle: BorderStyle
) {
    val totalColumns: Int = requestedColumns.coerceAtLeast(if (borderStyle == BorderStyle.NONE) 12 else 14)

    val innerWidth: Int = if (borderStyle == BorderStyle.NONE) {
        totalColumns
    } else {
        (totalColumns - 4).coerceAtLeast(10)
    }

    private val lines = mutableListOf<TerminalLine>()

    fun topBorder(title: String? = null, rightTag: String? = null) {
        if (borderStyle == BorderStyle.NONE) {
            if (!title.isNullOrBlank() || !rightTag.isNullOrBlank()) {
                val left = if (!title.isNullOrBlank()) {
                    listOf(TerminalSpan(title.trim(), TerminalColorRole.ACCENT, bold = true))
                } else {
                    emptyList()
                }
                val right = if (!rightTag.isNullOrBlank()) {
                    listOf(TerminalSpan(rightTag.trim(), TerminalColorRole.MUTED))
                } else {
                    emptyList()
                }
                twoColumnRow(left, right)
            }
            return
        }

        val h = borderStyle.horizontal.toString()
        val usableInner = totalColumns - 2
        val spans = mutableListOf<TerminalSpan>()
        spans.add(TerminalSpan(borderStyle.topLeft.toString(), TerminalColorRole.BORDER))

        val leftLabel = title?.takeIf { it.isNotBlank() }?.let { " $it " }
        val rightLabel = rightTag?.takeIf { it.isNotBlank() }?.let { " $it " }

        val leftDecor = if (leftLabel != null) "[$leftLabel]" else ""
        val rightDecor = if (rightLabel != null) "[$rightLabel]" else ""

        when {
            leftDecor.isEmpty() && rightDecor.isEmpty() -> {
                spans.add(TerminalSpan(h.repeat(usableInner), TerminalColorRole.BORDER))
            }
            else -> {
                var remaining = usableInner
                val prefixLen = if (leftDecor.isNotEmpty() && remaining >= 1) 1 else 0
                val suffixLen = if (rightDecor.isNotEmpty() && remaining - prefixLen >= 1) 1 else 0

                val maxLabelsSpace = (remaining - prefixLen - suffixLen).coerceAtLeast(0)
                val safeLeftText = when {
                    leftLabel == null -> ""
                    rightLabel == null -> trimToFit(leftLabel, (maxLabelsSpace - 2).coerceAtLeast(0))
                    else -> trimToFit(leftLabel, ((maxLabelsSpace - 4) * 2 / 3).coerceAtLeast(0))
                }
                val usedLeft = if (safeLeftText.isNotEmpty()) safeLeftText.length + 2 else 0
                val availForRight = (maxLabelsSpace - usedLeft - 1).coerceAtLeast(0)
                val safeRightText = if (rightLabel != null && availForRight >= 3) {
                    trimToFit(rightLabel, (availForRight - 2).coerceAtLeast(0))
                } else {
                    ""
                }

                if (safeLeftText.isNotEmpty()) {
                    spans.add(TerminalSpan(h, TerminalColorRole.BORDER))
                    remaining -= 1
                    spans.add(TerminalSpan("[", TerminalColorRole.BORDER))
                    spans.add(TerminalSpan(safeLeftText, TerminalColorRole.ACCENT, bold = true))
                    spans.add(TerminalSpan("]", TerminalColorRole.BORDER))
                    remaining -= safeLeftText.length + 2
                }

                val rightTotal = if (safeRightText.isNotEmpty()) safeRightText.length + 2 + 1 else 0
                val fillCount = (remaining - rightTotal).coerceAtLeast(0)
                if (fillCount > 0) {
                    spans.add(TerminalSpan(h.repeat(fillCount), TerminalColorRole.BORDER))
                    remaining -= fillCount
                }

                if (safeRightText.isNotEmpty() && remaining >= safeRightText.length + 2) {
                    spans.add(TerminalSpan("[", TerminalColorRole.BORDER))
                    spans.add(TerminalSpan(safeRightText, TerminalColorRole.SECONDARY))
                    spans.add(TerminalSpan("]", TerminalColorRole.BORDER))
                    remaining -= safeRightText.length + 2
                }

                if (remaining > 0) {
                    spans.add(TerminalSpan(h.repeat(remaining), TerminalColorRole.BORDER))
                }
            }
        }

        spans.add(TerminalSpan(borderStyle.topRight.toString(), TerminalColorRole.BORDER))
        lines.add(ensureExactLength(TerminalLine(spans)))
    }

    fun divider(label: String? = null) {
        val h = borderStyle.horizontal.toString()
        if (borderStyle == BorderStyle.NONE) {
            if (label.isNullOrBlank()) {
                lines.add(ensureExactLength(TerminalLine(listOf(TerminalSpan(h.repeat(totalColumns), TerminalColorRole.MUTED)))))
            } else {
                val safe = trimToFit(" $label ", (totalColumns - 2).coerceAtLeast(0))
                val fill = (totalColumns - safe.length).coerceAtLeast(0)
                val leftFill = fill / 2
                val rightFill = fill - leftFill
                val spans = listOf(
                    TerminalSpan(h.repeat(leftFill), TerminalColorRole.MUTED),
                    TerminalSpan(safe, TerminalColorRole.MUTED),
                    TerminalSpan(h.repeat(rightFill), TerminalColorRole.MUTED)
                ).filter { it.text.isNotEmpty() }
                lines.add(ensureExactLength(TerminalLine(spans)))
            }
            return
        }

        val usableInner = totalColumns - 2
        val spans = mutableListOf<TerminalSpan>()
        spans.add(TerminalSpan(borderStyle.teeLeft.toString(), TerminalColorRole.BORDER))

        if (label.isNullOrBlank()) {
            spans.add(TerminalSpan(h.repeat(usableInner), TerminalColorRole.BORDER))
        } else {
            val safe = trimToFit(" $label ", (usableInner - 2).coerceAtLeast(0))
            val fill = (usableInner - safe.length).coerceAtLeast(0)
            val leftFill = 1.coerceAtMost(fill)
            val rightFill = fill - leftFill
            if (leftFill > 0) spans.add(TerminalSpan(h.repeat(leftFill), TerminalColorRole.BORDER))
            if (safe.isNotEmpty()) spans.add(TerminalSpan(safe, TerminalColorRole.MUTED))
            if (rightFill > 0) spans.add(TerminalSpan(h.repeat(rightFill), TerminalColorRole.BORDER))
        }

        spans.add(TerminalSpan(borderStyle.teeRight.toString(), TerminalColorRole.BORDER))
        lines.add(ensureExactLength(TerminalLine(spans)))
    }

    fun bottomBorder(footer: String? = null) {
        if (borderStyle == BorderStyle.NONE) {
            if (!footer.isNullOrBlank()) {
                centeredRow(footer, TerminalColorRole.MUTED)
            }
            return
        }

        val h = borderStyle.horizontal.toString()
        val usableInner = totalColumns - 2
        val spans = mutableListOf<TerminalSpan>()
        spans.add(TerminalSpan(borderStyle.bottomLeft.toString(), TerminalColorRole.BORDER))

        if (footer.isNullOrBlank() || usableInner < 5) {
            spans.add(TerminalSpan(h.repeat(usableInner), TerminalColorRole.BORDER))
        } else {
            val safe = trimToFit(" $footer ", (usableInner - 4).coerceAtLeast(0))
            if (safe.isNotEmpty()) {
                val decoratedLen = safe.length + 2
                val fill = (usableInner - decoratedLen).coerceAtLeast(0)
                val rightFill = 1.coerceAtMost(fill)
                val leftFill = fill - rightFill
                if (leftFill > 0) spans.add(TerminalSpan(h.repeat(leftFill), TerminalColorRole.BORDER))
                spans.add(TerminalSpan("[", TerminalColorRole.BORDER))
                spans.add(TerminalSpan(safe, TerminalColorRole.MUTED))
                spans.add(TerminalSpan("]", TerminalColorRole.BORDER))
                if (rightFill > 0) spans.add(TerminalSpan(h.repeat(rightFill), TerminalColorRole.BORDER))
            } else {
                spans.add(TerminalSpan(h.repeat(usableInner), TerminalColorRole.BORDER))
            }
        }

        spans.add(TerminalSpan(borderStyle.bottomRight.toString(), TerminalColorRole.BORDER))
        lines.add(ensureExactLength(TerminalLine(spans)))
    }

    fun row(spans: List<TerminalSpan>) {
        val clipped = clipAndPad(spans, innerWidth)
        lines.add(ensureExactLength(wrapRow(clipped)))
    }

    fun centeredRow(text: String, role: TerminalColorRole, bold: Boolean = false) {
        val trimmed = if (text.length > innerWidth) text.substring(0, innerWidth) else text
        val padding = (innerWidth - trimmed.length).coerceAtLeast(0)
        val leftPad = padding / 2
        val rightPad = padding - leftPad
        val spans = buildList {
            if (leftPad > 0) add(TerminalSpan(" ".repeat(leftPad), TerminalColorRole.PRIMARY))
            if (trimmed.isNotEmpty()) add(TerminalSpan(trimmed, role, bold))
            if (rightPad > 0) add(TerminalSpan(" ".repeat(rightPad), TerminalColorRole.PRIMARY))
        }
        lines.add(ensureExactLength(wrapRow(spans)))
    }

    fun twoColumnRow(left: List<TerminalSpan>, right: List<TerminalSpan>) {
        val rightLen = right.sumOf { it.text.length }
        val leftLen = left.sumOf { it.text.length }
        val combined = if (leftLen + rightLen <= innerWidth) {
            val gap = innerWidth - leftLen - rightLen
            buildList {
                addAll(left)
                if (gap > 0) add(TerminalSpan(" ".repeat(gap), TerminalColorRole.PRIMARY))
                addAll(right)
            }
        } else if (rightLen >= innerWidth) {
            clipAndPad(right, innerWidth)
        } else {
            val maxLeft = (innerWidth - rightLen - 1).coerceAtLeast(0)
            val clippedLeft = if (maxLeft > 0) clipSpans(left, maxLeft) else emptyList()
            val clippedLeftLen = clippedLeft.sumOf { it.text.length }
            val gap = (innerWidth - clippedLeftLen - rightLen).coerceAtLeast(0)
            buildList {
                addAll(clippedLeft)
                if (gap > 0) add(TerminalSpan(" ".repeat(gap), TerminalColorRole.PRIMARY))
                addAll(right)
            }
        }
        lines.add(ensureExactLength(wrapRow(clipAndPad(combined, innerWidth))))
    }

    fun blankRow() {
        row(emptyList())
    }

    fun build(): TerminalDocument = TerminalDocument(lines = lines.toList(), columns = totalColumns)

    private fun wrapRow(innerSpans: List<TerminalSpan>): TerminalLine {
        if (borderStyle == BorderStyle.NONE) {
            return TerminalLine(innerSpans)
        }
        val wrapped = ArrayList<TerminalSpan>(innerSpans.size + 4)
        wrapped.add(TerminalSpan("${borderStyle.vertical} ", TerminalColorRole.BORDER))
        wrapped.addAll(innerSpans)
        wrapped.add(TerminalSpan(" ${borderStyle.vertical}", TerminalColorRole.BORDER))
        return TerminalLine(wrapped)
    }

    private fun ensureExactLength(line: TerminalLine): TerminalLine {
        val diff = totalColumns - line.length
        if (diff == 0) return line
        if (diff > 0) {
            return TerminalLine(line.spans + TerminalSpan(" ".repeat(diff), TerminalColorRole.PRIMARY))
        }
        return TerminalLine(clipSpans(line.spans, totalColumns))
    }

    private fun clipAndPad(spans: List<TerminalSpan>, width: Int): List<TerminalSpan> {
        val clipped = clipSpans(spans, width)
        val used = clipped.sumOf { it.text.length }
        val pad = width - used
        return if (pad > 0) {
            clipped + TerminalSpan(" ".repeat(pad), TerminalColorRole.PRIMARY)
        } else {
            clipped
        }
    }

    private fun clipSpans(spans: List<TerminalSpan>, maxLen: Int): List<TerminalSpan> {
        if (maxLen <= 0) return emptyList()
        val result = ArrayList<TerminalSpan>(spans.size)
        var remaining = maxLen
        for (span in spans) {
            if (remaining <= 0) break
            if (span.text.isEmpty()) continue
            if (span.text.length <= remaining) {
                result.add(span)
                remaining -= span.text.length
            } else {
                result.add(span.copy(text = span.text.substring(0, remaining)))
                remaining = 0
            }
        }
        return result
    }

    private fun trimToFit(text: String, maxLen: Int): String {
        if (maxLen <= 0) return ""
        return if (text.length <= maxLen) text else text.substring(0, maxLen)
    }
}
