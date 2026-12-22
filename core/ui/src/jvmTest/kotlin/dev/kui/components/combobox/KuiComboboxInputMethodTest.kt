package dev.kui.components.combobox

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Names of cities in Chinese and Korean.
private const val Beijing = "\u5317\u4eac"
private const val Shanghai = "\u4e0a\u6d77"
private const val Chongqing = "\u91cd\u5e86"
private const val Seoul = "\uc11c\uc6b8"

/** The second character of [Shanghai]. */
private const val Sea = "\u6d77"

/** The first syllable of [Seoul]. */
private const val SeoulStart = "\uc11c"

/**
 * What an input method for Chinese, Japanese, or Korean does while someone types. The text comes in
 * the way Compose passes it on from the system on the desktop; the window of the input method and
 * the keys it takes for itself are not part of this.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class KuiComboboxInputMethodTest {

    private val cities = listOf(Beijing, Shanghai, Chongqing, Seoul, "Zhuhai")
    private val queries = mutableListOf<String>()
    private var value: String? = null
    private var input: PlatformTextInputMethodRequest? = null
    private val state = KuiComboboxState(open = true)

    private fun ComposeUiTest.setPage() {
        setContent {
            InterceptPlatformTextInput(
                interceptor = { request, next ->
                    input = request
                    next.startInputMethod(request)
                },
            ) {
                KuiTheme(motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                    KuiCombobox<String>(
                        value = null,
                        onValueChange = { value = it },
                        modifier = Modifier.testTag("combobox"),
                        state = state,
                    ) { query ->
                        if (query != queries.lastOrNull()) queries += query
                        cities.filter { it.contains(query, ignoreCase = true) }.forEach { item(it) }
                    }
                }
            }
        }
        onNode(hasSetTextAction()).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.compose(text: String) {
        runOnIdle { input!!.editText { setComposingText(text, 1) } }
        waitForIdle()
    }

    private fun ComposeUiTest.commit(text: String) {
        runOnIdle { input!!.editText { commitText(text, 1) } }
        waitForIdle()
    }

    private fun ComposeUiTest.press(key: Key) {
        onNode(hasSetTextAction()).performKeyInput { pressKey(key) }
        waitForIdle()
    }

    @Test
    fun pinyinIsNotSearchedForUntilAWordIsChosen() = runComposeUiTest {
        setPage()
        for (pinyin in listOf("s", "sh", "shang", "shang hai")) compose(pinyin)
        assertEquals(listOf(""), queries)
        commit(Shanghai)
        assertEquals(listOf("", Shanghai), queries)
        press(Key.Enter)
        assertEquals(Shanghai, value)
    }

    @Test
    fun keysThatChooseAWordDoNotChooseAnOption() = runComposeUiTest {
        setPage()
        compose("zhu hai")
        for (key in listOf(Key.DirectionDown, Key.PageDown, Key.Enter, Key.NumPadEnter)) press(key)
        assertNull(value)
        onNode(isPopup()).assertExists()
        // Enter was pressed for the input method, which then ends the word before the key comes up.
        onNode(hasSetTextAction()).performKeyInput { keyDown(Key.Enter) }
        commit("Zhuhai")
        onNode(hasSetTextAction()).performKeyInput { keyUp(Key.Enter) }
        waitForIdle()
        assertNull(value)
        press(Key.Enter)
        assertEquals("Zhuhai", value)
    }

    @Test
    fun aCancelledWordChangesNothing() = runComposeUiTest {
        setPage()
        commit(Sea)
        compose("bei")
        commit("")
        assertEquals(listOf("", Sea), queries)
        assertEquals(Sea, state.query)
    }

    @Test
    fun aKoreanSyllableCountsWhileItIsComposed() = runComposeUiTest {
        setPage()
        compose(SeoulStart)
        assertEquals(SeoulStart, state.query)
        press(Key.Enter)
        assertEquals(Seoul, value)
    }
}
