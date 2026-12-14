package com.dragselectcompose.core

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.autoSaver
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.StateRestorationTester
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFailsWith

/**
 * Runs the save and restore cycle through the real Android [androidx.compose.runtime.saveable.SaveableStateRegistry]
 * with [StateRestorationTester], which writes the saved values to a `Bundle` and reads them back.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidDragSelectStateRestorationTest {
    private data class Photo(
        val id: Int,
        val name: String,
    )

    private class NotBundleable(
        val id: Int,
    )

    private val photoSaver =
        Saver<Photo, List<Any>>(
            save = { listOf(it.id, it.name) },
            restore = { Photo(it[0] as Int, it[1] as String) },
        )

    @Test
    fun defaultSaverRestoresSelection() =
        runComposeUiTest {
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Int>
            tester.setContent { state = rememberDragSelectState(itemSaver = autoSaver()) }

            val original = state
            runOnIdle {
                state.addSelected(1)
                state.addSelected(2)
            }

            tester.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe listOf(1, 2)
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun customSaverRestoresSelection() =
        runComposeUiTest {
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Photo>
            tester.setContent {
                state = rememberDragSelectState(itemSaver = photoSaver, compareSelector = { it.id })
            }

            val original = state
            runOnIdle {
                state.addSelected(Photo(1, "one"))
                state.addSelected(Photo(2, "two"))
            }

            tester.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe listOf(Photo(1, "one"), Photo(2, "two"))
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun manualSelectionModeRestores() =
        runComposeUiTest {
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Photo>
            tester.setContent { state = rememberDragSelectState(itemSaver = photoSaver) }

            val original = state
            runOnIdle { state.enableSelectionMode() }

            tester.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe emptyList()
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun persistedEmptySelectionModeSurvivesRestore() =
        runComposeUiTest {
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Photo>
            tester.setContent { state = rememberDragSelectState(itemSaver = photoSaver, compareSelector = { it.id }) }

            val original = state
            runOnIdle { state.enableSelectionMode(persist = true) }

            tester.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe emptyList()
                state.inSelectionMode shouldBe true
                state.persistSelectionMode shouldBe false

                state.addSelected(Photo(1, "one"))
                state.removeSelected(Photo(1, "one"))
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun persistSelectionModeParameterAppliesToRestoredState() =
        runComposeUiTest {
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Photo>
            tester.setContent {
                state =
                    rememberDragSelectState(
                        itemSaver = photoSaver,
                        compareSelector = { it.id },
                        persistSelectionMode = true,
                    )
            }

            tester.emulateSaveAndRestore()

            runOnIdle {
                state.persistSelectionMode shouldBe true
                state.addSelected(Photo(1, "one"))
                state.removeSelected(Photo(1, "one"))
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun idOnlySaverRestoresPlaceholdersThatReconcileToRealItems() =
        runComposeUiTest {
            val items = listOf(Photo(1, "one"), Photo(2, "two"), Photo(3, "three"))
            val idSaver = Saver<Photo, Int>(save = { it.id }, restore = { Photo(it, "") })
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Photo>
            tester.setContent {
                state = rememberDragSelectState(itemSaver = idSaver, compareSelector = { it.id })
            }

            runOnIdle {
                state.addSelected(items[0])
                state.addSelected(items[2])
            }

            tester.emulateSaveAndRestore()

            runOnIdle {
                state.selected shouldBe listOf(Photo(1, ""), Photo(3, ""))
                state.reconcile(items)
                state.selected[0] shouldBeSameInstanceAs items[0]
                state.selected[1] shouldBeSameInstanceAs items[2]
            }
        }

    @Test
    fun saverOutputThatDoesNotFitABundleFails() =
        runComposeUiTest {
            val badSaver = Saver<Int, NotBundleable>(save = { NotBundleable(it) }, restore = { it.id })
            val tester = StateRestorationTester(this)
            lateinit var state: DragSelectState<Int>
            tester.setContent { state = rememberDragSelectState(itemSaver = badSaver) }

            runOnIdle { state.addSelected(1) }

            assertFailsWith<IllegalArgumentException> { tester.emulateSaveAndRestore() }
        }
}
