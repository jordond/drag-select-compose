package com.dragselectcompose.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeSameInstanceAs
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DragSelectStateRestorationTest {
    private val intSaver = Saver<Int, Int>(save = { it }, restore = { it })

    /**
     * Emulates a save and restore by saving the registry, throwing away the composition and
     * composing again with a registry built from the saved values. `StateRestorationTester` is not
     * implemented on the skiko targets.
     */
    private class RestorationHarness(
        private val test: ComposeUiTest,
    ) {
        private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
        private var visible by mutableStateOf(true)

        fun setContent(content: @Composable () -> Unit) {
            test.setContent {
                if (visible) {
                    CompositionLocalProvider(LocalSaveableStateRegistry provides registry, content = content)
                }
            }
        }

        fun emulateSaveAndRestore() {
            test.runOnIdle {
                val saved = registry.performSave()
                registry = SaveableStateRegistry(saved) { true }
                visible = false
            }
            test.runOnIdle { visible = true }
            test.waitForIdle()
        }
    }

    @Test
    fun selectionSurvivesSaveAndRestoreWithItemSaver() =
        runComposeUiTest {
            val harness = RestorationHarness(this)
            lateinit var state: DragSelectState<Int>
            harness.setContent { state = rememberDragSelectState(itemSaver = intSaver) }

            val original = state
            runOnIdle {
                state.addSelected(1)
                state.addSelected(2)
            }

            harness.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe listOf(1, 2)
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun manualSelectionModeSurvivesRestore() =
        runComposeUiTest {
            val harness = RestorationHarness(this)
            lateinit var state: DragSelectState<Int>
            harness.setContent { state = rememberDragSelectState(itemSaver = intSaver) }

            val original = state
            runOnIdle { state.enableSelectionMode() }

            harness.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe emptyList()
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun persistedEmptySelectionModeSurvivesRestore() =
        runComposeUiTest {
            val harness = RestorationHarness(this)
            lateinit var state: DragSelectState<Int>
            harness.setContent { state = rememberDragSelectState(itemSaver = intSaver) }

            val original = state
            runOnIdle { state.enableSelectionMode(persist = true) }

            harness.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe emptyList()
                state.inSelectionMode shouldBe true
                state.persistSelectionMode shouldBe false

                state.addSelected(1)
                state.removeSelected(1)
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun persistSelectionModeParameterAppliesToRestoredState() =
        runComposeUiTest {
            val harness = RestorationHarness(this)
            lateinit var state: DragSelectState<Int>
            harness.setContent { state = rememberDragSelectState(itemSaver = intSaver, persistSelectionMode = true) }

            harness.emulateSaveAndRestore()

            runOnIdle {
                state.persistSelectionMode shouldBe true
                state.addSelected(1)
                state.removeSelected(1)
                state.inSelectionMode shouldBe true
            }
        }

    @Test
    fun defaultOverloadDoesNotRestoreSelection() =
        runComposeUiTest {
            val harness = RestorationHarness(this)
            lateinit var state: DragSelectState<Int>
            harness.setContent { state = rememberDragSelectState() }

            val original = state
            runOnIdle { state.addSelected(1) }

            harness.emulateSaveAndRestore()

            runOnIdle {
                state shouldNotBeSameInstanceAs original
                state.selected shouldBe emptyList()
                state.inSelectionMode shouldBe false
            }
        }
}
