package io.github.junggikim.detekt.baselinefragments

import org.xml.sax.Attributes
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler
import java.io.InputStream
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParserFactory

internal object FragmentXml {
    fun canonicalElement(id: String): String {
        require(id.isNotBlank()) { "A baseline ID must not be blank." }
        require(id.all(::isXmlCharacter)) { "A baseline ID contains an XML-forbidden character." }
        return "<ID>${id.escapeXml()}</ID>"
    }

    private fun isXmlCharacter(character: Char): Boolean =
        character == '\t' || character == '\n' || character == '\r' ||
            (character.code in 0x20..0xD7FF) || character.code in 0xE000..0xFFFD

    fun read(input: InputStream): String =
        try {
            val handler = IdHandler()
            parser().parse(input, handler)
            handler.id()
        } catch (error: SAXException) {
            throw IllegalArgumentException("A fragment must contain exactly one valid ID element.", error)
        }

    private fun parser() = SAXParserFactory.newInstance()
        .apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        }
        .newSAXParser()

    private fun String.escapeXml(): String = buildString(length) {
        this@escapeXml.forEach { character ->
            append(
                when (character) {
                    '&' -> "&amp;"
                    '<' -> "&lt;"
                    '>' -> "&gt;"
                    '\r' -> "&#13;"
                    else -> character
                },
            )
        }
    }

    private class IdHandler : DefaultHandler() {
        private var depth = 0
        private var idCount = 0
        private val content = StringBuilder()

        override fun startElement(uri: String, localName: String, qName: String, attributes: Attributes) {
            depth++
            if (depth != 1 || qName != "ID" || attributes.length != 0 || idCount != 0) {
                throw SAXException("A fragment must contain exactly one ID element.")
            }
            idCount++
        }

        override fun characters(ch: CharArray, start: Int, length: Int) {
            if (depth == 1) content.append(ch, start, length)
        }

        override fun endElement(uri: String, localName: String, qName: String) {
            if (depth != 1 || qName != "ID") {
                throw SAXException("A fragment must contain exactly one ID element.")
            }
            depth--
        }

        fun id(): String {
            if (idCount != 1 || depth != 0 || content.isBlank()) {
                throw SAXException("A fragment must contain exactly one non-empty ID element.")
            }
            return content.toString()
        }
    }
}
