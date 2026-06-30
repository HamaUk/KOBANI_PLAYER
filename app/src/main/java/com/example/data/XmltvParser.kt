package com.aistudio.kurdiptv.kpqmz.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class XmltvParser {

    fun parse(inputStream: InputStream): List<Programme> {
        val programmes = mutableListOf<Programme>()
        val parser: XmlPullParser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, null)

        var eventType = parser.eventType
        var currentProgramme: ProgrammeBuilder? = null
        val dateFormat = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val name = parser.name
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (name == "programme") {
                        currentProgramme = ProgrammeBuilder()
                        currentProgramme.channelName = parser.getAttributeValue(null, "channel") ?: ""
                        
                        val startStr = parser.getAttributeValue(null, "start")
                        val stopStr = parser.getAttributeValue(null, "stop")
                        
                        try {
                            if (startStr != null) currentProgramme.startTime = dateFormat.parse(startStr)?.time ?: 0L
                            if (stopStr != null) currentProgramme.endTime = dateFormat.parse(stopStr)?.time ?: 0L
                        } catch (e: Exception) {
                            // Date format fallback if needed
                        }
                    } else if (currentProgramme != null) {
                        when (name) {
                            "title" -> currentProgramme.title = readText(parser)
                            "desc" -> currentProgramme.description = readText(parser)
                            "category" -> currentProgramme.category = readText(parser)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (name == "programme" && currentProgramme != null) {
                        programmes.add(currentProgramme.build())
                        currentProgramme = null
                    }
                }
            }
            eventType = parser.next()
        }
        return programmes
    }

    private fun readText(parser: XmlPullParser): String {
        var result = ""
        if (parser.next() == XmlPullParser.TEXT) {
            result = parser.text
            parser.nextTag()
        }
        return result
    }

    private class ProgrammeBuilder {
        var channelName: String = ""
        var title: String = ""
        var description: String? = null
        var startTime: Long = 0L
        var endTime: Long = 0L
        var category: String? = null

        fun build(): Programme {
            return Programme(
                channelName = channelName,
                title = title,
                description = description,
                startTime = startTime,
                endTime = endTime,
                category = category
            )
        }
    }
}
