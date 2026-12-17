package com.example.ui

import kotlin.math.abs

enum class DashboardCard {
    PLAYER,
    MAPS,
    ODOMETER,
    NOTIFICATIONS,
    PHONE_BATTERY,
    EQUALIZER,
    CLOCK,
    WEATHER,
    PHOTOS
}

data class NormalizedCardLayout(
    val widthFraction: Float,
    val heightFraction: Float,
    val posXFraction: Float,
    val posYFraction: Float
)

data class CardBoundsPx(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}

object CardLayoutSolver {

    private const val EPS = 0.5f

    val DEFAULT_PLAYER = NormalizedCardLayout(0.31f, 0.31f, 0.0f, 0.0f)
    val DEFAULT_ODOMETER = NormalizedCardLayout(0.31f, 0.31f, 0.5f, 0.0f)
    val DEFAULT_MAPS = NormalizedCardLayout(0.31f, 0.31f, 1.0f, 0.0f)
    val DEFAULT_NOTIFICATIONS = NormalizedCardLayout(0.31f, 0.31f, 0.0f, 0.5f)
    val DEFAULT_PHONE_BATTERY = NormalizedCardLayout(0.31f, 0.31f, 0.5f, 0.5f)
    val DEFAULT_EQUALIZER = NormalizedCardLayout(0.31f, 0.31f, 1.0f, 0.5f)
    val DEFAULT_WEATHER = NormalizedCardLayout(0.31f, 0.31f, 0.0f, 1.0f)
    val DEFAULT_CLOCK = NormalizedCardLayout(0.31f, 0.31f, 0.5f, 1.0f)
    val DEFAULT_PHOTOS = NormalizedCardLayout(0.31f, 0.31f, 1.0f, 1.0f)

    val DEFAULT_LAYOUTS: Map<DashboardCard, NormalizedCardLayout> = mapOf(
        DashboardCard.PLAYER to DEFAULT_PLAYER,
        DashboardCard.ODOMETER to DEFAULT_ODOMETER,
        DashboardCard.MAPS to DEFAULT_MAPS,
        DashboardCard.NOTIFICATIONS to DEFAULT_NOTIFICATIONS,
        DashboardCard.PHONE_BATTERY to DEFAULT_PHONE_BATTERY,
        DashboardCard.EQUALIZER to DEFAULT_EQUALIZER,
        DashboardCard.WEATHER to DEFAULT_WEATHER,
        DashboardCard.CLOCK to DEFAULT_CLOCK,
        DashboardCard.PHOTOS to DEFAULT_PHOTOS
    )

    fun toBoundsPx(
        layout: NormalizedCardLayout,
        availW: Float,
        availH: Float,
        minW: Float,
        minH: Float
    ): CardBoundsPx {
        val safeAvailW = availW.coerceAtLeast(1f)
        val safeAvailH = availH.coerceAtLeast(1f)
        val safeMinW = minW.coerceAtMost(safeAvailW)
        val safeMinH = minH.coerceAtMost(safeAvailH)
        val w = (safeAvailW * layout.widthFraction).coerceIn(safeMinW, safeAvailW)
        val h = (safeAvailH * layout.heightFraction).coerceIn(safeMinH, safeAvailH)
        val freeX = (safeAvailW - w).coerceAtLeast(0f)
        val freeY = (safeAvailH - h).coerceAtLeast(0f)
        val left = freeX * layout.posXFraction.coerceIn(0f, 1f)
        val top = freeY * layout.posYFraction.coerceIn(0f, 1f)
        return CardBoundsPx(left = left, top = top, width = w, height = h)
    }

    fun toNormalized(
        bounds: CardBoundsPx,
        availW: Float,
        availH: Float,
        minW: Float,
        minH: Float
    ): NormalizedCardLayout {
        val safeAvailW = availW.coerceAtLeast(1f)
        val safeAvailH = availH.coerceAtLeast(1f)
        val minWFrac = (minW / safeAvailW).coerceIn(0.18f, 1f)
        val minHFrac = (minH / safeAvailH).coerceIn(0.18f, 1f)
        val wFrac = (bounds.width / safeAvailW).coerceIn(minWFrac, 1f)
        val hFrac = (bounds.height / safeAvailH).coerceIn(minHFrac, 1f)
        val clampedW = safeAvailW * wFrac
        val clampedH = safeAvailH * hFrac
        val freeX = (safeAvailW - clampedW).coerceAtLeast(0f)
        val freeY = (safeAvailH - clampedH).coerceAtLeast(0f)
        val posXFrac = if (freeX > EPS) (bounds.left / freeX).coerceIn(0f, 1f) else 0f
        val posYFrac = if (freeY > EPS) (bounds.top / freeY).coerceIn(0f, 1f) else 0f
        return NormalizedCardLayout(
            widthFraction = wFrac,
            heightFraction = hFrac,
            posXFraction = posXFrac,
            posYFraction = posYFrac
        )
    }

    fun overlaps(a: CardBoundsPx, b: CardBoundsPx, minGapPx: Float = 0f): Boolean {
        val g = (minGapPx - EPS).coerceAtLeast(0f)
        return a.left < b.right + g &&
            a.right + g > b.left &&
            a.top < b.bottom + g &&
            a.bottom + g > b.top
    }

    fun hasAnyOverlap(bounds: Collection<CardBoundsPx>, minGapPx: Float): Boolean {
        val list = bounds.toList()
        for (i in list.indices) {
            for (j in i + 1 until list.size) {
                if (overlaps(list[i], list[j], minGapPx)) return true
            }
        }
        return false
    }

    fun moveWithoutOverlap(
        moving: CardBoundsPx,
        others: List<CardBoundsPx>,
        dragDx: Float,
        dragDy: Float,
        availW: Float,
        availH: Float,
        minGapPx: Float
    ): CardBoundsPx {
        val maxX = (availW - moving.width).coerceAtLeast(0f)
        val maxY = (availH - moving.height).coerceAtLeast(0f)
        val targetX = (moving.left + dragDx).coerceIn(0f, maxX)
        val targetY = (moving.top + dragDy).coerceIn(0f, maxY)

        // 1. Direct move if clear
        val direct = moving.copy(left = targetX, top = targetY)
        if (others.none { overlaps(direct, it, minGapPx) }) {
            return direct
        }

        // 2. Wall-sliding along either axis independently
        val horizOnly = moving.copy(left = targetX, top = moving.top)
        val vertOnly = moving.copy(left = moving.left, top = targetY)
        val horizValid = others.none { overlaps(horizOnly, it, minGapPx) }
        val vertValid = others.none { overlaps(vertOnly, it, minGapPx) }
        if (horizValid && vertValid) {
            return if (abs(dragDx) >= abs(dragDy)) horizOnly else vertOnly
        }
        if (horizValid) return horizOnly
        if (vertValid) return vertOnly

        // 3. Snap flush to non-overlapping boundaries around blocking cards
        val xCandidates = mutableListOf(moving.left, targetX, 0f, maxX)
        val yCandidates = mutableListOf(moving.top, targetY, 0f, maxY)
        for (other in others) {
            xCandidates += (other.left - minGapPx - moving.width).coerceIn(0f, maxX)
            xCandidates += (other.right + minGapPx).coerceIn(0f, maxX)
            yCandidates += (other.top - minGapPx - moving.height).coerceIn(0f, maxY)
            yCandidates += (other.bottom + minGapPx).coerceIn(0f, maxY)
        }

        var best: CardBoundsPx? = null
        var bestDistSq = Float.MAX_VALUE
        for (cx in xCandidates) {
            for (cy in yCandidates) {
                val candidate = moving.copy(left = cx, top = cy)
                if (others.none { overlaps(candidate, it, minGapPx) }) {
                    val dx = cx - targetX
                    val dy = cy - targetY
                    val distSq = dx * dx + dy * dy
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq
                        best = candidate
                    }
                }
            }
        }
        return best ?: moving
    }

    fun moveFreelyInBounds(
        moving: CardBoundsPx,
        dragDx: Float,
        dragDy: Float,
        availW: Float,
        availH: Float
    ): CardBoundsPx {
        val maxX = (availW - moving.width).coerceAtLeast(0f)
        val maxY = (availH - moving.height).coerceAtLeast(0f)
        return moving.copy(
            left = (moving.left + dragDx).coerceIn(0f, maxX),
            top = (moving.top + dragDy).coerceIn(0f, maxY)
        )
    }

    fun findValidDropNear(
        dropped: CardBoundsPx,
        others: List<CardBoundsPx>,
        availW: Float,
        availH: Float,
        minGapPx: Float,
        snapTolerancePx: Float = minGapPx * 2.2f
    ): CardBoundsPx? {
        val maxX = (availW - dropped.width).coerceAtLeast(0f)
        val maxY = (availH - dropped.height).coerceAtLeast(0f)
        val clamped = dropped.copy(
            left = dropped.left.coerceIn(0f, maxX),
            top = dropped.top.coerceIn(0f, maxY)
        )

        if (others.none { overlaps(clamped, it, minGapPx) }) {
            return clamped
        }

        if (snapTolerancePx <= 0f) return null

        // Allow a small margin nudge if the card fits inside an adjacent free slot
        val xCandidates = mutableListOf(clamped.left, 0f, maxX)
        val yCandidates = mutableListOf(clamped.top, 0f, maxY)
        for (other in others) {
            xCandidates += (other.left - minGapPx - clamped.width).coerceIn(0f, maxX)
            xCandidates += (other.right + minGapPx).coerceIn(0f, maxX)
            yCandidates += (other.top - minGapPx - clamped.height).coerceIn(0f, maxY)
            yCandidates += (other.bottom + minGapPx).coerceIn(0f, maxY)
        }

        var best: CardBoundsPx? = null
        var bestDistSq = Float.MAX_VALUE
        for (cx in xCandidates) {
            if (abs(cx - clamped.left) > snapTolerancePx) continue
            for (cy in yCandidates) {
                if (abs(cy - clamped.top) > snapTolerancePx) continue
                val candidate = clamped.copy(left = cx, top = cy)
                if (others.none { overlaps(candidate, it, minGapPx) }) {
                    val dx = cx - clamped.left
                    val dy = cy - clamped.top
                    val distSq = dx * dx + dy * dy
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq
                        best = candidate
                    }
                }
            }
        }
        return best
    }

    fun resizeWithoutOverlap(
        resizing: CardBoundsPx,
        others: List<CardBoundsPx>,
        dragDx: Float,
        dragDy: Float,
        availW: Float,
        availH: Float,
        minW: Float,
        minH: Float,
        minGapPx: Float
    ): CardBoundsPx {
        val safeMinW = minW.coerceAtMost(availW)
        val safeMinH = minH.coerceAtMost(availH)
        val maxAvailW = (availW - resizing.left).coerceAtLeast(safeMinW)
        val maxAvailH = (availH - resizing.top).coerceAtLeast(safeMinH)

        val desiredW = (resizing.width + dragDx).coerceIn(safeMinW, maxAvailW)
        val desiredH = (resizing.height + dragDy).coerceIn(safeMinH, maxAvailH)

        val quick = resizing.copy(width = desiredW, height = desiredH)
        if (others.none { overlaps(quick, it, minGapPx) }) {
            return quick
        }

        // Axis-order 1: clamp width against current height, then clamp height against new width
        val maxW1 = maxWidthInVerticalBand(resizing.left, resizing.top, resizing.height, maxAvailW, others, minGapPx)
            .coerceAtLeast(safeMinW)
        val newW1 = desiredW.coerceIn(safeMinW, maxW1)
        val maxH1 = maxHeightInHorizontalBand(resizing.left, resizing.top, newW1, maxAvailH, others, minGapPx)
            .coerceAtLeast(safeMinH)
        val newH1 = desiredH.coerceIn(safeMinH, maxH1)
        val cand1 = resizing.copy(width = newW1, height = newH1)
        if (others.none { overlaps(cand1, it, minGapPx) }) {
            return cand1
        }

        // Axis-order 2: clamp height against current width, then clamp width against new height
        val maxH2 = maxHeightInHorizontalBand(resizing.left, resizing.top, resizing.width, maxAvailH, others, minGapPx)
            .coerceAtLeast(safeMinH)
        val newH2 = desiredH.coerceIn(safeMinH, maxH2)
        val maxW2 = maxWidthInVerticalBand(resizing.left, resizing.top, newH2, maxAvailW, others, minGapPx)
            .coerceAtLeast(safeMinW)
        val newW2 = desiredW.coerceIn(safeMinW, maxW2)
        val cand2 = resizing.copy(width = newW2, height = newH2)
        if (others.none { overlaps(cand2, it, minGapPx) }) {
            return cand2
        }

        return resizing
    }

    private fun maxWidthInVerticalBand(
        left: Float,
        top: Float,
        height: Float,
        hardMaxW: Float,
        others: List<CardBoundsPx>,
        minGapPx: Float
    ): Float {
        val g = (minGapPx - EPS).coerceAtLeast(0f)
        var maxW = hardMaxW
        for (other in others) {
            val sharesVerticalBand = top < other.bottom + g && (top + height + g) > other.top
            if (sharesVerticalBand && other.left >= left - EPS) {
                val limitW = (other.left - minGapPx - left).coerceAtLeast(0f)
                if (limitW < maxW) maxW = limitW
            }
        }
        return maxW
    }

    private fun maxHeightInHorizontalBand(
        left: Float,
        top: Float,
        width: Float,
        hardMaxH: Float,
        others: List<CardBoundsPx>,
        minGapPx: Float
    ): Float {
        val g = (minGapPx - EPS).coerceAtLeast(0f)
        var maxH = hardMaxH
        for (other in others) {
            val sharesHorizontalBand = left < other.right + g && (left + width + g) > other.left
            if (sharesHorizontalBand && other.top >= top - EPS) {
                val limitH = (other.top - minGapPx - top).coerceAtLeast(0f)
                if (limitH < maxH) maxH = limitH
            }
        }
        return maxH
    }

    fun resolveAllNonOverlapping(
        layouts: Map<DashboardCard, NormalizedCardLayout>,
        availW: Float,
        availH: Float,
        minW: Float,
        minH: Float,
        minGapPx: Float,
        visibleCards: List<DashboardCard> = DashboardCard.entries
    ): Map<DashboardCard, NormalizedCardLayout> {
        val orderedCards = visibleCards.distinct()
        if (orderedCards.isEmpty()) return emptyMap()

        val currentBounds = orderedCards.associateWith { card ->
            toBoundsPx(layouts[card] ?: DEFAULT_LAYOUTS.getValue(card), availW, availH, minW, minH)
        }

        if (!hasAnyOverlap(currentBounds.values, minGapPx)) {
            return orderedCards.associateWith { card ->
                layouts[card] ?: DEFAULT_LAYOUTS.getValue(card)
            }
        }

        // Try placing each card sequentially into the nearest non-overlapping spot
        val placed = mutableMapOf<DashboardCard, CardBoundsPx>()
        var allFitted = true
        for (card in orderedCards) {
            val desired = currentBounds.getValue(card)
            val existing = placed.values.toList()
            if (existing.none { overlaps(desired, it, minGapPx) }) {
                placed[card] = desired
            } else {
                val relocated = findNearestFreePosition(
                    card = desired,
                    others = existing,
                    availW = availW,
                    availH = availH,
                    minGapPx = minGapPx
                )
                if (relocated != null) {
                    placed[card] = relocated
                } else {
                    allFitted = false
                    break
                }
            }
        }

        if (allFitted && !hasAnyOverlap(placed.values, minGapPx)) {
            return orderedCards.associateWith { card ->
                toNormalized(placed.getValue(card), availW, availH, minW, minH)
            }
        }

        // Fallback to guaranteed non-overlapping defaults if stored sizes couldn't coexist
        return orderedCards.associateWith { card ->
            val fallbackBounds = toBoundsPx(DEFAULT_LAYOUTS.getValue(card), availW, availH, minW, minH)
            toNormalized(fallbackBounds, availW, availH, minW, minH)
        }
    }

    private fun findNearestFreePosition(
        card: CardBoundsPx,
        others: List<CardBoundsPx>,
        availW: Float,
        availH: Float,
        minGapPx: Float
    ): CardBoundsPx? {
        val maxX = (availW - card.width).coerceAtLeast(0f)
        val maxY = (availH - card.height).coerceAtLeast(0f)
        val xCandidates = mutableListOf(card.left.coerceIn(0f, maxX), 0f, maxX)
        val yCandidates = mutableListOf(card.top.coerceIn(0f, maxY), 0f, maxY)
        for (other in others) {
            xCandidates += (other.left - minGapPx - card.width).coerceIn(0f, maxX)
            xCandidates += (other.right + minGapPx).coerceIn(0f, maxX)
            yCandidates += (other.top - minGapPx - card.height).coerceIn(0f, maxY)
            yCandidates += (other.bottom + minGapPx).coerceIn(0f, maxY)
        }

        var best: CardBoundsPx? = null
        var bestDistSq = Float.MAX_VALUE
        for (cx in xCandidates) {
            for (cy in yCandidates) {
                val candidate = card.copy(left = cx, top = cy)
                if (others.none { overlaps(candidate, it, minGapPx) }) {
                    val dx = cx - card.left
                    val dy = cy - card.top
                    val distSq = dx * dx + dy * dy
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq
                        best = candidate
                    }
                }
            }
        }
        return best
    }
}
