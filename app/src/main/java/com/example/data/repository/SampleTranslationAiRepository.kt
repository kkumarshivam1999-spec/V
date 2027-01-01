package com.example.data.repository

import com.example.data.model.AlternativeTranslation
import com.example.data.model.IdiomConversionResult
import com.example.data.model.IdiomExpression
import com.example.data.model.IdiomIntensity
import com.example.data.model.TranslationMode
import com.example.data.model.TranslationResult
import kotlinx.coroutines.delay

/**
 * Placeholder repository used when Firebase AI Logic is not enabled.
 * Returns clearly labeled sample preview responses across 450+ catalog languages and dialects.
 */
class SampleTranslationAiRepository : TranslationAiRepository {
    override val isLiveAiEnabled: Boolean = false

    private val tones = listOf(
        "Casual" to "Everyday relaxed phrasing",
        "Formal" to "Polite, structured register",
        "Warm & Friendly" to "Natural social tone",
        "Concise" to "Shortest natural phrasing",
        "Respectful" to "Honorific & courteous form",
        "Conversational" to "Spoken street cadence",
        "Professional" to "Workplace or email ready",
        "Emphatic" to "Adds strong feeling & clarity",
        "Storytelling" to "Narrative, expressive cadence",
        "Regional Flavor" to "Tailored toward local dialect rhythm",
    )

    override suspend fun translate(request: TranslationRequest): TranslationResult {
        delay(420)
        val input = request.sourceText.trim()
        val targetCode = request.targetLanguage.code.lowercase()
        val dialectName = request.targetDialect.name

        val curated = lookupCuratedSample(input, targetCode, request.mode)
        if (curated != null) {
            return TranslationResult(
                sourceText = input,
                sourceLanguage = request.sourceLanguage,
                sourceDialect = request.sourceDialect,
                targetLanguage = request.targetLanguage,
                targetDialect = request.targetDialect,
                mode = request.mode,
                primaryTranslation = curated.primary,
                phoneticHint = curated.phonetic,
                alternatives = curated.alternatives,
                idiomSuggestions = curated.idioms,
                isSamplePreview = true,
            )
        }

        val prefix = if (request.mode == TranslationMode.IDIOM) "Sample idiom" else "Sample"
        val primary = when (targetCode) {
            "hi" -> when {
                dialectName.contains("Bhojpuri", true) -> "[$prefix · भोजपुरी] \"$input\" के सहज भोजपुरी भाव (लाइव अनुवाद हेतु Firebase जोड़ें)"
                dialectName.contains("Awadhi", true) -> "[$prefix · अवधी] \"$input\" के अवधी रूप (लाइव अनुवाद हेतु Firebase जोड़ें)"
                dialectName.contains("Haryanvi", true) -> "[$prefix · हरियाणवी] \"$input\" का हरियाणवी लय (लाइव अनुवाद हेतु Firebase जोड़ें)"
                else -> "[$prefix · हिन्दी ($dialectName)] \"$input\" (लाइव AI अनुवाद हेतु Firebase AI Logic आवश्यक)"
            }
            "es" -> "[$prefix · Español ($dialectName)] \"$input\" (vista previa de muestra)"
            "fr" -> "[$prefix · Français ($dialectName)] « $input » (aperçu d'exemple)"
            "ar" -> "[$prefix · العربية ($dialectName)] «$input» (معاينة نموذجية)"
            else -> "[$prefix · ${request.targetLanguage.name} ($dialectName)] \"$input\""
        }

        val alternatives = tones.mapIndexed { index, (tone, note) ->
            AlternativeTranslation(
                rank = index + 1,
                text = when (request.mode) {
                    TranslationMode.IDIOM -> "[$tone sample idiom · $dialectName] Expressive rewrite #${index + 1} for \"$input\""
                    TranslationMode.STANDARD -> "[$tone sample · $dialectName] Alternative #${index + 1} for \"$input\""
                },
                tone = tone,
                nuanceNote = if (index == 9) {
                    if (request.targetDialect.code.endsWith("-normal")) {
                        "Neutral everyday ${request.targetLanguage.name}"
                    } else {
                        "Styled for $dialectName (${request.targetDialect.regionNote.ifBlank { request.targetLanguage.region.label }})"
                    }
                } else {
                    "$note · Sample preview"
                },
            )
        }

        val idioms = buildGenericIdioms(input, request.targetLanguage.name, dialectName)

        return TranslationResult(
            sourceText = input,
            sourceLanguage = request.sourceLanguage,
            sourceDialect = request.sourceDialect,
            targetLanguage = request.targetLanguage,
            targetDialect = request.targetDialect,
            mode = request.mode,
            primaryTranslation = primary,
            phoneticHint = "Sample preview · ${request.targetLanguage.code.uppercase()} / $dialectName",
            alternatives = alternatives,
            idiomSuggestions = idioms,
            isSamplePreview = true,
        )
    }

    override suspend fun convertToIdioms(request: IdiomRequest): IdiomConversionResult {
        delay(380)
        val input = request.sentence.trim()
        val lower = input.lowercase()
        val langName = request.targetLanguage.name
        val dialectName = request.targetDialect.name
        val code = request.targetLanguage.code.lowercase()

        val expressions = when {
            lower.contains("tired") || lower.contains("exhausted") || lower.contains("thak") -> when (code) {
                "hi" -> listOf(
                    IdiomExpression("चूर-चूर हो जाना", "To be completely shattered (with fatigue)", "Expressive Hindi", "आज काम करते-करते मैं पूरी तरह चूर-चूर हो गया।"),
                    IdiomExpression("दम निकल जाना", "For breath to leave the body", "Colloquial", "इतनी भागदौड़ के बाद तो दम ही निकल गया।"),
                    IdiomExpression("अंग-अंग ढीला पड़ जाना", "Every limb turning loose", "Classic Idiom", "सफ़र इतना लंबा था कि अंग-अंग ढीला पड़ गया।"),
                    IdiomExpression("थक कर चकनाचूर होना", "Crushed to pieces by exhaustion", "Emphatic", "शाम तक पूरा शहर घूमकर मैं थककर चकनाचूर हो गया।"),
                )
                else -> listOf(
                    IdiomExpression("Running on fumes", "Operating with zero energy left", "Everyday", "After back-to-back meetings, I'm running on fumes today."),
                    IdiomExpression("Dead on my feet", "So tired you can barely stand", "Expressive", "I walked all afternoon and now I'm dead on my feet."),
                    IdiomExpression("Burnt to a crisp", "Completely drained by effort", "Witty", "Finish the report tomorrow — I'm burnt to a crisp."),
                    IdiomExpression("Out of gas", "No stamina remaining", "Casual", "Let's call it a night; I'm totally out of gas."),
                )
            }
            lower.contains("difficult") || lower.contains("hard") || lower.contains("mushkil") -> when (code) {
                "hi" -> listOf(
                    IdiomExpression("लोहे के चने चबाना", "To chew iron chickpeas", "Classic Proverb", "यह परीक्षा पास करना लोहे के चने चबाने जैसा है।"),
                    IdiomExpression("टेढ़ी खीर होना", "To be crooked sweet pudding", "Everyday Idiom", "उसे मनाना सच में टेढ़ी खीर है।"),
                    IdiomExpression("नाकों चने चबवाना", "To make someone chew grains through the nose", "Emphatic", "इस सवाल ने सबको नाकों चने चबवा दिए।"),
                    IdiomExpression("दाँतों तले पसीना आना", "Sweating beneath one's teeth", "Vivid", "यह प्रोजेक्ट पूरा करने में दाँतों तले पसीना आ गया।"),
                )
                else -> listOf(
                    IdiomExpression("A tough nut to crack", "A hard problem to solve", "Classic", "This dialect nuance is a tough nut to crack."),
                    IdiomExpression("An uphill battle", "A struggle requiring relentless effort", "Expressive", "Learning tones from scratch feels like an uphill battle."),
                    IdiomExpression("No walk in the park", "Far from easy or effortless", "Conversational", "Running a team during launch week is no walk in the park."),
                    IdiomExpression("Easier said than done", "Simple to talk about, hard to achieve", "Proverbial", "Staying calm in traffic is easier said than done."),
                )
            }
            lower.contains("worry") || lower.contains("fine") || lower.contains("chinta") || lower.contains("tension") -> when (code) {
                "hi" -> listOf(
                    IdiomExpression("घबराने की कोई बात नहीं", "Nothing to lose sleep over", "Warm", "धीरज रखो, सब ठीक हो जाएगा — घबराने की कोई बात नहीं।"),
                    IdiomExpression("रात गई, बात गई", "The night passed, so did the worry", "Proverb", "जो हुआ उसे छोड़ो, रात गई बात गई।"),
                    IdiomExpression("दिल छोटा मत करो", "Don't let your heart shrink", "Comforting", "दिल छोटा मत करो, अगली बार बेहतर होगा।"),
                    IdiomExpression("हर काली रात के बाद सवेरा होता है", "After every dark night comes dawn", "Poetic", "भरोसा रखो, हर काली रात के बाद सवेरा ज़रूर आता है।"),
                )
                else -> listOf(
                    IdiomExpression("Don't sweat the small stuff", "Stop stressing over minor details", "Casual", "Take a breath — don't sweat the small stuff."),
                    IdiomExpression("Every cloud has a silver lining", "Good emerges from hard moments", "Classic Proverb", "Things look messy now, but every cloud has a silver lining."),
                    IdiomExpression("It'll all come out in the wash", "Problems resolve themselves in time", "Folksy", "Stop pacing — it'll all come out in the wash."),
                    IdiomExpression("Keep your chin up", "Stay hopeful despite setbacks", "Warm", "Keep your chin up; tomorrow is a fresh page."),
                )
            }
            lower.contains("rain") || lower.contains("baarish") -> when (code) {
                "hi" -> listOf(
                    IdiomExpression("मूसलाधार बारिश होना", "Rain falling like thick pestles", "Classic", "बाहर तो मूसलाधार बारिश हो रही है।"),
                    IdiomExpression("आसमान फट पड़ना", "As if the sky burst open", "Dramatic", "शाम को लगा जैसे पूरा आसमान फट पड़ा हो।"),
                    IdiomExpression("झमाझम बरसना", "Raining rhythmically and generously", "Poetic", "सावन आते ही बादल झमाझम बरस पड़े।"),
                )
                else -> listOf(
                    IdiomExpression("Raining cats and dogs", "Pouring relentlessly", "Classic", "Grab an umbrella — it's raining cats and dogs outside."),
                    IdiomExpression("The heavens opened up", "Sudden dramatic downpour", "Storytelling", "Right as we stepped out, the heavens opened up."),
                    IdiomExpression("Coming down in buckets", "Extremely heavy rain", "Everyday", "Wait inside for ten minutes; it's coming down in buckets."),
                )
            }
            else -> buildGenericIdioms(input, langName, dialectName)
        }

        val alternatives = tones.mapIndexed { idx, (tone, note) ->
            AlternativeTranslation(
                rank = idx + 1,
                text = if (idx < expressions.size) {
                    expressions[idx].idiom
                } else {
                    "[${request.intensity.label} · $tone sample] Idiomatic variation #${idx + 1} for \"$input\""
                },
                tone = tone,
                nuanceNote = if (idx < expressions.size) {
                    expressions[idx].literalMeaning
                } else {
                    "$note ($dialectName sample)"
                },
            )
        }

        return IdiomConversionResult(
            originalSentence = input,
            targetLanguage = request.targetLanguage,
            targetDialect = request.targetDialect,
            intensity = request.intensity,
            expressions = expressions,
            alternatives = alternatives,
            isSamplePreview = true,
        )
    }

    private fun buildGenericIdioms(
        input: String,
        langName: String,
        dialectName: String,
    ): List<IdiomExpression> = listOf(
        IdiomExpression(
            idiom = "[Sample Idiom · $dialectName] \"Hit the nail on the head\" style",
            literalMeaning = "Captures the exact core meaning of \"$input\" using a direct cultural metaphor",
            vibe = "Everyday Idiom",
            usageExample = "Connect Firebase AI Logic for authentic $langName ($dialectName) idioms.",
        ),
        IdiomExpression(
            idiom = "[Sample Proverb · $langName] Traditional wisdom framing",
            literalMeaning = "Rewrites \"$input\" as a memorable regional saying",
            vibe = "Proverbial",
            usageExample = "Sample preview output — live Gemini generation requires Firebase.",
        ),
        IdiomExpression(
            idiom = "[Sample Poetic · $dialectName] Vivid imagery metaphor",
            literalMeaning = "Elevates the plain sentence into expressive, literary speech",
            vibe = "Poetic",
            usageExample = "Ideal for speeches, stories, and memorable captions.",
        ),
    )

    private data class CuratedPack(
        val primary: String,
        val phonetic: String,
        val alternatives: List<AlternativeTranslation>,
        val idioms: List<IdiomExpression>,
    )

    private fun lookupCuratedSample(
        input: String,
        targetCode: String,
        mode: TranslationMode,
    ): CuratedPack? {
        val norm = input.lowercase().trimEnd('.', '!', '?')
        if (targetCode == "hi" && (norm == "i am very tired today" || norm == "i'm very tired today")) {
            val stdAlts = listOf(
                AlternativeTranslation(1, "आज मैं बहुत थक गया हूँ।", "Standard Male", "Natural everyday Hindi"),
                AlternativeTranslation(2, "आज मैं बहुत थक गई हूँ।", "Standard Female", "Natural everyday Hindi"),
                AlternativeTranslation(3, "आज तो ग़ज़ब की थकान हो गई है।", "Conversational", "Warm, spoken emphasis"),
                AlternativeTranslation(4, "आज मैं बेहद थका हुआ महसूस कर रहा हूँ।", "Formal", "Measured & polite"),
                AlternativeTranslation(5, "आज तो शरीर जवाब दे रहा है।", "Expressive", "Idiomatic everyday speech"),
                AlternativeTranslation(6, "आज काम से एकदम पस्त हो गया हूँ।", "Colloquial", "Casual Delhi/UP tone"),
                AlternativeTranslation(7, "आज मेरी बैटरी पूरी तरह डाउन है।", "Modern Hinglish", "Urban casual speech"),
                AlternativeTranslation(8, "आज बहुत थकावट लग रही है यार।", "Friendly", "Relaxed chat with friends"),
                AlternativeTranslation(9, "आज तो चूर-चूर हो गया हूँ।", "Idiom Mode", "Vivid metaphor for fatigue"),
                AlternativeTranslation(10, "आज दिन भर की मेहनत ने निचोड़ दिया।", "Storytelling", "Rich narrative tone"),
            )
            val idioms = listOf(
                IdiomExpression("चूर-चूर हो जाना", "Completely shattered by fatigue", "Classic Idiom", "आज काम करते-करते मैं चूर-चूर हो गया।"),
                IdiomExpression("दम निकल जाना", "Breath leaving the body", "Colloquial", "इतनी मेहनत में तो दम निकल गया।"),
                IdiomExpression("अंग-अंग ढीला पड़ना", "Every limb turning loose", "Expressive", "शाम तक अंग-अंग ढीला पड़ गया।"),
            )
            return CuratedPack(
                primary = if (mode == TranslationMode.IDIOM) "आज तो मैं पूरी तरह चूर-चूर हो गया हूँ।" else "आज मैं बहुत थक गया हूँ।",
                phonetic = if (mode == TranslationMode.IDIOM) "Aaj to main poori tarah choor-choor ho gaya hoon." else "Aaj main bahut thak gaya hoon.",
                alternatives = stdAlts,
                idioms = idioms,
            )
        }
        if (targetCode == "es" && (norm == "i am very tired today" || norm == "i'm very tired today")) {
            val stdAlts = listOf(
                AlternativeTranslation(1, "Hoy estoy muy cansado.", "Standard", "Clear everyday Spanish"),
                AlternativeTranslation(2, "Hoy estoy agotado.", "Emphatic", "Stronger exhaustion"),
                AlternativeTranslation(3, "Hoy estoy reventado.", "Spain Colloquial", "Castilian informal"),
                AlternativeTranslation(4, "Hoy ando bien cansado.", "Mexican", "Warm Mexican phrasing"),
                AlternativeTranslation(5, "Hoy estoy hecho polvo.", "Idiom Mode", "Literally 'turned to dust'"),
                AlternativeTranslation(6, "No doy más hoy.", "Rioplatense", "Argentina/Uruguay natural"),
                AlternativeTranslation(7, "Hoy me siento sumamente fatigado.", "Formal", "Literary / polite"),
                AlternativeTranslation(8, "Hoy no me tengo en pie.", "Expressive", "Can't stay on my feet"),
                AlternativeTranslation(9, "Estoy molido hoy.", "Conversational", "Literally 'ground down'"),
                AlternativeTranslation(10, "Hoy ya no me queda energía.", "Friendly", "Simple & relatable"),
            )
            val idioms = listOf(
                IdiomExpression("Estar hecho polvo", "To be made of dust", "Spain Classic", "Después del viaje estoy hecho polvo."),
                IdiomExpression("No poder con su alma", "Unable to carry one's soul", "Literary", "Hoy no puedo ni con mi alma."),
                IdiomExpression("Estar muerto en vida", "Half-alive from tiredness", "Dramatic", "Tras doce horas de turno estoy muerto."),
            )
            return CuratedPack(
                primary = if (mode == TranslationMode.IDIOM) "Hoy estoy hecho polvo." else "Hoy estoy muy cansado.",
                phonetic = if (mode == TranslationMode.IDIOM) "Oy es-toy EH-cho POL-vo." else "Oy es-toy mwee kan-SAH-do.",
                alternatives = stdAlts,
                idioms = idioms,
            )
        }
        return null
    }
}
