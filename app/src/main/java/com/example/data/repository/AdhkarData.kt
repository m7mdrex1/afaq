package com.example.data.repository

import com.example.data.model.DuaItem

/**
 * أذكار الصباح والمساء والنوم وأدبار الصلوات — مقتصرة على ما صحّ أو حَسُن عند أهل الحديث.
 * كل ذكر معه مصدره: الكتاب، ورقم الحديث، ودرجته إن كان خارج الصحيحين.
 * ما اختُلف في ثبوته اختلافاً قوياً (مثل «اللهم عافني في بدني»، «حسبي الله… سبع مرات»،
 * «اللهم إني أصبحت أشهدك…») تُرك عمداً.
 * الترقيم: البخاري ومسلم بترقيم فتح الباري ومحمد فؤاد عبد الباقي؛ السنن بترقيم الطبعات المشهورة.
 */
object AdhkarData {

  // ---- نصوص قرآنية مشتركة ----
  private const val AYAT_AL_KURSI =
    "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ"

  private const val MUAWWIDHAT =
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ: قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ\n\n" +
      "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ: قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ\n\n" +
      "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ: قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ"

  private const val BAQARAH_END =
    "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۝ " +
      "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ"

  private const val KAFIRUN =
    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ: قُلْ يَا أَيُّهَا الْكَافِرُونَ ۝ لَا أَعْبُدُ مَا تَعْبُدُونَ ۝ وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ ۝ وَلَا أَنَا عَابِدٌ مَّا عَبَدتُّمْ ۝ وَلَا أَنتُمْ عَابِدُونَ مَا أَعْبُدُ ۝ لَكُمْ دِينُكُمْ وَلِيَ دِينِ"

  private const val SAYYID_ISTIGHFAR =
    "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ"

  private const val AFW_AFIYAH =
    "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ وَمِنْ خَلْفِي، وَعَنْ يَمِينِي وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي"

  private const val ALIM_AL_GHAYB =
    "اللَّهُمَّ عَالِمَ الْغَيْبِ وَالشَّهَادَةِ، فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ، رَبَّ كُلِّ شَيْءٍ وَمَلِيكَهُ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَعُوذُ بِكَ مِنْ شَرِّ نَفْسِي، وَمِنْ شَرِّ الشَّيْطَانِ وَشِرْكِهِ، وَأَنْ أَقْتَرِفَ عَلَى نَفْسِي سُوءًا أَوْ أَجُرَّهُ إِلَى مُسْلِمٍ"

  private const val BISMILLAH_LA_YADURR =
    "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ، وَهُوَ السَّمِيعُ الْعَلِيمُ"

  private const val YA_HAYY =
    "يَا حَيُّ يَا قَيُّومُ، بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ"

  private const val REF_KURSI = "أخرجه النسائي في السنن الكبرى (٩٨٤٨) من حديث أُبيّ بن كعب، والحاكم في المستدرك؛ وصححه الألباني في صحيح الترغيب والترهيب (٦٦٢)."
  private const val REF_MUAWWIDHAT_MORNING = "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٨٢)، والترمذي في جامعه، كتاب الدعوات (٣٥٧٥) وقال: حسن صحيح غريب؛ من حديث عبد الله بن خُبيب، وحسّنه الألباني."
  private const val REF_AFW = "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٧٤)، وابن ماجه في سننه، كتاب الدعاء (٣٨٧١)، من حديث ابن عمر؛ وصححه الألباني."
  private const val REF_GHAYB = "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٦٧)، والترمذي في جامعه، كتاب الدعوات (٣٣٩٢) وقال: حسن صحيح؛ من حديث أبي هريرة؛ وصححه الألباني."
  private const val REF_BISMILLAH = "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٨٨)، والترمذي في جامعه، كتاب الدعوات (٣٣٨٨) وقال: حسن صحيح غريب؛ من حديث عثمان بن عفان."
  private const val REF_YA_HAYY = "أخرجه النسائي في السنن الكبرى (١٠٤٠٥) من حديث أنس بن مالك، والحاكم في المستدرك وصححه؛ وحسّنه الألباني في صحيح الترغيب والترهيب (٦٦١)."
  private const val REF_FITRAH = "أخرجه أحمد في المسند (١٥٣٦٠) من حديث عبد الرحمن بن أبزى؛ وصححه الألباني في صحيح الجامع (٤٦٧٤)."
  private const val REF_RADITU = "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٧٢)، والترمذي في جامعه، كتاب الدعوات (٣٣٨٩)؛ وفي إسناده كلام، وحسّنه ابن باز وجماعة. (وأصل الذكر في صحيح مسلم (٣٨٦) عند سماع الأذان)."

  private fun d(id: String, cat: String, title: String, ar: String, tr: String, en: String, ref: String, n: Int = 1) =
    DuaItem(id = id, category = cat, title = title, arabic = ar, transliteration = tr, translation = en, reference = ref, repeatCount = n)

  // ================================= أذكار الصباح =================================
  val morning = listOf(
    d("morning_kursi", "morning", "Ayat al-Kursi", AYAT_AL_KURSI,
      "Allahu la ilaha illa Huwal-Hayyul-Qayyum...", "Whoever recites it in the morning is protected until evening (Al-Baqarah 2:255).", REF_KURSI),
    d("morning_quls", "morning", "Al-Ikhlas, Al-Falaq, An-Nas", MUAWWIDHAT,
      "Qul Huwallahu Ahad... Qul a'udhu bi-Rabbil-falaq... Qul a'udhu bi-Rabbin-nas...",
      "Recite each three times morning and evening — they suffice you against everything.", REF_MUAWWIDHAT_MORNING, 3),
    d("morning_1", "morning", "Morning Gratitude & Tawhid",
      "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
      "Asbahna wa asbahal-mulku lillah...", "We have entered the morning and the dominion belongs to Allah...",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، باب التعوذ من شر ما عمل، رقم (٢٧٢٣) من حديث ابن مسعود."),
    d("morning_bika", "morning", "By You we enter the morning",
      "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
      "Allahumma bika asbahna, wa bika amsayna, wa bika nahya, wa bika namutu, wa ilaykan-nushur.",
      "O Allah, by You we enter the morning and the evening, by You we live and die, and to You is the resurrection.",
      "أخرجه الترمذي في جامعه، كتاب الدعوات (٣٣٩١) وقال: حسن؛ وأبو داود في سننه، كتاب الأدب (٥٠٦٨)؛ من حديث أبي هريرة؛ وصححه الألباني."),
    d("morning_2", "morning", "Sayyid al-Istighfar", SAYYID_ISTIGHFAR,
      "Allahumma anta Rabbi la ilaha illa ant...", "Whoever says it with certainty in the morning and dies that day enters Paradise.",
      "أخرجه البخاري في صحيحه، كتاب الدعوات، باب أفضل الاستغفار، رقم (٦٣٠٦) من حديث شداد بن أوس."),
    d("morning_afw", "morning", "Pardon and well-being", AFW_AFIYAH,
      "Allahumma inni as'alukal-'afwa wal-'afiyah...", "O Allah, I ask You for pardon and well-being in this world and the Hereafter...", REF_AFW),
    d("morning_ghayb", "morning", "Knower of the unseen", ALIM_AL_GHAYB,
      "Allahumma 'Alimal-ghaybi wash-shahadah...", "O Allah, Knower of the unseen and the seen... protect me from the evil of my soul and of Shaytan.", REF_GHAYB),
    d("morning_4", "morning", "In the Name of Allah — protection", BISMILLAH_LA_YADURR,
      "Bismillahil-ladhi la yadurru ma'as-mihi shay'un...", "Whoever says it three times, nothing will harm him.", REF_BISMILLAH, 3),
    d("morning_3", "morning", "Pleased with Allah as Lord",
      "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
      "Raditu billahi Rabba, wa bil-Islami dina, wa bi-Muhammadin Nabiyya.",
      "I am pleased with Allah as Lord, Islam as religion and Muhammad ﷺ as Prophet.", REF_RADITU, 3),
    d("morning_hayy", "morning", "O Ever-Living, O Sustainer", YA_HAYY,
      "Ya Hayyu ya Qayyum, bi-rahmatika astaghith...", "O Ever-Living, O Sustainer, by Your mercy I seek help; rectify all my affairs.", REF_YA_HAYY),
    d("morning_7", "morning", "Fitrah of Islam",
      "أَصْبَحْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ",
      "Asbahna 'ala fitratil-Islam...", "We have entered the morning upon the natural religion of Islam...", REF_FITRAH),
    d("morning_5", "morning", "Glory by the number of His creation",
      "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
      "SubhanAllahi wa bihamdihi 'adada khalqihi...", "Glory and praise be to Allah, by the number of His creation...",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧٢٦) من حديث جويرية أم المؤمنين.", 3),
    d("morning_subhan100", "morning", "SubhanAllahi wa bihamdihi ×100",
      "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
      "SubhanAllahi wa bihamdihi.", "None comes on the Day of Resurrection with better, except one who said the same or more.",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، باب فضل التهليل والتسبيح، رقم (٢٦٩٢) من حديث أبي هريرة.", 100),
    d("morning_tahlil", "morning", "Tahlil ×100",
      "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
      "La ilaha illallahu wahdahu la sharika lah...", "Equal to freeing ten slaves, 100 good deeds recorded, 100 sins erased, protection from Shaytan that day.",
      "متفق عليه: أخرجه البخاري في صحيحه، كتاب بدء الخلق (٣٢٩٣) وكتاب الدعوات (٦٤٠٣)؛ ومسلم في صحيحه، كتاب الذكر والدعاء (٢٦٩١)؛ من حديث أبي هريرة.", 100),
    d("morning_istighfar", "morning", "Seeking forgiveness ×100",
      "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
      "Astaghfirullaha wa atubu ilayh.", "The Prophet ﷺ sought forgiveness a hundred times a day.",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧٠٢) من حديث الأغر المزني؛ وعند البخاري (٦٣٠٧) «أكثر من سبعين مرة».", 100),
  )

  // ================================= أذكار المساء =================================
  val evening = listOf(
    d("evening_kursi", "evening", "Ayat al-Kursi", AYAT_AL_KURSI,
      "Allahu la ilaha illa Huwal-Hayyul-Qayyum...", "Whoever recites it in the evening is protected until morning.", REF_KURSI),
    d("evening_quls", "evening", "Al-Ikhlas, Al-Falaq, An-Nas", MUAWWIDHAT,
      "Qul Huwallahu Ahad... Qul a'udhu bi-Rabbil-falaq... Qul a'udhu bi-Rabbin-nas...",
      "Recite each three times — they suffice you against everything.", REF_MUAWWIDHAT_MORNING, 3),
    d("evening_1", "evening", "Evening Gratitude & Dominion",
      "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
      "Amsayna wa amsal-mulku lillah...", "We have entered the evening and the dominion belongs to Allah...",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧٢٣) من حديث ابن مسعود."),
    d("evening_bika", "evening", "By You we enter the evening",
      "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
      "Allahumma bika amsayna, wa bika asbahna, wa bika nahya, wa bika namutu, wa ilaykal-masir.",
      "O Allah, by You we enter the evening and the morning, by You we live and die, and to You is the return.",
      "أخرجه الترمذي في جامعه، كتاب الدعوات (٣٣٩١) وقال: حسن؛ وأبو داود في سننه، كتاب الأدب (٥٠٦٨)؛ وصححه الألباني."),
    d("evening_5", "evening", "Sayyid al-Istighfar", SAYYID_ISTIGHFAR,
      "Allahumma anta Rabbi la ilaha illa ant...", "Whoever says it with certainty in the evening and dies that night enters Paradise.",
      "أخرجه البخاري في صحيحه، كتاب الدعوات، باب أفضل الاستغفار، رقم (٦٣٠٦) من حديث شداد بن أوس."),
    d("evening_afw", "evening", "Pardon and well-being", AFW_AFIYAH,
      "Allahumma inni as'alukal-'afwa wal-'afiyah...", "O Allah, I ask You for pardon and well-being...", REF_AFW),
    d("evening_ghayb", "evening", "Knower of the unseen", ALIM_AL_GHAYB,
      "Allahumma 'Alimal-ghaybi wash-shahadah...", "O Allah, Knower of the unseen and the seen...", REF_GHAYB),
    d("evening_bismillah", "evening", "In the Name of Allah — protection", BISMILLAH_LA_YADURR,
      "Bismillahil-ladhi la yadurru ma'as-mihi shay'un...", "Whoever says it three times in the evening, no sudden affliction strikes him till morning.", REF_BISMILLAH, 3),
    d("evening_2", "evening", "Refuge in Allah's perfect words",
      "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
      "A'udhu bi-kalimatillahit-tammati min sharri ma khalaq.", "I seek refuge in the perfect words of Allah from the evil of what He created.",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧٠٩) من حديث أبي هريرة: «أما لو قلتَ حين أمسيتَ… لم تضرّك».", 3),
    d("evening_raditu", "evening", "Pleased with Allah as Lord",
      "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا",
      "Raditu billahi Rabba...", "I am pleased with Allah as Lord, Islam as religion and Muhammad ﷺ as Prophet.", REF_RADITU, 3),
    d("evening_hayy", "evening", "O Ever-Living, O Sustainer", YA_HAYY,
      "Ya Hayyu ya Qayyum...", "O Ever-Living, O Sustainer, by Your mercy I seek help...", REF_YA_HAYY),
    d("evening_3", "evening", "Fitrah of Islam",
      "أَمْسَيْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ",
      "Amsayna 'ala fitratil-Islam...", "We have entered the evening upon the natural religion of Islam...", REF_FITRAH),
    d("evening_subhan100", "evening", "SubhanAllahi wa bihamdihi ×100",
      "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
      "SubhanAllahi wa bihamdihi.", "Whoever says it 100 times morning and evening — none brings better on the Day of Resurrection.",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٦٩٢) من حديث أبي هريرة.", 100),
  )

  // ================================= أذكار النوم =================================
  val sleep = listOf(
    d("sleep_wudu", "sleep", "Sleep in a state of wudu, on the right side",
      "إِذَا أَتَيْتَ مَضْجَعَكَ فَتَوَضَّأْ وُضُوءَكَ لِلصَّلَاةِ، ثُمَّ اضْطَجِعْ عَلَى شِقِّكَ الْأَيْمَنِ",
      "Idha atayta madja'aka fatawadda' wudu'aka lis-salah...", "When you go to bed, perform wudu as for prayer, then lie on your right side.",
      "متفق عليه: البخاري في صحيحه، كتاب الوضوء (٢٤٧)؛ ومسلم في صحيحه، كتاب الذكر والدعاء (٢٧١٠)؛ من حديث البراء بن عازب."),
    d("sleep_muawwidhat", "sleep", "Blow into palms: Ikhlas, Falaq, Nas ×3", MUAWWIDHAT,
      "Join the palms, blow into them, recite the three surahs, wipe over the body — three times.",
      "The Prophet ﷺ joined his palms, blew into them, recited these three surahs, then wiped as much of his body as he could, starting with his head and face — three times.",
      "أخرجه البخاري في صحيحه، كتاب فضائل القرآن، باب فضل المعوذات، رقم (٥٠١٧) من حديث عائشة.", 3),
    d("sleep_4", "sleep", "Ayat al-Kursi before sleeping", AYAT_AL_KURSI,
      "Allahu la ilaha illa Huwal-Hayyul-Qayyum...", "A guardian from Allah stays with you and no devil comes near you until morning.",
      "أخرجه البخاري في صحيحه، كتاب الوكالة (٢٣١١) معلّقاً مجزوماً به، وموصولاً في كتاب بدء الخلق (٣٢٧٥) وفضائل القرآن (٥٠١٠)؛ من حديث أبي هريرة."),
    d("sleep_baqarah", "sleep", "Last two verses of Al-Baqarah", BAQARAH_END,
      "Amanar-Rasulu bima unzila ilayhi min Rabbih...", "Whoever recites the last two verses of Surah Al-Baqarah at night, they will suffice him.",
      "متفق عليه: البخاري في صحيحه، كتاب فضائل القرآن (٥٠٠٩)؛ ومسلم في صحيحه، كتاب صلاة المسافرين (٨٠٧)؛ من حديث أبي مسعود البدري."),
    d("sleep_kafirun", "sleep", "Surah Al-Kafirun", KAFIRUN,
      "Qul ya ayyuhal-kafirun...", "Recite it then sleep upon its end — it is a declaration of freedom from shirk.",
      "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٥٥)، والترمذي في جامعه، كتاب الدعوات (٣٤٠٣)؛ من حديث نوفل الأشجعي؛ وحسّنه الألباني."),
    d("sleep_1", "sleep", "In Your Name, my Lord, I lay down my side",
      "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، إِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ",
      "Bismika Rabbi wada'tu janbi wa bika arfa'uh...", "In Your Name my Lord, I lay down my side and by You I raise it...",
      "متفق عليه: البخاري في صحيحه، كتاب الدعوات (٦٣٢٠)؛ ومسلم في صحيحه، كتاب الذكر والدعاء (٢٧١٤)؛ من حديث أبي هريرة."),
    d("sleep_khalaqta", "sleep", "You created my soul",
      "اللَّهُمَّ إِنَّكَ خَلَقْتَ نَفْسِي وَأَنْتَ تَوَفَّاهَا، لَكَ مَمَاتُهَا وَمَحْيَاهَا، إِنْ أَحْيَيْتَهَا فَاحْفَظْهَا، وَإِنْ أَمَتَّهَا فَاغْفِرْ لَهَا، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ",
      "Allahumma innaka khalaqta nafsi wa anta tawaffaha...", "O Allah, You created my soul and You take it; its death and life are Yours...",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧١٢) من حديث ابن عمر."),
    d("sleep_3", "sleep", "Protect me from Your punishment",
      "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
      "Allahumma qini 'adhabaka yawma tab'athu 'ibadak.", "O Allah, protect me from Your punishment on the Day You resurrect Your servants.",
      "أخرجه أبو داود في سننه، كتاب الأدب (٥٠٤٥) من حديث حفصة وفيه «ثلاث مرار»، والترمذي في جامعه، كتاب الدعوات (٣٣٩٨) وقال: حسن صحيح؛ وصححه الألباني.", 3),
    d("sleep_2", "sleep", "In Your Name I die and live",
      "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
      "Bismika Allahumma amutu wa ahya.", "In Your Name, O Allah, I die and I live.",
      "أخرجه البخاري في صحيحه، كتاب الدعوات، رقم (٦٣٢٤) من حديث حذيفة؛ ونحوه عند مسلم (٢٧١١) من حديث البراء."),
    d("sleep_tasbih", "sleep", "Tasbih 33, Tahmid 33, Takbir 34",
      "سُبْحَانَ اللَّهِ (٣٣ مرة)، الْحَمْدُ لِلَّهِ (٣٣ مرة)، اللَّهُ أَكْبَرُ (٣٤ مرة)",
      "SubhanAllah ×33, Alhamdulillah ×33, Allahu Akbar ×34.", "Taught by the Prophet ﷺ to Ali and Fatimah: better for you than a servant.",
      "متفق عليه: البخاري في صحيحه، كتاب فضائل أصحاب النبي ﷺ (٣٧٠٥) وكتاب النفقات (٥٣٦١)؛ ومسلم في صحيحه، كتاب الذكر والدعاء (٢٧٢٧)؛ من حديث علي بن أبي طالب."),
    d("sleep_atamana", "sleep", "Praise for food, drink and shelter",
      "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا، وَكَفَانَا وَآوَانَا، فَكَمْ مِمَّنْ لَا كَافِيَ لَهُ وَلَا مُؤْوِيَ",
      "Alhamdu lillahil-ladhi at'amana wa saqana, wa kafana wa awana...", "Praise be to Allah who fed us, gave us drink, sufficed us and sheltered us...",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧١٥) من حديث أنس بن مالك."),
    d("sleep_rabb_samawat", "sleep", "Lord of the heavens and the earth",
      "اللَّهُمَّ رَبَّ السَّمَاوَاتِ وَرَبَّ الْأَرْضِ وَرَبَّ الْعَرْشِ الْعَظِيمِ، رَبَّنَا وَرَبَّ كُلِّ شَيْءٍ، فَالِقَ الْحَبِّ وَالنَّوَى، وَمُنْزِلَ التَّوْرَاةِ وَالْإِنْجِيلِ وَالْفُرْقَانِ، أَعُوذُ بِكَ مِنْ شَرِّ كُلِّ شَيْءٍ أَنْتَ آخِذٌ بِنَاصِيَتِهِ، اللَّهُمَّ أَنْتَ الْأَوَّلُ فَلَيْسَ قَبْلَكَ شَيْءٌ، وَأَنْتَ الْآخِرُ فَلَيْسَ بَعْدَكَ شَيْءٌ، وَأَنْتَ الظَّاهِرُ فَلَيْسَ فَوْقَكَ شَيْءٌ، وَأَنْتَ الْبَاطِنُ فَلَيْسَ دُونَكَ شَيْءٌ، اقْضِ عَنَّا الدَّيْنَ وَأَغْنِنَا مِنَ الْفَقْرِ",
      "Allahumma Rabbas-samawati wa Rabbal-ard...", "O Allah, Lord of the heavens and the earth and the Mighty Throne... settle our debts and free us from poverty.",
      "أخرجه مسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧١٣) من حديث أبي هريرة."),
    d("sleep_ghayb", "sleep", "Knower of the unseen (on going to bed)", ALIM_AL_GHAYB,
      "Allahumma 'Alimal-ghaybi wash-shahadah...", "Say it in the morning, the evening and when you lie down.", REF_GHAYB),
    d("sleep_mulk_sajdah", "sleep", "Surah As-Sajdah and Surah Al-Mulk",
      "قراءة سورة السجدة «الم ۝ تَنزِيلُ الْكِتَابِ…» وسورة الملك «تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ…» قبل النوم",
      "Recite Surah As-Sajdah (32) and Surah Al-Mulk (67).", "The Prophet ﷺ would not sleep until he had recited Alif-Lam-Mim Tanzil and Tabarak.",
      "أخرجه الترمذي في جامعه، كتاب فضائل القرآن (٢٨٩٢) وكتاب الدعوات (٣٤٠٤) من حديث جابر؛ وصححه الألباني."),
    d("sleep_aslamtu", "sleep", "Last words before sleep: I submit myself to You",
      "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ",
      "Allahumma aslamtu nafsi ilayk...", "Make these your last words: if you die that night, you die upon the fitrah.",
      "متفق عليه: البخاري في صحيحه، كتاب الوضوء (٢٤٧) وكتاب الدعوات (٦٣١١)؛ ومسلم في صحيحه، كتاب الذكر والدعاء (٢٧١٠)؛ من حديث البراء بن عازب."),
  )

  // ============================== إضافات أدبار الصلوات ==============================
  val afterPrayerExtra = listOf(
    d("after_prayer_tahlil_muslim", "after_prayer", "Tahlil after the salam",
      "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، لَا إِلَهَ إِلَّا اللَّهُ، وَلَا نَعْبُدُ إِلَّا إِيَّاهُ، لَهُ النِّعْمَةُ وَلَهُ الْفَضْلُ وَلَهُ الثَّنَاءُ الْحَسَنُ، لَا إِلَهَ إِلَّا اللَّهُ مُخْلِصِينَ لَهُ الدِّينَ وَلَوْ كَرِهَ الْكَافِرُونَ",
      "La ilaha illallahu wahdahu la sharika lah... la hawla wa la quwwata illa billah...", "Said by the Prophet ﷺ at the end of every prayer.",
      "أخرجه مسلم في صحيحه، كتاب المساجد ومواضع الصلاة، رقم (٥٩٤) من حديث عبد الله بن الزبير."),
    d("after_prayer_quls", "after_prayer", "Al-Ikhlas, Al-Falaq, An-Nas after each prayer", MUAWWIDHAT,
      "Qul Huwallahu Ahad... Qul a'udhu bi-Rabbil-falaq... Qul a'udhu bi-Rabbin-nas...",
      "The Prophet ﷺ commanded reciting the Mu'awwidhat after every prayer.",
      "أخرجه أبو داود في سننه، كتاب الصلاة (١٥٢٣)، والترمذي في جامعه، كتاب فضائل القرآن (٢٩٠٣)، والنسائي في سننه (١٣٣٦)؛ من حديث عقبة بن عامر؛ وصححه الألباني."),
  )
}
