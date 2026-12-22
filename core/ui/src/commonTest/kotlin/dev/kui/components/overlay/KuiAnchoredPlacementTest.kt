package dev.kui.components.overlay

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KuiAnchoredPlacementTest {

    private val area = IntRect(8, 8, 792, 592)

    private fun placement(
        anchor: IntRect,
        side: KuiSide = KuiSide.Bottom,
        align: KuiAlign = KuiAlign.Center,
        direction: LayoutDirection = LayoutDirection.Ltr,
        area: IntRect = this.area,
    ) = KuiAnchoredPlacement(anchor, area, side, align, gap = 4, layoutDirection = direction)

    private fun button(x: Int, y: Int) = IntRect(IntOffset(x, y), IntSize(100, 36))

    @Test
    fun opensOnEachSide() {
        val size = IntSize(60, 40)
        fun at(side: KuiSide, direction: LayoutDirection = LayoutDirection.Ltr) =
            placement(button(300, 200), side, direction = direction).position(size).offset
        assertEquals(IntOffset(320, 156), at(KuiSide.Top))
        assertEquals(IntOffset(320, 240), at(KuiSide.Bottom))
        assertEquals(IntOffset(236, 198), at(KuiSide.Start))
        assertEquals(IntOffset(404, 198), at(KuiSide.End))
        assertEquals(IntOffset(404, 198), at(KuiSide.Start, LayoutDirection.Rtl))
        assertEquals(IntOffset(236, 198), at(KuiSide.End, LayoutDirection.Rtl))
    }

    @Test
    fun linesUpWithTheAnchor() {
        val size = IntSize(200, 80)
        fun x(align: KuiAlign, direction: LayoutDirection = LayoutDirection.Ltr) =
            placement(button(300, 200), align = align, direction = direction).position(size).offset.x
        assertEquals(300, x(KuiAlign.Start))
        assertEquals(250, x(KuiAlign.Center))
        assertEquals(200, x(KuiAlign.End))
        assertEquals(200, x(KuiAlign.Start, LayoutDirection.Rtl))
        assertEquals(300, x(KuiAlign.End, LayoutDirection.Rtl))

        fun y(align: KuiAlign) = placement(button(300, 200), KuiSide.End, align).position(size).offset.y
        assertEquals(200, y(KuiAlign.Start))
        assertEquals(156, y(KuiAlign.End))
    }

    @Test
    fun staysInsideInEveryCornerOnEverySide() {
        val size = IntSize(288, 200)
        for (x in listOf(0, 350, 700)) for (y in listOf(0, 280, 564)) {
            for (side in KuiSide.entries) for (align in KuiAlign.entries) for (direction in LayoutDirection.entries) {
                val anchor = button(x, y)
                val position = placement(anchor, side, align, direction).position(size)
                val card = IntRect(position.offset, size)
                val where = "$side $align $direction at $x,$y: $card"
                assertTrue(card.left >= area.left && card.right <= area.right, where)
                assertTrue(card.top >= area.top && card.bottom <= area.bottom, where)
                assertTrue(!card.overlaps(anchor), "covers its control, $where")
            }
        }
    }

    @Test
    fun turnsOverOnlyWhenItDoesNotFit() {
        val anchor = button(300, 400)
        assertEquals(KuiSide.Bottom, placement(anchor).position(IntSize(100, 152)).side)
        assertEquals(KuiSide.Top, placement(anchor).position(IntSize(100, 153)).side)
        assertEquals(KuiSide.Bottom, placement(button(300, 60), KuiSide.Top).position(IntSize(100, 60)).side)
    }

    @Test
    fun aCardOfTheLargestSizeAlwaysHasASide() {
        for (y in 0..564 step 47) {
            val placement = placement(button(300, y))
            val largest = placement.maxSize(minHeight = 100)
            val position = placement.position(largest)
            val card = IntRect(position.offset, largest)
            assertTrue(card.top >= area.top && card.bottom <= area.bottom, "$y: $card")
            assertTrue(card.bottom <= y || card.top >= y + 36, "covers its control at $y: $card")
        }
    }

    @Test
    fun coversTheAnchorWhenBothSidesAreTooSmall() {
        // A phone on its side with the keyboard open.
        val low = IntRect(8, 8, 792, 168)
        val placement = placement(button(300, 70), area = low)
        assertEquals(160, placement.maxSize(minHeight = 100).height)
        assertEquals(8, placement.position(IntSize(200, 160)).offset.y)
        assertEquals(58, placement.maxSize(minHeight = 50).height)
    }

    @Test
    fun goesBelowWhenThereIsNoRoomBesideIt() {
        val phone = IntRect(8, 8, 352, 700)
        val anchor = IntRect(20, 100, 340, 140)
        assertEquals(KuiSide.Bottom, placement(anchor, KuiSide.End, area = phone).position(IntSize(200, 300)).side)
        val low = IntRect(20, 600, 340, 640)
        assertEquals(KuiSide.Top, placement(low, KuiSide.End, area = phone).position(IntSize(200, 300)).side)
    }

    @Test
    fun staysOnItsSideWhileItFits() {
        val anchor = button(300, 400)
        assertEquals(KuiSide.Top, placement(anchor).position(IntSize(100, 40), current = KuiSide.Top).side)
        assertEquals(KuiSide.Bottom, placement(anchor).position(IntSize(100, 40), current = KuiSide.Bottom).side)
        assertEquals(KuiSide.Top, placement(anchor).position(IntSize(100, 300), current = KuiSide.Bottom).side)
    }

    @Test
    fun staysAtTheEdgeWhenTheAnchorIsScrolledAway() {
        val size = IntSize(100, 100)
        assertEquals(8, placement(button(300, -200)).position(size).offset.y)
        assertEquals(492, placement(button(300, 900)).position(size).offset.y)
    }

    @Test
    fun aCardThatIsTooLargeStartsAtTheEdge() {
        assertEquals(IntOffset(8, 8), placement(button(300, 200)).position(IntSize(2000, 2000)).offset)
    }

    @Test
    fun growsFromTheMiddleOfTheAnchor() {
        val size = IntSize(200, 80)
        assertEquals(IntOffset(100, 0), placement(button(300, 200)).position(size).origin)
        assertEquals(IntOffset(50, 0), placement(button(300, 200), align = KuiAlign.Start).position(size).origin)
        assertEquals(IntOffset(100, 80), placement(button(300, 200), KuiSide.Top).position(size).origin)
        assertEquals(IntOffset(0, 40), placement(button(300, 200), KuiSide.End).position(size).origin)
    }
}
