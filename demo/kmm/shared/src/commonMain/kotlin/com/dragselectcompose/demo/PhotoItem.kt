package com.dragselectcompose.demo

import androidx.compose.runtime.saveable.Saver
import kotlin.random.Random

enum class PhotoCategory {
    Landscape,
    Portrait,
    Nature,
    Urban,
}

data class PhotoItem(
    val id: Int,
    val url: String,
    val category: PhotoCategory,
) {
    companion object {
        private fun genUrl(seed: Int): String = "https://picsum.photos/seed/$seed/256/256"

        /**
         * Saves a [PhotoItem] as a list of Bundle-friendly values so the selection can be restored.
         */
        val Saver: Saver<PhotoItem, List<Any>> =
            Saver(
                save = { listOf(it.id, it.url, it.category.name) },
                restore = { PhotoItem(it[0] as Int, it[1] as String, PhotoCategory.valueOf(it[2] as String)) },
            )

        fun createList(
            size: Int,
            random: Random = Random,
        ): List<PhotoItem> =
            List(size) { id ->
                val seed = random.nextInt(0, 100_001)
                val category = PhotoCategory.entries.random(random)
                PhotoItem(id, genUrl(seed), category)
            }
    }
}
