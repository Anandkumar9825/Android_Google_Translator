package com.example.google_translator


import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.ml.common.modeldownload.FirebaseModelDownloadConditions
import com.google.firebase.ml.naturallanguage.FirebaseNaturalLanguage
import com.google.firebase.ml.naturallanguage.translate.FirebaseTranslateLanguage
import com.google.firebase.ml.naturallanguage.translate.FirebaseTranslatorOptions

// Import For PDF.
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.view.View
import android.widget.Button
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    // Declare Variable.
    private lateinit var fromSpinner: Spinner       // For From Language.
    private lateinit var toSpinner: Spinner         // For To Language.
    private lateinit var sourceEdit: TextInputEditText  // To Insert TextBox.
    private lateinit var micIv: ImageView       // To Insert Mic.
    private lateinit var translatedTV: TextView     // Display Translated Data.
    private lateinit var btnSpeaker: ImageButton    // To Speak Translated Data.
    private lateinit var btnDownloadPdf: Button     // To Download PDF.
    private lateinit var btnChangeLanguage: Button  // To Change UI.
    private lateinit var btnCopy: ImageButton       // To Copy Data.


    private var tts: TextToSpeech? = null   // Text To Speech.

    // Choose Languages.
    private val fromLanguages =
        arrayOf("From", "English", "Hindi", "Gujarati", "Urdu", "Bengali", "Arabic")
    private val toLanguages =
        arrayOf("To", "English", "Hindi", "Gujarati", "Urdu", "Bengali", "Arabic")

    companion object {
        private const val REQUEST_PERMISSION_CODE = 1
    }

    private var fromLanguageCode = 0
    private var toLanguageCode = 0

    // For handling rapid user input.
    private val debounceHandler = Handler(Looper.getMainLooper())
    private var pendingRunnable: Runnable? = null

    // Delay translation requests until the user stops typing for a short period(default 400 milliseconds).
    private fun requestTranslateWithDebounce(delayMs: Long = 400L) {
        pendingRunnable?.let { debounceHandler.removeCallbacks(it) }
        pendingRunnable = Runnable {
            val text = sourceEdit.text?.toString().orEmpty()
            if (text.isNotEmpty() && fromLanguageCode != 0 && toLanguageCode != 0) {
                translateText(fromLanguageCode, toLanguageCode, text)
            } else translatedTV.text = ""
        }.also { debounceHandler.postDelayed(it, delayMs) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Setup Screen.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContentView(R.layout.activity_main)

        // Initialize elements.
        fromSpinner = findViewById(R.id.idFromSpinner)
        toSpinner = findViewById(R.id.idToSpinner)
        sourceEdit = findViewById(R.id.idEditSource)
        micIv = findViewById(R.id.idIVMic)
        translatedTV = findViewById(R.id.idTVTranslatedTV)
        btnSpeaker = findViewById(R.id.btnSpeaker)
        btnDownloadPdf = findViewById(R.id.btnDownloadPdf)
        btnChangeLanguage = findViewById(R.id.btnChangeLanguage)
        btnCopy = findViewById(R.id.btnCopy)


        // Dark theme background for spinners
        fromSpinner.setBackgroundColor(Color.DKGRAY)
        toSpinner.setBackgroundColor(Color.DKGRAY)

        // Setup adapters for spinners
        val fromAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            fromLanguages
        )
        fromAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        fromSpinner.adapter = fromAdapter

        val toAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            toLanguages
        )
        toAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        toSpinner.adapter = toAdapter


        // Default language selections.
        fromSpinner.setSelection(fromLanguages.indexOf("English"))
        toSpinner.setSelection(toLanguages.indexOf("Hindi"))
        fromLanguageCode = FirebaseTranslateLanguage.EN
        toLanguageCode = FirebaseTranslateLanguage.HI

        fromSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {
                fromLanguageCode = getLanguageCode(fromLanguages[position])
                requestTranslateWithDebounce(0L)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        toSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, position: Int, id: Long
            ) {
                toLanguageCode = getLanguageCode(toLanguages[position])
                setTtsLanguageFor(toLanguageCode)
                requestTranslateWithDebounce(0L)
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }


        // Auto language detection on text input.
        sourceEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {
            }

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                translatedTV.text = if (!s.isNullOrEmpty()) "Translating..." else ""
                val inputText = s?.toString().orEmpty()
                if (inputText.isNotEmpty()) {
                    detectLanguage(inputText) { detectedLangCode ->
                        if (detectedLangCode.isNotEmpty()) {
                            val languageName = languageTagToSpinnerName(detectedLangCode)
                            val pos = fromLanguages.indexOf(languageName)
                            if (pos >= 0) {
                                fromSpinner.setSelection(pos)
                            }
                            fromLanguageCode = languageCodeFromFirebaseLang(detectedLangCode)
                            requestTranslateWithDebounce()
                        } else {
                            fromLanguageCode = 0
                            translatedTV.text = ""
                        }
                    }
                } else {
                    translatedTV.text = ""
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // Copy Button.
        btnCopy.setOnClickListener {
            val textToCopy = translatedTV.text?.toString().orEmpty()
            if (textToCopy.isNotBlank()) {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("Translated Text", textToCopy)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Nothing to copy", Toast.LENGTH_SHORT).show()
            }
        }

        // Mic button launches speech.
        micIv.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak To Convert Into Text.")
            }
            try {
                startActivityForResult(intent, REQUEST_PERMISSION_CODE)
            } catch (e: Exception) {
                toast(e.message.orEmpty())
            }
        }

        // Initialize text-to-speech Mic.
        tts = TextToSpeech(this) { setTtsLanguageFor(toLanguageCode) }
        btnSpeaker.setOnClickListener {
            val text = translatedTV.text?.toString().orEmpty()
            if (text.isBlank()) {
                toast("Nothing to speak")
            } else {
                setTtsLanguageFor(toLanguageCode)
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts-translate")
            }
        }

        // Download PDF Button
        btnDownloadPdf.setOnClickListener {
            val sourceText = sourceEdit.text?.toString().orEmpty()
            val translatedText = translatedTV.text?.toString().orEmpty()
            val sourceLanguage = fromSpinner.selectedItem?.toString().orEmpty()
            val targetLanguage = toSpinner.selectedItem?.toString().orEmpty()
            when {
                sourceText.isEmpty() -> toast("No source text to save!")
                translatedText.isEmpty() -> toast("No translated text to save!")
                sourceLanguage == "From" || targetLanguage == "To" -> toast("Please select valid languages.")
                else -> saveTranslationAsPdf(this, sourceText, translatedText, sourceLanguage, targetLanguage)
            }
        }

        // Change Language Button changes app Language.
        btnChangeLanguage.setOnClickListener { showLanguageDialog() }
    }



    // Handle speech recognition result
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PERMISSION_CODE && resultCode == RESULT_OK && data != null) {
            val result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!result.isNullOrEmpty()) sourceEdit.setText(result[0])
        }
    }

    // Detect language of input text using Firebase ML Kit
    private fun detectLanguage(text: String, onLanguageDetected: (languageCode: String) -> Unit) {
        val languageIdentifier = FirebaseNaturalLanguage.getInstance().getLanguageIdentification()
        languageIdentifier.identifyLanguage(text)
            .addOnSuccessListener { languageCode ->
                if (languageCode != "und") {
                    onLanguageDetected(languageCode)
                } else {
                    onLanguageDetected("")
                }
            }
            .addOnFailureListener { onLanguageDetected("") }
    }

    // Translate text using Firebase ML Kit Translator
    private fun translateText(fromLanguageCode: Int, toLanguageCode: Int, source: String) {
        if (fromLanguageCode == toLanguageCode) {
            translatedTV.text = source
            return
        }
        translatedTV.text = "Translating..."
        val options = FirebaseTranslatorOptions.Builder()
            .setSourceLanguage(fromLanguageCode)
            .setTargetLanguage(toLanguageCode)
            .build()
        val translator = FirebaseNaturalLanguage.getInstance().getTranslator(options)
        val conditions = FirebaseModelDownloadConditions.Builder().build()
        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                translator.translate(source)
                    .addOnSuccessListener { translated -> translatedTV.text = translated }
                    .addOnFailureListener { e -> translatedTV.text = "Translation failed: ${e.message}" }
            }
            .addOnFailureListener { e -> translatedTV.text = "Fail To Download Language Model: ${e.message}" }
    }

    // Map spinner language string to Firebase translate code
    private fun getLanguageCode(language: String): Int = when (language) {
        "English" -> FirebaseTranslateLanguage.EN
        "Hindi" -> FirebaseTranslateLanguage.HI
        "Gujarati" -> FirebaseTranslateLanguage.GU
        "Urdu" -> FirebaseTranslateLanguage.UR
        "Bengali" -> FirebaseTranslateLanguage.BN
        "Arabic" -> FirebaseTranslateLanguage.AR
        else -> 0
    }

    // Map Firebase language code to translate code
    private fun languageCodeFromFirebaseLang(languageTag: String): Int = when (languageTag) {
        "en" -> FirebaseTranslateLanguage.EN
        "hi" -> FirebaseTranslateLanguage.HI
        "gu" -> FirebaseTranslateLanguage.GU
        "ur" -> FirebaseTranslateLanguage.UR
        "bn" -> FirebaseTranslateLanguage.BN
        "ar" -> FirebaseTranslateLanguage.AR
        else -> 0
    }

    // Map Firebase language tag to spinner display string
    private fun languageTagToSpinnerName(languageTag: String): String = when (languageTag) {
        "en" -> "English"
        "hi" -> "Hindi"
        "gu" -> "Gujarati"
        "ur" -> "Urdu"
        "bn" -> "Bengali"
        "ar" -> "Arabic"
        else -> "From"
    }

    // Set TextToSpeech language based on code
    private fun setTtsLanguageFor(code: Int) {
        val locale = when (code) {
            FirebaseTranslateLanguage.EN -> Locale.ENGLISH
            FirebaseTranslateLanguage.HI -> Locale("hi", "IN")
            FirebaseTranslateLanguage.GU -> Locale("gu", "IN")
            FirebaseTranslateLanguage.UR -> Locale("ur", "PK")
            FirebaseTranslateLanguage.BN -> Locale("bn", "IN")
            FirebaseTranslateLanguage.AR -> Locale("ar", "SA")
            else -> Locale.ENGLISH
        }
        val res = tts?.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.ENGLISH)
        }
    }

    private fun Context.toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    // Save translation as PDF file in Downloads directory
    fun saveTranslationAsPdf(
        context: Context,
        sourceText: String,
        translatedText: String,
        sourceLanguage: String,
        targetLanguage: String
    ) {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        val paint = Paint()
        val margin = 40f
        var y = margin

        paint.textSize = 18f
        paint.isFakeBoldText = true
        canvas.drawText("Translation Result", margin, y, paint)
        y += paint.textSize + 20

        paint.textSize = 14f
        paint.isFakeBoldText = false
        canvas.drawText("From: $sourceLanguage", margin, y, paint)
        y += paint.textSize + 8
        canvas.drawText("To: $targetLanguage", margin, y, paint)
        y += paint.textSize + 20

        paint.strokeWidth = 1f
        canvas.drawLine(margin, y, pageInfo.pageWidth - margin, y, paint)
        y += 20

        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText("Input Text:", margin, y, paint)
        y += paint.textSize + 10

        paint.textSize = 14f
        paint.isFakeBoldText = false
        y = drawMultilineText(sourceText, canvas, paint, margin, y, pageInfo.pageWidth - 2 * margin)
        y += 30

        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas.drawText("Translated Text:", margin, y, paint)
        y += paint.textSize + 10

        paint.textSize = 14f
        paint.isFakeBoldText = false
        drawMultilineText(translatedText, canvas, paint, margin, y, pageInfo.pageWidth - 2 * margin)

        pdfDocument.finishPage(page)

        try {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, "translation_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            outputStream.close()
            toast("PDF saved to Downloads/${file.name}")
        } catch (e: IOException) {
            toast("Error saving PDF: ${e.message}")
        } finally {
            pdfDocument.close()
        }
    }

    // Draw multiline text on PDF canvas with wrapping
    fun drawMultilineText(
        text: String,
        canvas: Canvas,
        paint: Paint,
        startX: Float,
        startY: Float,
        maxWidth: Float
    ): Float {
        val words = text.split(" ")
        var y = startY
        val lineHeight = paint.descent() - paint.ascent() + 5
        var line = ""
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxWidth) {
                canvas.drawText(line, startX, y, paint)
                y += lineHeight
                line = word
            } else line = test
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, startX, y, paint)
            y += lineHeight
        }
        return y
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    // Dialog for setting app language using AndroidX AppCompatDelegate
    private fun showLanguageDialog() {
        val languages = arrayOf("English", "Hindi", "Gujarati")
        val codes = arrayOf("en", "hi", "gu")
        AlertDialog.Builder(this)
            .setTitle("Choose Language")
            .setItems(languages) { _, which ->
                setAppLanguage(codes[which])
            }
            .show()
    }

    // Change app locale.
    private fun setAppLanguage(languageCode: String) {
        val appLocale = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(appLocale)
        recreate()
    }
}
