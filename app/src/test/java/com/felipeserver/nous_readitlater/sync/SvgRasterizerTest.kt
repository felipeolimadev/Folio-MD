package com.felipeserver.nous_readitlater.sync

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
class SvgRasterizerTest {
    private fun svg(content: String, width: String = "200", height: String = "100"): String = """
        <svg xmlns="http://www.w3.org/2000/svg" width="$width" height="$height" viewBox="0 0 200 100">
            $content
        </svg>
    """.trimIndent()

    @Test fun rasterizesStaticShapesAndLocalGradientsToBoundedPng() {
        val source = svg(
            """
                <defs>
                    <linearGradient id="paint">
                        <stop offset="0%" stop-color="#ff0000"/>
                        <stop offset="100%" stop-color="#0000ff"/>
                    </linearGradient>
                </defs>
                <rect width="200" height="100" fill="url(#paint)"/>
                <circle cx="100" cy="50" r="18" fill="#00ff00"/>
            """.trimIndent(),
        )

        val png = requireNotNull(SvgRasterizer.rasterize(source.toByteArray()))
        assertTrue(png.size in 1..SvgRasterizer.MAX_OUTPUT_BYTES)
        assertEquals("image/png", OfflineImagePolicy.rasterMime(png))

        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
        try {
            assertTrue(bitmap.width <= 1280)
            assertTrue(bitmap.height <= 1280)
            assertTrue(bitmap.width.toLong() * bitmap.height <= 1280L * 1280L)
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            assertTrue("SVG output must contain rendered opaque pixels", pixels.any { Color.alpha(it) > 0 })
            assertTrue(
                "The green circle must survive rasterization",
                pixels.any {
                    Color.alpha(it) > 100 && Color.green(it) > 200 &&
                        Color.red(it) < 80 && Color.blue(it) < 80
                },
            )
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun acceptsLocalXlinkReferencesWithoutAllowingExternalResources() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg"
                 xmlns:xlink="http://www.w3.org/1999/xlink"
                 width="40" height="20" viewBox="0 0 40 20">
                <defs>
                    <linearGradient id="base">
                        <stop offset="0%" stop-color="#ff0000"/>
                        <stop offset="100%" stop-color="#0000ff"/>
                    </linearGradient>
                    <linearGradient id="derived" xlink:href="#base"/>
                </defs>
                <rect width="40" height="20" fill="url(#derived)"/>
            </svg>
        """.trimIndent()

        assertNotNull(SvgRasterizer.rasterize(source.toByteArray()))
    }

    @Test fun acceptsViewBoxWhenExplicitDimensionsAreAbsent() {
        val source = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 20">
                <rect width="40" height="20" fill="#336699"/>
            </svg>
        """.trimIndent()

        val png = requireNotNull(SvgRasterizer.rasterize(source.toByteArray()))
        val bitmap = requireNotNull(BitmapFactory.decodeByteArray(png, 0, png.size))
        try {
            assertEquals(2f, bitmap.width.toFloat() / bitmap.height.toFloat(), 0.02f)
        } finally {
            bitmap.recycle()
        }
    }

    @Test fun rejectsMalformedXmlAndUnsafeActiveOrExternalContent() {
        val valid = svg("<rect width=\"200\" height=\"100\" fill=\"#fff\"/>")
        val malicious = listOf(
            "<!DOCTYPE svg [<!ENTITY x \"boom\">]>$valid",
            "<!DOCTYPE svg SYSTEM \"https://evil.example/external.dtd\">$valid",
            valid.replace("<svg ", "<?xml-stylesheet href=\"https://evil.example/style.css\"?>\n<svg "),
            valid.replace("<svg ", "<?evil instruction?>\n<svg "),
            valid.replace("</svg>", "<script>alert(1)</script></svg>"),
            valid.replace("</svg>", "<foreignObject><div>active</div></foreignObject></svg>"),
            valid.replace("</svg>", "<image href=\"https://evil.example/image.png\"/></svg>"),
            valid.replace("</svg>", "<a href=\"https://evil.example/\">external</a></svg>"),
            valid.replace("</svg>", "<a xmlns:xlink=\"http://www.w3.org/1999/xlink\" xlink:href=\"https://evil.example/\">external</a></svg>"),
            valid.replace("</svg>", "<filter id=\"blur\"><feGaussianBlur stdDeviation=\"4\"/></filter></svg>"),
            valid.replace("</svg>", "<animateColor attributeName=\"fill\" from=\"red\" to=\"blue\"/></svg>"),
            valid.replace("</svg>", "<rect fill=\"url(https://evil.example/paint.svg#x)\"/></svg>"),
            valid.replace("</svg>", "<rect fill=\"url (https://evil.example/paint.svg#x)\"/></svg>"),
            valid.replace("</svg>", "<rect fill=\"u/**/rl(https://evil.example/paint.svg#x)\"/></svg>"),
            valid.replace("</svg>", """<rect fill="u\72l(https://evil.example/paint.svg#x)"/></svg>"""),
            valid.replace("</svg>", "<style>@import url(https://evil.example/style.css);</style></svg>"),
            valid.replace("</svg>", "<rect style=\"fill:url(data:image/svg+xml,AAAA)\"/></svg>"),
            valid.replace("<svg ", "<svg xml:base=\"https://evil.example/root/\" "),
            valid.replace("</svg>", "<use href=\"#local-shape\"/></svg>"),
        )

        malicious.forEachIndexed { index, source ->
            assertNull("Unsafe SVG case $index must be rejected", SvgRasterizer.rasterize(source.toByteArray()))
        }
        assertNull(SvgRasterizer.rasterize("<svg><rect></svg>".toByteArray()))
    }

    @Test fun enforcesSourceStructureTextAndViewportLimits() {
        val oversized = svg("<rect/>") + " ".repeat(SvgRasterizer.MAX_SOURCE_BYTES)
        val tooManyElements = svg("<rect/>".repeat(4096))
        val tooDeep = svg("<g>".repeat(32) + "<rect/>" + "</g>".repeat(32))
        val tooManyAttributes = svg("<rect " + (0..64).joinToString(" ") { "data-$it=\"x\"" } + "/>")
        val manyAttributes = (0..63).joinToString(" ") { "data-$it=\"x\"" }
        val tooManyTotalAttributes = svg((0..128).joinToString("") { "<rect $manyAttributes/>" })
        val tooManyAttributeCharacters = svg(
            "<rect " + (0..63).joinToString(" ") { "data-$it=\"" + "x".repeat(8192) + "\"" } + "/>",
        )
        val longAttribute = svg("<rect data-note=\"" + "x".repeat(8193) + "\"/>")
        val tooMuchText = svg("<text>" + "x".repeat(64 * 1024 + 1) + "</text>")
        val pathData = "M0 0 " + "L1 1 ".repeat(1000)
        val pathElement = "<path d=\"" + pathData + "\"/>"
        val tooMuchPathData = svg(pathElement.repeat(60))
        val extremeAspectRatio = svg("<rect/>", width = "10000", height = "1")
            .replace(" viewBox=" + '"' + "0 0 200 100" + '"', "")

        listOf(
            oversized, tooManyElements, tooDeep, tooManyAttributes,
            tooManyTotalAttributes, tooManyAttributeCharacters,
            longAttribute, tooMuchText, tooMuchPathData, extremeAspectRatio,
        ).forEachIndexed { index, source ->
            assertNull("Bounded SVG case $index must be rejected", SvgRasterizer.rasterize(source.toByteArray()))
        }
    }

    @Test fun outputViewportRemainsBoundedForHugeDeclaredDimensions() {
        val source = svg("<rect width=\"200\" height=\"100\" fill=\"#123456\"/>",
            width = "100000", height = "50000")

        val png = requireNotNull(SvgRasterizer.rasterize(source.toByteArray()))
        assertTrue(png.size <= SvgRasterizer.MAX_OUTPUT_BYTES)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(png, 0, png.size, bounds)
        assertTrue(bounds.outWidth in 1..1280)
        assertTrue(bounds.outHeight in 1..1280)
        assertTrue(bounds.outWidth.toLong() * bounds.outHeight <= 1280L * 1280L)
    }
}
