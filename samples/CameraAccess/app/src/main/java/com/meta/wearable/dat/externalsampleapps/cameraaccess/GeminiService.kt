package com.meta.wearable.dat.externalsampleapps.cameraaccess

import android.graphics.Bitmap
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class VoiceCommand {
    TAKE_PHOTO,
    IDENTIFY_PHOTO,
    START_STREAMING,
    STOP_STREAMING,
    UNKNOWN
}

class GeminiService {
    private val model = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    suspend fun classifyCommand(text: String): VoiceCommand = withContext(Dispatchers.IO) {
        val prompt = """
            You are an assistant for a camera app. 
            Classify the following spoken text into one of these commands:
            TAKE_PHOTO, IDENTIFY_PHOTO, START_STREAMING, STOP_STREAMING, UNKNOWN.
            
            TAKE_PHOTO can be expressed in variations such as take a picture, photo it, etc.
            IDENTIFY_PHOTO can be expressed in variations such as identify it, describe it, id the object, etc.
            
            
            Return ONLY the command name.
            
            Text: "$text"
        """.trimIndent()

        return@withContext try {
            val response = model.generateContent(prompt)
            VoiceCommand.valueOf(response.text?.trim() ?: "UNKNOWN")
        } catch (e: Exception) {
            VoiceCommand.UNKNOWN
        }
    }

    suspend fun describeImage(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val prompt = """You are archeologist analyzing photos from digging sites.
                        -- try tell objects of interest from background. Ignore background. 
                        -- Identify the top 3 most dominant objects in the foreground by their size.
                        -- if more than 3 objects in the foreground, return 'cluttered photo, take it again with a clean background' 
                        -- Name each object, only describe the most dominant one along with the years it is most likely from.
                        NOTE: Keep total response concise, suitable for text-to-speech, and to no more than 30 words"""
        val inputContent = content {
            image(bitmap)
            text(prompt)
        }

        return@withContext try {
            val response = model.generateContent(inputContent)
            response.text ?: "I couldn't identify anything in the photo."
        } catch (e: Exception) {
            "Error identifying the photo: ${e.message}"
        }
    }
}
