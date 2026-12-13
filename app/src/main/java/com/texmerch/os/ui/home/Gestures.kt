package com.texmerch.os.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/** Fires a swipe action when the user keeps dragging past the top or bottom of a scrolling page. */
@Composable
fun swipeAtEdges(state: ScrollState, onUp: () -> Unit, onDown: () -> Unit): Modifier {
    val up = rememberUpdatedState(onUp)
    val down = rememberUpdatedState(onDown)
    val connection = remember(state) {
        object : NestedScrollConnection {
            var total = 0f
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) total += available.y
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (total < -120 && !state.canScrollForward) up.value()
                if (total > 120 && !state.canScrollBackward) down.value()
                total = 0f
                return Velocity.Zero
            }
        }
    }
    return Modifier.nestedScroll(connection)
}
