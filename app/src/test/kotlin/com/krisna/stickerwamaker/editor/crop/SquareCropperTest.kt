package com.krisna.stickerwamaker.editor.crop

import org.junit.Assert.assertEquals
import org.junit.Test

class SquareCropperTest {

    @Test
    fun `centered crop on landscape image produces centered 1 to 1 square`() {
        val rect = SquareCropper.calculateCropRect(
            imageWidth = 1000,
            imageHeight = 500,
            viewportSize = 500f,
            transform = CropTransform(scale = 1f, offsetX = 0f, offsetY = 0f)
        )

        assertEquals(250f, rect.left, 0.01f)
        assertEquals(0f, rect.top, 0.01f)
        assertEquals(500f, rect.size, 0.01f)
    }

    @Test
    fun `panning landscape image left and right stays within bounds`() {
        // Drag image right (+offsetX) -> reveals left side of image
        val leftAligned = SquareCropper.calculateCropRect(
            imageWidth = 1000,
            imageHeight = 500,
            viewportSize = 500f,
            transform = CropTransform(scale = 1f, offsetX = 500f, offsetY = 0f)
        )
        assertEquals(0f, leftAligned.left, 0.01f)
        assertEquals(0f, leftAligned.top, 0.01f)
        assertEquals(500f, leftAligned.size, 0.01f)

        // Drag image left (-offsetX) -> reveals right side of image
        val rightAligned = SquareCropper.calculateCropRect(
            imageWidth = 1000,
            imageHeight = 500,
            viewportSize = 500f,
            transform = CropTransform(scale = 1f, offsetX = -500f, offsetY = 0f)
        )
        assertEquals(500f, rightAligned.left, 0.01f)
        assertEquals(0f, rightAligned.top, 0.01f)
        assertEquals(500f, rightAligned.size, 0.01f)
    }

    @Test
    fun `zooming in 2x halves the crop square size`() {
        val rect = SquareCropper.calculateCropRect(
            imageWidth = 1000,
            imageHeight = 1000,
            viewportSize = 500f,
            transform = CropTransform(scale = 2f, offsetX = 0f, offsetY = 0f)
        )

        assertEquals(250f, rect.left, 0.01f)
        assertEquals(250f, rect.top, 0.01f)
        assertEquals(500f, rect.size, 0.01f)
    }

    @Test
    fun `clampTransform prevents scale below 1x and above 5x`() {
        val tooSmall = SquareCropper.clampTransform(
            transform = CropTransform(scale = 0.2f, offsetX = 100f, offsetY = 100f),
            imageWidth = 500,
            imageHeight = 500,
            viewportSize = 500f
        )
        assertEquals(1f, tooSmall.scale, 0.01f)
        assertEquals(0f, tooSmall.offsetX, 0.01f)
        assertEquals(0f, tooSmall.offsetY, 0.01f)

        val tooBig = SquareCropper.clampTransform(
            transform = CropTransform(scale = 10f, offsetX = 0f, offsetY = 0f),
            imageWidth = 500,
            imageHeight = 500,
            viewportSize = 500f
        )
        assertEquals(5f, tooBig.scale, 0.01f)
    }
}
