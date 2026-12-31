package com.cognitiveprep.app.data

import com.cognitiveprep.app.model.Concept

data class GlossaryEntry(
  val word: String,
  val meaningEn: String,
  val meaningHi: String,
  val wordHi: String = word,
) {
  fun displayWord(isHindi: Boolean): String = if (isHindi) wordHi else word
}

data class ConceptBridge(
  val ncertRef: String,
  val connectTodayEn: String,
  val connectTodayHi: String,
  val glossary: List<GlossaryEntry> = emptyList(),
  val ncertRefHi: String = ncertRef,
) {
  fun displayRef(isHindi: Boolean): String = if (isHindi) {
    ncertRefHi
      .replace("NCERT Class", "NCERT कक्षा")
      .replace("Ch.", "अध्याय")
  } else {
    ncertRef
  }
}

/**
 * Curated NCERT Class 6–12 curriculum bridge, real-world "Connect to Today" links,
 * and tap-to-explain beginner glossary for CognitivePrep concepts.
 */
object ConceptExtras {
  private val bridges = mapOf(
    "pol-001" to ConceptBridge(
      "NCERT Class 9 • Democratic Politics I, Ch. 1",
      "Free press, opposition voices & EVM audits keep India's 970M+ voter elections credible.",
      "स्वतंत्र मीडिया, मजबूत विपक्ष और पारदर्शी चुनाव भारत के लोकतंत्र को जीवंत रखते हैं।",
      listOf(
        GlossaryEntry("Accountable", "Leaders must answer to voters and face election consequences.", "नेता अपने काम के लिए जनता के प्रति जवाबदेह होते हैं।", "जवाबदेह"),
        GlossaryEntry("Elections", "Formal vote where citizens pick who governs.", "वह प्रक्रिया जिसमें नागरिक वोट देकर अपने नेता चुनते हैं।", "चुनाव"),
      ),
    ),
    "pol-002" to ConceptBridge(
      "NCERT Class 11 • Indian Constitution at Work, Ch. 1",
      "Whenever a new law faces Supreme Court scrutiny, it's tested against the Constitution.",
      "जब भी किसी नए कानून की जांच सुप्रीम कोर्ट करता है, तो कसौटी संविधान होता है।",
      listOf(
        GlossaryEntry("Supreme Law", "Highest rulebook that overrides every ordinary law.", "सबसे बड़ा कानून जिसके आगे कोई साधारण कानून नहीं टिकता।", "सर्वोच्च कानून"),
      ),
    ),
    "pol-003" to ConceptBridge(
      "NCERT Class 8 • Social & Political Life III, Ch. 3",
      "Union Budget debates and Question Hour show Parliament keeping ministers in check.",
      "बजट चर्चा और प्रश्नकाल दिखाते हैं कि संसद मंत्रियों से जवाब कैसे लेती है।",
    ),
    "pol-004" to ConceptBridge(
      "NCERT Class 11 • Indian Constitution at Work, Ch. 2",
      "Right to Equality and Privacy (Article 21) shape everyday digital and workplace rights.",
      "समानता और निजता का अधिकार (अनुच्छेद 21) आज के डिजिटल जीवन की रक्षा करते हैं।",
    ),
    "pol-005" to ConceptBridge(
      "NCERT Class 10 • Democratic Politics II, Ch. 2",
      "GST Council meetings show India's Centre and States negotiating tax decisions together.",
      "जीएसटी काउंसिल बैठकें दिखाती हैं कि केंद्र और राज्य मिलकर फैसले कैसे लेते हैं।",
    ),
    "pol-006" to ConceptBridge(
      "NCERT Class 8 • Social & Political Life III, Ch. 1",
      "Courts overturning executive orders keeps power balanced across the three branches.",
      "अदालतें जब सरकारी आदेशों की जांच करती हैं, तो शक्तियों का संतुलन बना रहता है।",
    ),
    "pol-007" to ConceptBridge(
      "NCERT Class 8 • Social & Political Life III, Ch. 2",
      "Equal respect for all faiths allows India's diverse festivals and laws to coexist.",
      "सभी धर्मों के प्रति समान सम्मान भारत की विविधता को एक साथ जोड़कर रखता है।",
    ),
    "pol-008" to ConceptBridge(
      "NCERT Class 11 • Indian Constitution at Work, Ch. 6",
      "Public Interest Litigations (PILs) let citizens trigger judicial review of unfair rules.",
      "जनहित याचिका (PIL) के ज़रिए आम नागरिक भी अनुचित नियमों को कोर्ट में चुनौती दे सकते हैं।",
    ),
    "geo-001" to ConceptBridge(
      "NCERT Class 6 • The Earth Our Habitat, Ch. 2",
      "Global satellite launch pads sit near the Equator for an extra rotational speed boost.",
      "रॉकेट लॉन्चिंग सेंटर भूमध्य रेखा के पास बनाने से धरती के घूर्णन की अतिरिक्त गति मिलती है।",
      listOf(
        GlossaryEntry("Hemisphere", "Exactly half of Earth split by an imaginary line.", "काल्पनिक रेखा से बंटा पृथ्वी का आधा हिस्सा।", "गोलार्ध"),
      ),
    ),
    "geo-002" to ConceptBridge(
      "NCERT Class 6 • The Earth Our Habitat, Ch. 2",
      "Google Maps GPS pins your exact delivery location using latitude & longitude digits.",
      "Google Maps अक्षांश-देशांतर के नंबरों से आपका सटीक लोकेशन पिन ढूंढता है।",
    ),
    "geo-003" to ConceptBridge(
      "NCERT Class 9 • Contemporary India I, Ch. 4",
      "June–Sept monsoon rainfall directly shapes India's kharif crops, dams & food prices.",
      "जून-सितंबर की मानसून बारिश भारत की फसलों, बांधों और महंगाई को सीधे प्रभावित करती है।",
    ),
    "geo-004" to ConceptBridge(
      "NCERT Class 9 • Contemporary India I, Ch. 4",
      "Today's heatwave alert is weather; rising 30-year average summers is climate change.",
      "आज की लू 'मौसम' है, लेकिन 30 साल का बढ़ता औसत तापमान 'जलवायु परिवर्तन' है।",
    ),
    "geo-011" to ConceptBridge(
      "NCERT Class 11 • Fundamentals of Physical Geography, Ch. 10",
      "El Niño years often bring drier Indian summers and higher dal/rice prices.",
      "एल नीनो के वर्षों में भारत में मानसून कमजोर हो सकता है जिससे अनाज महंगा होता है।",
    ),
    "soc-001" to ConceptBridge(
      "NCERT Class 11 • Introducing Sociology, Ch. 1",
      "Remote work and UPI payments show how modern technology reshapes daily society.",
      "वर्क-फ्रॉम-होम और UPI दिखाते हैं कि तकनीक हमारे समाज के रिश्तों को कैसे बदल रही है।",
    ),
    "soc-002" to ConceptBridge(
      "NCERT Class 11 • Understanding Society, Ch. 2",
      "Short reels and online etiquette now act as a powerful new socialization force for teens.",
      "रील्स और सोशल मीडिया आज युवाओं के लिए समाजीकरण का एक नया बड़ा माध्यम बन गए हैं।",
    ),
    "soc-003" to ConceptBridge(
      "NCERT Class 11 • Introducing Sociology, Ch. 4",
      "Regional cuisines, dialects, and festivals blend into India's vibrant shared culture.",
      "क्षेत्रीय खान-पान, बोलियाँ और त्योहार मिलकर भारत की समृद्ध संस्कृति बनाते हैं।",
    ),
    "soc-004" to ConceptBridge(
      "NCERT Class 11 • Introducing Sociology, Ch. 2",
      "Putting phones on silent in cinemas or giving seats to elders are everyday norms.",
      "सिनेमा हॉल में फोन साइलेंट करना और बुज़ुर्गों को सीट देना रोज़मर्रा के सामाजिक नियम हैं।",
    ),
  )

  fun forConcept(concept: Concept): ConceptBridge {
    bridges[concept.id]?.let { return it }
    val sourceText = concept.sourceName.ifBlank { "PIB • DD News • RBI Official" }
    val examTag = concept.examEnum?.shortTag ?: "CA"
    val fallbackNcert = when (concept.subjectEnum.key) {
      "news" -> buildString {
        if (concept.dateLabel.isNotBlank()) append("📅 ${concept.dateLabel} • ")
        append("Verified Source: $sourceText")
      }
      "ca", "current_affairs" -> buildString {
        if (concept.dateLabel.isNotBlank()) append("📅 ${concept.dateLabel} • ")
        append("$examTag PYQ Focus • Source: $sourceText")
      }
      else -> "NCERT Foundation • Static Link"
    }
    val fallbackNcertHi = when (concept.subjectEnum.key) {
      "news" -> buildString {
        if (concept.dateLabel.isNotBlank()) append("📅 ${concept.dateLabel} • ")
        append("सत्यापित स्रोत: $sourceText")
      }
      "ca", "current_affairs" -> buildString {
        if (concept.dateLabel.isNotBlank()) append("📅 ${concept.dateLabel} • ")
        append("$examTag PYQ पैटर्न • स्रोत: $sourceText")
      }
      else -> "NCERT आधार • स्टैटिक लिंक"
    }
    return ConceptBridge(
      ncertRef = fallbackNcert,
      ncertRefHi = fallbackNcertHi,
      connectTodayEn = "Notice how '${concept.termEn}' quietly shapes news headlines and everyday life around you.",
      connectTodayHi = "ध्यान दें कि '${concept.termHi}' रोज़मर्रा की खबरों और हमारे जीवन को कैसे प्रभावित करता है।",
      glossary = listOf(
        GlossaryEntry(concept.termEn, concept.takeawayEn, concept.takeawayHi, concept.termHi),
      ),
    )
  }
}
