package com.felipeserver.nous_readitlater.sync

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SvgRasterizerViewportTest {
    private fun decode(source: String): Bitmap {
        val png = requireNotNull(SvgRasterizer.rasterize(source.toByteArray()))
        assertTrue(png.size <= SvgRasterizer.MAX_OUTPUT_BYTES)
        return requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
    }

    @Test fun scalesViewBoxContentAcrossTheEntireBoundedBitmap() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg"
                 width="200" height="100" viewBox="0 0 200 100">
                <rect width="200" height="100" fill="#123456"/>
                <circle cx="100" cy="50" r="18" fill="#00ff00"/>
            </svg>
        """.trimIndent()

        val bitmap = decode(source)
        try {
            assertEquals(1280, bitmap.width)
            assertEquals(640, bitmap.height)
            assertEquals(Color.rgb(18, 52, 86), bitmap.getPixel(10, 10))
            assertEquals(Color.GREEN, bitmap.getPixel(bitmap.width / 2, bitmap.height / 2))
            assertEquals(Color.rgb(18, 52, 86), bitmap.getPixel(bitmap.width - 10, bitmap.height - 10))
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun synthesizesIntrinsicViewBoxWhenSourceHasNoViewBox() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg" width="200" height="100">
                <rect width="200" height="100" fill="#336699"/>
                <circle cx="100" cy="50" r="18" fill="#00ff00"/>
            </svg>
        """.trimIndent()

        val bitmap = decode(source)
        try {
            assertEquals(1280, bitmap.width)
            assertEquals(640, bitmap.height)
            assertEquals(Color.rgb(51, 102, 153), bitmap.getPixel(10, 10))
            assertEquals(Color.GREEN, bitmap.getPixel(bitmap.width / 2, bitmap.height / 2))
            assertEquals(Color.rgb(51, 102, 153), bitmap.getPixel(bitmap.width - 10, bitmap.height - 10))
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun percentageDimensionsUseTheDeclaredViewBoxForAspectRatioAndScaling() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg"
                 width="100%" height="100%" viewBox="0 0 100 50">
                <rect width="100" height="50" fill="#884422"/>
            </svg>
        """.trimIndent()

        val bitmap = decode(source)
        try {
            assertEquals(1280, bitmap.width)
            assertEquals(640, bitmap.height)
            assertEquals(Color.rgb(136, 68, 34), bitmap.getPixel(bitmap.width / 2, bitmap.height / 2))
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun rejectsPercentageDimensionsWithoutViewBox() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg" width="100%" height="100%">
                <rect width="100" height="50" fill="#884422"/>
            </svg>
        """.trimIndent()

        assertNull(SvgRasterizer.rasterize(source.toByteArray()))
    }

    @Test fun rejectsZeroExplicitDimensionsEvenWhenViewBoxIsValid() {
        val widthZero = """
            <svg xmlns="http://www.w3.org/2000/svg"
                 width="0" height="100" viewBox="0 0 200 100">
                <rect width="200" height="100" fill="#123456"/>
            </svg>
        """.trimIndent()
        val heightZero = widthZero.replace(
            "width=\"0\" height=\"100\"",
            "width=\"200\" height=\"0\"",
        )

        val negativeDimensions = widthZero.replace(
            "width=\"0\" height=\"100\"",
            "width=\"-200\" height=\"-100\"",
        )

        assertNull(SvgRasterizer.rasterize(widthZero.toByteArray()))
        assertNull(SvgRasterizer.rasterize(heightZero.toByteArray()))
        assertNull(SvgRasterizer.rasterize(negativeDimensions.toByteArray()))
    }

    @Test fun rejectsZeroDimensionWhenTheOtherRootDimensionIsPercentage() {
        val widthZero = """
            <svg xmlns="http://www.w3.org/2000/svg"
                 width="0" height="100%" viewBox="0 0 200 100">
                <rect width="200" height="100" fill="#123456"/>
            </svg>
        """.trimIndent()
        val heightZero = widthZero.replace(
            "width=\"0\" height=\"100%\"",
            "width=\"100%\" height=\"0\"",
        )

        assertNull(SvgRasterizer.rasterize(widthZero.toByteArray()))
        assertNull(SvgRasterizer.rasterize(heightZero.toByteArray()))
    }

    @Test fun rejectsExtremeExplicitViewportEvenWhenViewBoxWouldHideItsRatio() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg"
                 width="10000" height="1" viewBox="0 0 200 100">
                <rect width="200" height="100" fill="#fff"/>
            </svg>
        """.trimIndent()

        assertNull(SvgRasterizer.rasterize(source.toByteArray()))
    }
}
