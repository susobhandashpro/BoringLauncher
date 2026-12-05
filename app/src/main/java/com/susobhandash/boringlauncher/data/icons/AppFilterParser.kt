package com.susobhandash.boringlauncher.data.icons

import org.w3c.dom.Element
import java.io.InputStream
import javax.xml.parsers.DocumentBuilderFactory

data class IconPackMapping(
    val componentToDrawable: Map<String, String>,
    val orderedDrawables: List<String>
)

/**
 * Parses standard Android icon-pack `appfilter.xml` definitions into component-to-drawable lookups.
 */
object AppFilterParser {

    fun componentKey(packageName: String, activityName: String): String {
        return "ComponentInfo{$packageName/$activityName}"
    }

    fun normalizeDrawableName(raw: String): String {
        return raw.trim()
            .removePrefix("@drawable/")
            .substringBeforeLast(".")
            .trim()
    }

    fun parse(inputStream: InputStream): IconPackMapping {
        val map = LinkedHashMap<String, String>()
        val drawables = LinkedHashSet<String>()

        runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val document = factory.newDocumentBuilder().parse(inputStream)
            val items = document.getElementsByTagName("item")
            for (i in 0 until items.length) {
                val element = items.item(i) as? Element ?: continue
                val component = element.getAttribute("component").trim()
                val drawable = normalizeDrawableName(element.getAttribute("drawable"))
                if (component.isNotEmpty() && drawable.isNotEmpty()) {
                    map[component] = drawable
                    drawables += drawable
                }
            }
        }

        return IconPackMapping(
            componentToDrawable = map,
            orderedDrawables = drawables.toList()
        )
    }
}
