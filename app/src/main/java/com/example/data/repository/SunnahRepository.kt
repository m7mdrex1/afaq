package com.example.data.repository

import com.example.data.model.SunnahCategory
import com.example.data.model.SunnahItem

object SunnahRepository {

  val authenticSunnahs: List<SunnahItem> = listOf(
    // ==========================================
    // 1. الأذكار والأدعية (DHIKR_DUA)
    // ==========================================
    SunnahItem(
      id = "dhikr_kalimatan",
      category = SunnahCategory.DHIKR_DUA,
      titleAr = "كلمتان خفيفتان على اللسان ثقيلتان في الميزان",
      titleEn = "Two Words Light on Tongue, Heavy on the Scale",
      arabicHadith = "كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
      englishTranslation = "Two words are light on the tongue, heavy on the balance, and beloved to the Most Merciful: Subhan Allahi wa bihamdihi, Subhan Allahil-'Azeem.",
      narrator = "Abu Hurairah (رضي الله عنه)",
      narratorAr = "أبو هريرة (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الدعوات، رقم (٦٤٠٦)؛ ومسلم في صحيحه، كتاب الذكر والدعاء والتوبة والاستغفار، رقم (٢٦٩٤).",
      rewardAr = "محبة الرحمن وثقل عظيم في ميزان الحسنات يوم القيامة",
      rewardEn = "Earning the love of Allah and immense weight on the Scales of Good Deeds",
      howToApplyAr = "رددها باستمرار في قيامك وقعودك وتنقلاتك.",
      howToApplyEn = "Recite this continuously throughout your day while walking, working, or resting."
    ),
    SunnahItem(
      id = "dhikr_sayyid_istighfar",
      category = SunnahCategory.DHIKR_DUA,
      titleAr = "سيد الاستغفار في كل صباح ومساء",
      titleEn = "Sayyid al-Istighfar (The Master of Repentance)",
      arabicHadith = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ. مَنْ قَالَهَا مُوقِنًا بِهَا حِينَ يُمْسِي فَمَاتَ مِنْ لَيْلَتِهِ دَخَلَ الْجَنَّةَ، وَحِينَ يُصْبِحُ فَمَاتَ مِنْ يَوْمِهِ دَخَلَ الْجَنَّةَ",
      englishTranslation = "O Allah, You are my Lord, there is no god but You. You created me and I am Your servant... Whoever says it with certainty in the morning/evening and dies, will enter Paradise.",
      narrator = "Shaddad bin Aws (رضي الله عنه)",
      narratorAr = "شداد بن أوس (رضي الله عنه)",
      reference = "أخرجه البخاري في صحيحه، كتاب الدعوات، باب أفضل الاستغفار، رقم (٦٣٠٦).",
      rewardAr = "دخول الجنة لمن قاله موقناً به ومات في يومه أو ليلته",
      rewardEn = "Direct entry to Paradise for whoever recites it with firm conviction and dies that day/night",
      howToApplyAr = "اقرأه مرة في أذكار الصباح بعد صلاة الفجر ومرة في أذكار المساء بعد صلاة العصر.",
      howToApplyEn = "Recite it once in the morning after Fajr and once in the evening after Asr."
    ),
    SunnahItem(
      id = "dhikr_dua_karb",
      category = SunnahCategory.DHIKR_DUA,
      titleAr = "دعاء الكرب وتفريج الهموم",
      titleEn = "Supplication for Distress and Anxiety",
      arabicHadith = "لَا إِلَهَ إِلَّا اللَّهُ الْعَظِيمُ الْحَلِيمُ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ الْعَرْشِ الْعَظِيمِ، لَا إِلَهَ إِلَّا اللَّهُ رَبُّ السَّمَاوَاتِ وَرَبُّ الْأَرْضِ وَرَبُّ الْعَرْشِ الْكَرِيمِ",
      englishTranslation = "There is no deity except Allah, the Great, the Forbearing. There is no deity except Allah, Lord of the Magnificent Throne. There is no deity except Allah, Lord of the heavens and earth, and Lord of the Noble Throne.",
      narrator = "Ibn Abbas (رضي الله عنهما)",
      narratorAr = "ابن عباس (رضي الله عنهما)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الدعوات، باب الدعاء عند الكرب، رقم (٦٣٤٥)؛ ومسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧٣٠).",
      rewardAr = "تفريج الكروب والسكينة في القلب والفرج العاجل من الله",
      rewardEn = "Relief from anxiety, peace in the heart, and prompt ease from Allah",
      howToApplyAr = "كرره عند الشدائد والصعوبات واستحضر عظمة الله وقدرته المطلقة.",
      howToApplyEn = "Repeat whenever facing stress, worry, or difficulty."
    ),

    // ==========================================
    // 2. الصلاة والسنن الرواتب (PRAYER)
    // ==========================================
    SunnahItem(
      id = "sunan_rawatib",
      category = SunnahCategory.PRAYER,
      titleAr = "السنن الرواتب (١٢ ركعة يومياً)",
      titleEn = "The 12 Daily Sunan Ar-Rawatib Prayers",
      arabicHadith = "مَا مِنْ عَبْدٍ مُسْلِمٍ يُصَلِّي لِلَّهِ كُلَّ يَوْمٍ ثِنْتَيْ عَشْرَةَ رَكْعَةً تَطَوُّعًا غَيْرَ فَرِيضَةٍ، إِلَّا بَنَى اللَّهُ لَهُ بَيْتًا فِي الْجَنَّةِ",
      englishTranslation = "There is no Muslim servant who prays for Allah twelve voluntary rak'ahs every day, other than the obligatory ones, but Allah will build for him a house in Paradise.",
      narrator = "Umm Habibah (رضي الله عنها)",
      narratorAr = "أم حبيبة (رضي الله عنها)",
      reference = "أخرجه مسلم في صحيحه، كتاب صلاة المسافرين وقصرها، باب فضل السنن الراتبة، رقم (٧٢٨).",
      rewardAr = "بناء بيت وقصر في الجنة لمن حافظ عليها كل يوم",
      rewardEn = "A palace built by Allah in Paradise",
      howToApplyAr = "ركعتان قبل الفجر، وأربع ركعات قبل الظهر وركعتان بعدها، وركعتان بعد المغرب، وركعتان بعد العشاء.",
      howToApplyEn = "2 rak'ahs before Fajr, 4 before Dhuhr and 2 after, 2 after Maghrib, 2 after Isha."
    ),
    SunnahItem(
      id = "salat_duha",
      category = SunnahCategory.PRAYER,
      titleAr = "صلاة الضحى (صلاة الأوابين)",
      titleEn = "Salat Ad-Duha (Forenoon Prayer)",
      arabicHadith = "يُصْبِحُ عَلَى كُلِّ سُلاَمَى مِنْ أَحَدِكُمْ صَدَقَةٌ... وَيُجْزِئُ مِنْ ذَلِكَ رَكْعَتَانِ يَرْكَعُهُمَا مِنَ الضُّحَى",
      englishTranslation = "Every morning charity is due from each joint of everyone of you... and it suffices for all of that to offer two rak'ahs of Duha.",
      narrator = "Abu Dharr (رضي الله عنه)",
      narratorAr = "أبو ذر (رضي الله عنه)",
      reference = "أخرجه مسلم في صحيحه، كتاب صلاة المسافرين وقصرها، باب استحباب صلاة الضحى، رقم (٧٢٠).",
      rewardAr = "صدقة يومية تجزئ عن شكر نعم ٣٦٠ مفصلاً في جسدك",
      rewardEn = "Fulfills the daily charity required for all 360 joints in the human body",
      howToApplyAr = "صلِّ ركعتين إلى ثمان ركعات بعد شروق الشمس بـ ١٥ دقيقة وحتى قبيل الزوال.",
      howToApplyEn = "Pray 2 to 8 rak'ahs starting 15 minutes after sunrise until 15 minutes before Dhuhr."
    ),
    SunnahItem(
      id = "sunnah_witr",
      category = SunnahCategory.PRAYER,
      titleAr = "صلاة الوتر وقيام الليل",
      titleEn = "Salat Al-Witr and Night Vigil",
      arabicHadith = "اجْعَلُوا آخِرَ صَلاَتِكُمْ بِاللَّيْلِ وِتْرًا",
      englishTranslation = "Make the last of your prayer at night a Witr (odd number of rak'ahs).",
      narrator = "'Abdullah bin 'Umar (رضي الله عنهما)",
      narratorAr = "عبد الله بن عمر (رضي الله عنهما)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الوتر، رقم (٩٩٨)؛ ومسلم في صحيحه، كتاب صلاة المسافرين وقصرها، رقم (٧٥١).",
      rewardAr = "أفضل صلاة بعد الفريضة ومحبة الله للوتر",
      rewardEn = "The most beloved prayer to Allah after the obligatory prayers",
      howToApplyAr = "صلِّ ركعة واحدة أو ثلاث ركعات قبل النوم أو في الثلث الأخير من الليل.",
      howToApplyEn = "Pray 1 or 3 rak'ahs before sleeping or in the last third of the night."
    ),
    SunnahItem(
      id = "sunnah_tahiyyat_masjid",
      category = SunnahCategory.PRAYER,
      titleAr = "تحية المسجد ركعتين قبل الجلوس",
      titleEn = "Tahiyyat al-Masjid (Greeting the Mosque)",
      arabicHadith = "إِذَا دَخَلَ أَحَدُكُمُ الْمَسْجِدَ فَلَا يَجْلِسْ حَتَّى يُصَلِّيَ رَكْعَتَيْنِ",
      englishTranslation = "When one of you enters the mosque, let him not sit down until he prays two rak'ahs.",
      narrator = "Abu Qatadah (رضي الله عنه)",
      narratorAr = "أبو قتادة (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الصلاة، رقم (٤٤٤)؛ ومسلم في صحيحه، كتاب صلاة المسافرين وقصرها، رقم (٧١٤).",
      rewardAr = "تعظيم بيوت الله وتكفير السيئات ورفع الدرجات",
      rewardEn = "Honoring the houses of Allah, expiating sins, and elevating ranks",
      howToApplyAr = "بادر بركعتين خفيفتين فور دخولك المسجد وقبل أن تجلس.",
      howToApplyEn = "Perform two brief rak'ahs upon entering the mosque before sitting."
    ),

    // ==========================================
    // 3. الصيام والسنن المستحبة (FASTING)
    // ==========================================
    SunnahItem(
      id = "fasting_mon_thu",
      category = SunnahCategory.FASTING,
      titleAr = "صيام يومي الإثنين والخميس",
      titleEn = "Fasting Mondays and Thursdays",
      arabicHadith = "تُعْرَضُ الأَعْمَالُ يَوْمَ الاِثْنَيْنِ وَالْخَمِيسِ فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ",
      englishTranslation = "Deeds are presented on Monday and Thursday, and I love for my deeds to be presented while I am fasting.",
      narrator = "Abu Hurairah (رضي الله عنه)",
      narratorAr = "أبو هريرة (رضي الله عنه)",
      reference = "أخرجه الترمذي في جامعه (سنن الترمذي)، كتاب الصوم، رقم (٧٤٧)، وقال: حسن غريب؛ وصححه الألباني في صحيح سنن الترمذي.",
      rewardAr = "مغفرة الذنوب وعرض الأعمال على الله والعبد صائم",
      rewardEn = "Deeds presented to Allah during the blessed state of fasting",
      howToApplyAr = "انوِ صيام الإثنين والخميس واحرص على السحور والدعاء عند الإفطار.",
      howToApplyEn = "Fast voluntarily every Monday and Thursday seeking Allah's pleasure."
    ),
    SunnahItem(
      id = "fasting_ayyam_beed",
      category = SunnahCategory.FASTING,
      titleAr = "صيام الأيام البيض (١٣ و١٤ و١٥ من كل شهر هجري)",
      titleEn = "Fasting the White Days (13th, 14th, 15th)",
      arabicHadith = "أَوْصَانِي خَلِيلِي ﷺ بِثَلاَثٍ: صِيَامِ ثَلاَثَةِ أَيَّامٍ مِنْ كُلِّ شَهْرٍ، وَرَكْعَتَيِ الضُّحَى، وَأَنْ أُوتِرَ قَبْلَ أَنْ أَنَامَ",
      englishTranslation = "My beloved friend (the Prophet ﷺ) advised me to do three things: to fast three days of every month, to pray two rak'ahs of Duha, and to pray Witr before going to sleep.",
      narrator = "Abu Hurairah (رضي الله عنه)",
      narratorAr = "أبو هريرة (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الصوم، رقم (١٩٨١)؛ ومسلم في صحيحه، كتاب صلاة المسافرين وقصرها، رقم (٧٢١). وتعيين الأيام البيض (١٣ و١٤ و١٥) عند الترمذي، كتاب الصوم، رقم (٧٦١) وحسّنه.",
      rewardAr = "صيام الدهر كله، لأن الحسنة بعشر أمثالها",
      rewardEn = "Equivalent to fasting the entire lifetime, as each good deed is multiplied tenfold",
      howToApplyAr = "صم الأيام البيض من منتصف كل شهر قمري هجري.",
      howToApplyEn = "Fast the middle 3 lunar days (13, 14, 15) of every Hijri month."
    ),
    SunnahItem(
      id = "fasting_speed_iftar",
      category = SunnahCategory.FASTING,
      titleAr = "تعجيل الفطر وتأخير السحور",
      titleEn = "Hasting Iftar and Delaying Suhur",
      arabicHadith = "لَا يَزَالُ النَّاسُ بِخَيْرٍ مَا عَجَّلُوا الْفِطْرَ... وَتَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً",
      englishTranslation = "The people will continue to be in good state as long as they hasten the Iftar... and eat Suhur, for in Suhur there is blessing.",
      narrator = "Sahl bin Sa'd & Anas bin Malik (رضي الله عنهما)",
      narratorAr = "سهل بن سعد وأنس بن مالك (رضي الله عنهما)",
      reference = "متفق عليه: تعجيل الفطر: البخاري، كتاب الصوم، رقم (١٩٥٧)، ومسلم، كتاب الصيام، رقم (١٠٩٨) عن سهل بن سعد؛ والسحور: البخاري، كتاب الصوم، رقم (١٩٢٣)، ومسلم، كتاب الصيام، رقم (١٠٩٥) عن أنس.",
      rewardAr = "البركة واتباع هدي الأنبياء ونيل الخيرية",
      rewardEn = "Receiving Divine blessings and adhering to the Prophetic path",
      howToApplyAr = "افطر فور سماع أذان المغرب على رطبات أو تمرات أو ماء، وأخّر سحورك إلى قُبيل الفجر.",
      howToApplyEn = "Break fast promptly upon Maghrib adhan on dates/water, and eat Suhur close to dawn."
    ),

    // ==========================================
    // 4. الزكاة والصدقة (CHARITY)
    // ==========================================
    SunnahItem(
      id = "charity_no_decrease",
      category = SunnahCategory.CHARITY,
      titleAr = "الصدقة تزيد المال ولا تنقصه",
      titleEn = "Charity Does Not Decrease Wealth",
      arabicHadith = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلَّا عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلَّا رَفَعَهُ اللَّهُ",
      englishTranslation = "Charity does not decrease wealth, no one forgives another except that Allah increases his honor, and no one humbles himself for Allah except that Allah elevates him.",
      narrator = "Abu Hurairah (رضي الله عنه)",
      narratorAr = "أبو هريرة (رضي الله عنه)",
      reference = "أخرجه مسلم في صحيحه، كتاب البر والصلة والآداب، باب استحباب العفو والتواضع، رقم (٢٥٨٨).",
      rewardAr = "البركة في الرزق، العزة في الدنيا، والرفعة عند الله",
      rewardEn = "Barakah in wealth, divine honor, and spiritual elevation",
      howToApplyAr = "تصدق يومياً أو أسبوعياً ولو بمبلغ يسير أو طعام أو مساعدة محتاج.",
      howToApplyEn = "Give charity regularly even with small amounts or by feeding someone in need."
    ),
    SunnahItem(
      id = "charity_every_good",
      category = SunnahCategory.CHARITY,
      titleAr = "كل معروف صدقة وإماطة الأذى عن الطريق",
      titleEn = "Every Good Deed is Charity",
      arabicHadith = "كُلُّ مَعْرُوفٍ صَدَقَةٌ... وَتُمِيطُ الأَذَى عَنِ الطَّرِيقِ صَدَقَةٌ",
      englishTranslation = "Every good deed is charity... and removing a harmful thing from the path is charity.",
      narrator = "Jabir bin 'Abdullah & Abu Hurairah (رضي الله عنهما)",
      narratorAr = "جابر بن عبد الله وأبو هريرة (رضي الله عنهما)",
      reference = "«كل معروف صدقة»: البخاري في صحيحه، كتاب الأدب، رقم (٦٠٢١) عن جابر؛ و«تميط الأذى عن الطريق صدقة»: البخاري، كتاب الجهاد والسير، رقم (٢٩٨٩) عن أبي هريرة.",
      rewardAr = "أجر الصدقة بغير مال لكل من سعى في نفع الناس",
      rewardEn = "Full reward of charity without spending money by helping others",
      howToApplyAr = "أزل شوكة أو حجراً أو قُمامة من طريق الناس، وساعد محتاجاً في حمله.",
      howToApplyEn = "Remove obstacles from walkways and assist others with their needs."
    ),
    SunnahItem(
      id = "charity_secret",
      category = SunnahCategory.CHARITY,
      titleAr = "صدقة السر التي تطفئ غضب الرب",
      titleEn = "Secret Charity Extinguishes Divine Wrath",
      arabicHadith = "صَدَقَةُ السِّرِّ تُطْفِئُ غَضَبَ الرَّبِّ، وَصِلَةُ الرَّحِمِ تَزِيدُ فِي الْعُمُرِ",
      englishTranslation = "Secret charity extinguishes the anger of the Lord, and upholding kinship ties prolongs one's lifespan.",
      narrator = "Ibn Mas'ud & Abu Sa'id (رضي الله عنهما)",
      narratorAr = "ابن مسعود وأبو سعيد (رضي الله عنهما)",
      reference = "أخرجه الطبراني في المعجم الكبير، وحسّنه الألباني في صحيح الجامع الصغير، رقم (٣٧٥٩).",
      rewardAr = "الاستظلال بظل عرش الرحمن يوم القيامة والنجاة من العقاب",
      rewardEn = "Shade under the Throne of Allah on the Day of Resurrection",
      howToApplyAr = "أعطِ صدقتك خفية دون أن يعلم بها أحد حفظاً لإخلاصك وكرامة الفقير.",
      howToApplyEn = "Give charity discreetly so that your left hand does not know what your right gives."
    ),

    // ==========================================
    // 5. آداب الطعام والشراب (EATING & FOOD)
    // ==========================================
    SunnahItem(
      id = "eating_drinking_manners",
      category = SunnahCategory.EATING,
      titleAr = "آداب الطعام: التسمية، الأكل باليمين ومما يليك",
      titleEn = "Prophetic Etiquette of Eating and Drinking",
      arabicHadith = "يَا غُلاَمُ، سَمِّ اللَّهَ، وَكُلْ بِيَمِينِكَ، وَكُلْ مِمَّا يَلِيكَ",
      englishTranslation = "O young boy! Mention the Name of Allah (say Bismillah), eat with your right hand, and eat from what is directly in front of you.",
      narrator = "'Umar bin Abi Salamah (رضي الله عنه)",
      narratorAr = "عمر بن أبي سلمة (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الأطعمة، باب التسمية على الطعام، رقم (٥٣٧٦)؛ ومسلم في صحيحه، كتاب الأشربة، رقم (٢٠٢٢).",
      rewardAr = "البركة في الطعام وطرد الشيطان والاتباع الكامل لهدي النبي ﷺ",
      rewardEn = "Brings barakah (blessings) to food and prevents Shaytan from sharing",
      howToApplyAr = "قل 'بسم الله' عند أول الطعام، وكل بيمينك ومما يليك، واحمد الله عند الفراغ.",
      howToApplyEn = "Say Bismillah, eat with right hand, eat from what is in front of you, say Alhamdulillah after."
    ),
    SunnahItem(
      id = "eating_moderation",
      category = SunnahCategory.EATING,
      titleAr = "الاعتدال في الطعام: ثلث لطعامه وثلث لشرابه وثلث لنَفَسِه",
      titleEn = "Moderation in Eating: One Third for Food, Drink, and Air",
      arabicHadith = "مَا مَلأَ آدَمِيٌّ وِعَاءً شَرًّا مِنْ بَطْنٍ، بِحَسْبِ ابْنِ آدَمَ أُكُلاَتٌ يُقِمْنَ صُلْبَهُ، فَإِنْ كَانَ لاَ مَحَالَةَ: فَثُلُثٌ لِطَعَامِهِ، وَثُلُثٌ لِشَرَابِهِ، وَثُلُثٌ لِنَفَسِهِ",
      englishTranslation = "A human being fills no vessel worse than his stomach. A few morsels are enough for the son of Adam to keep his spine straight. But if he must, then one third for his food, one third for his drink, and one third for his breath.",
      narrator = "Miqdam bin Ma'dikarib (رضي الله عنه)",
      narratorAr = "المقدام بن معديكرب (رضي الله عنه)",
      reference = "أخرجه الترمذي في جامعه، كتاب الزهد، رقم (٢٣٨٠) وقال: حسن صحيح؛ وابن ماجه في سننه، كتاب الأطعمة، رقم (٣٣٤٩)؛ وصححه الألباني.",
      rewardAr = "صحة البدن وخفة النفس للعبادة والبعد عن الكسل والأمراض",
      rewardEn = "Physical vitality, focus in worship, and protection from sluggishness",
      howToApplyAr = "لا تأكل حتى تشبع حد الامتلاء، بل قُم عن الطعام ونفسك تشتهيه.",
      howToApplyEn = "Eat in moderation without overstuffing; leave room to breathe comfortably."
    ),
    SunnahItem(
      id = "drinking_sitting",
      category = SunnahCategory.EATING,
      titleAr = "الشرب جالساً وعلى ثلاث دفعات",
      titleEn = "Drinking Sitting Down in Three Sips",
      arabicHadith = "كَانَ رَسُولُ اللَّهِ ﷺ يَتَنَفَّسُ فِي الشَّرَابِ ثَلاَثًا، وَيَقُولُ: إِنَّهُ أَرْوَى وَأَبْرَأُ وَأَمْرَأُ",
      englishTranslation = "The Messenger of Allah ﷺ used to breathe outside the cup three times while drinking, saying: 'It is more thirst-quenching, healthier, and wholesome.'",
      narrator = "Anas bin Malik (رضي الله عنه)",
      narratorAr = "أنس بن مالك (رضي الله عنه)",
      reference = "التنفس ثلاثاً: أخرجه مسلم في صحيحه، كتاب الأشربة، رقم (٢٠٢٨)؛ والنهي عن الشرب قائماً: مسلم، كتاب الأشربة، رقم (٢٠٢٤)؛ كلاهما عن أنس بن مالك.",
      rewardAr = "تمام الارتواء وصحة الهضم والاتباع النبوي الدقيق",
      rewardEn = "Optimal hydration, digestive health, and following the Sunnah",
      howToApplyAr = "اجلس عند شرب الماء، سمِّ الله، واشرب على ثلاث دفعات، وتنفّس خارج الإناء.",
      howToApplyEn = "Sit down, say Bismillah, drink in 3 calm sips breathing outside the glass."
    ),

    // ==========================================
    // 6. آداب النوم والاستيقاظ (SLEEP)
    // ==========================================
    SunnahItem(
      id = "sleep_wudu_right_side",
      category = SunnahCategory.SLEEP,
      titleAr = "النوم على طهارة وعلى الشق الأيمن",
      titleEn = "Sleeping in State of Wudu on Right Side",
      arabicHadith = "إِذَا أَتَيْتَ مَضْجَعَكَ فَتَوَضَّأْ وُضُوءَكَ لِلصَّلاَةِ، ثُمَّ اضْطَجِعْ عَلَى شِقِّكَ الأَيْمَنِ",
      englishTranslation = "When you go to bed, perform ablution as you do for prayer, then lie down on your right side.",
      narrator = "Al-Bara' bin 'Azib (رضي الله عنه)",
      narratorAr = "البراء بن عازب (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الوضوء، باب فضل من بات على الوضوء، رقم (٢٤٧)؛ ومسلم في صحيحه، كتاب الذكر والدعاء، رقم (٢٧١٠).",
      rewardAr = "حفظ الملائكة للنائم والموت على الفطرة إن قُبض في ليلته",
      rewardEn = "Angels guard you through the night and you die upon natural pure faith (Fitrah)",
      howToApplyAr = "توضأ قبل النوم، وانفض فراشك ثلاثاً، ونم على جنبك الأيمن واقرأ أذكار النوم.",
      howToApplyEn = "Make ablution, dust your bed 3 times, lie on right side, recite sleep adhkar."
    ),
    SunnahItem(
      id = "sleep_muawwidhat",
      category = SunnahCategory.SLEEP,
      titleAr = "قراءة المعوذات والنفث في الكفين والمسح على الجسد",
      titleEn = "Reciting the 3 Quls and Wiping Over the Body",
      arabicHadith = "كَانَ إِذَا أَوَى إِلَى فِرَاشِهِ كُلَّ لَيْلَةٍ جَمَعَ كَفَّيْهِ، ثُمَّ نَفَثَ فِيهِمَا فَقَرَأَ فِيهِمَا: ﴿قُلْ هُوَ اللَّهُ أَحَدٌ﴾ وَ﴿قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ﴾ وَ﴿قُلْ أَعُوذُ بِرَبِّ النَّاسِ﴾، ثُمَّ يَمْسَحُ بِهِمَا مَا اسْتَطَاعَ مِنْ جَسَدِهِ، يَفْعَلُ ذَلِكَ ثَلاَثَ مَرَّاتٍ",
      englishTranslation = "Every night before sleeping, the Prophet ﷺ would cup his hands together, blow into them, recite Surahs Al-Ikhlas, Al-Falaq, and An-Nas, then wipe over as much of his body as he could, starting with his head and face. He did this three times.",
      narrator = "Aisha (رضي الله عنها)",
      narratorAr = "عائشة (رضي الله عنها)",
      reference = "أخرجه البخاري في صحيحه، كتاب فضائل القرآن، باب فضل المعوذات، رقم (٥٠١٧).",
      rewardAr = "حفظ رباني تام من الشياطين والكوابيس والعين والحسد طوال الليل",
      rewardEn = "Complete divine shield from devils, nightmares, and the evil eye all night",
      howToApplyAr = "اجمع كفيك، انفث فيهما بلطف، اقرأ السور الثلاث، وامسح رأسك ووجهك وما أقبل من جسدك (٣ مرات).",
      howToApplyEn = "Cup hands, blow gently, recite Ikhlas, Falaq, Nas, and wipe head and body 3 times."
    ),

    // ==========================================
    // 7. الأخلاق والتعامل (CHARACTER)
    // ==========================================
    SunnahItem(
      id = "smile_salam",
      category = SunnahCategory.CHARACTER,
      titleAr = "التبسم في وجوه الناس وإفشاء السلام",
      titleEn = "Smiling and Spreading Peace (Salam)",
      arabicHadith = "تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ... وَأَفْشُوا السَّلاَمَ بَيْنَكُمْ تَحَابُّوا",
      englishTranslation = "Your smile in the face of your brother is charity for you... and spread peace amongst yourselves and you will love one another.",
      narrator = "Abu Dharr & Abu Hurairah (رضي الله عنهما)",
      narratorAr = "أبو ذر وأبو هريرة (رضي الله عنهما)",
      reference = "«تبسمك في وجه أخيك صدقة»: الترمذي في جامعه، كتاب البر والصلة، رقم (١٩٥٦) وقال: حسن غريب، وصححه الألباني؛ و«أفشوا السلام بينكم»: مسلم في صحيحه، كتاب الإيمان، رقم (٥٤).",
      rewardAr = "صدقة جارية وتأليف القلوب وزيادة المحبة بين المسلمين",
      rewardEn = "Recorded as direct charity and builds mutual love between hearts",
      howToApplyAr = "سلِّم على من عرفت ومن لم تعرف بوجه طلق مبتسم بنية اتباع النبي ﷺ.",
      howToApplyEn = "Greet everyone you know and don't know with Assalamu Alaykum and a warm smile."
    ),
    SunnahItem(
      id = "dont_be_angry",
      category = SunnahCategory.CHARACTER,
      titleAr = "كظم الغيظ: لا تغضب ولك الجنة",
      titleEn = "Controlling Anger: Do Not Become Angry",
      arabicHadith = "أَنَّ رَجُلاً قَالَ لِلنَّبِيِّ ﷺ: أَوْصِنِي. قَالَ: «لاَ تَغْضَبْ». فَرَدَّدَ مِرَارًا، قَالَ: «لاَ تَغْضَبْ»",
      englishTranslation = "A man said to the Prophet ﷺ: 'Advise me.' He said: 'Do not get angry.' The man repeated his request several times, and the Prophet said each time: 'Do not get angry.'",
      narrator = "Abu Hurairah (رضي الله عنه)",
      narratorAr = "أبو هريرة (رضي الله عنه)",
      reference = "أخرجه البخاري في صحيحه، كتاب الأدب، باب الحذر من الغضب، رقم (٦١١٦).",
      rewardAr = "السلامة في الدين والدنيا والفوز برضوان الله والجنة",
      rewardEn = "Guaranteed victory over self and earning the pleasure of Allah and Paradise",
      howToApplyAr = "تعوّذ بالله من الشيطان عند الغضب، غيّر هيئتك (اجلس إن كنت قائماً)، وتوضأ.",
      howToApplyEn = "Seek refuge with Allah from Satan, sit down if standing, and perform wudu when angry."
    ),
    SunnahItem(
      id = "visiting_sick",
      category = SunnahCategory.CHARACTER,
      titleAr = "عيادة المريض وتخفيف كربته",
      titleEn = "Visiting the Sick (Iyadah al-Marid)",
      arabicHadith = "مَنْ عَادَ مَرِيضًا لَمْ يَزَلْ فِي خُرْفَةِ الْجَنَّةِ حَتَّى يَرْجِعَ",
      englishTranslation = "He who visits a sick person continues to be in the harvest garden of Paradise until he returns.",
      narrator = "Thawban (رضي الله عنه)",
      narratorAr = "ثوبان (رضي الله عنه)",
      reference = "أخرجه مسلم في صحيحه، كتاب البر والصلة والآداب، باب فضل عيادة المريض، رقم (٢٥٦٨).",
      rewardAr = "استغفار سبعين ألف ملك للزائر حتى يمسي أو حتى يصبح",
      rewardEn = "70,000 angels pray for you until night or until morning",
      howToApplyAr = "زُر مريضاً وادعُ له بالشفاء: 'أسأل الله العظيم رب العرش العظيم أن يشفيك' سبع مرات.",
      howToApplyEn = "Visit a sick relative or friend and recite prophetic healing prayers for them."
    ),

    // ==========================================
    // 8. الأسرة والمجتمع (FAMILY)
    // ==========================================
    SunnahItem(
      id = "family_best_to_family",
      category = SunnahCategory.FAMILY,
      titleAr = "خيركم خيركم لأهله والرفق بالبيت",
      titleEn = "The Best of You Are Best to Their Families",
      arabicHadith = "خَيْرُكُمْ خَيْرُكُمْ لأَهْلِهِ، وَأَنَا خَيْرُكُمْ لأَهْلِي",
      englishTranslation = "The best of you are those who are best to their families, and I am the best of you to my family.",
      narrator = "Aisha (رضي الله عنها)",
      narratorAr = "عائشة (رضي الله عنها)",
      reference = "أخرجه الترمذي في جامعه، كتاب المناقب، رقم (٣٨٩٥) عن عائشة وقال: حسن صحيح؛ وابن ماجه في سننه، كتاب النكاح، رقم (١٩٧٧) عن ابن عباس؛ وصححه الألباني.",
      rewardAr = "كمال الإيمان وحسن العاقبة وبركة البيت ونيل محبة الله",
      rewardEn = "Perfection of faith, peace in the household, and Allah's divine love",
      howToApplyAr = "عامل والديك وزوجك وأولادك بأعلى درجات اللطف والصبر والتغاضي عن الهفوات.",
      howToApplyEn = "Treat your parents, spouse, and children with utmost kindness, patience, and warmth."
    ),
    SunnahItem(
      id = "family_honoring_parents",
      category = SunnahCategory.FAMILY,
      titleAr = "بر الوالدين وأحقهما بحسن الصحابة",
      titleEn = "Honoring Parents (Birr al-Walidayn)",
      arabicHadith = "جَاءَ رَجُلٌ إِلَى رَسُولِ اللَّهِ ﷺ فَقَالَ: يَا رَسُولَ اللَّهِ، مَنْ أَحَقُّ النَّاسِ بِحُسْنِ صَحَابَتِي؟ قَالَ: «أُمُّكَ». قَالَ: ثُمَّ مَنْ؟ قَالَ: «ثُمَّ أُمُّكَ». قَالَ: ثُمَّ مَنْ؟ قَالَ: «ثُمَّ أُمُّكَ». قَالَ: ثُمَّ مَنْ؟ قَالَ: «ثُمَّ أَبُوكَ»",
      englishTranslation = "A man asked the Prophet ﷺ: 'Who is most deserving of my fine companionship?' He replied: 'Your mother.' The man asked: 'Then who?' He replied: 'Your mother.' The man asked: 'Then who?' He replied: 'Your mother.' The man asked: 'Then who?' He replied: 'Then your father.'",
      narrator = "Abu Hurairah (رضي الله عنه)",
      narratorAr = "أبو هريرة (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الأدب، رقم (٥٩٧١)؛ ومسلم في صحيحه، كتاب البر والصلة والآداب، رقم (٢٥٤٨).",
      rewardAr = "رضا الله تعالى، وسعة الرزق، ودخول الجنة من أوسع أبوابها",
      rewardEn = "Earning Allah's pleasure, expansive barakah, and entering Paradise",
      howToApplyAr = "قبّل أيدي ورؤوس والديك يومياً، واسأل عن حاجتهما، وادعُ لهما بالرحمة.",
      howToApplyEn = "Serve your parents, kiss their hands, and constantly pray for their mercy."
    ),
    SunnahItem(
      id = "family_silat_rahim",
      category = SunnahCategory.FAMILY,
      titleAr = "صلة الرحم والقرابة",
      titleEn = "Upholding Kinship Ties (Silat ar-Rahim)",
      arabicHadith = "مَنْ سَرَّهُ أَنْ يُبْسَطَ لَهُ فِي رِزْقِهِ، وَأَنْ يُنْسَأَ لَهُ فِي أَثَرِهِ، فَلْيَصِلْ رَحِمَهُ",
      englishTranslation = "Whoever would like his provision to be abundant and his lifespan to be extended, let him maintain good ties with his kin.",
      narrator = "Anas bin Malik (رضي الله عنه)",
      narratorAr = "أنس بن مالك (رضي الله عنه)",
      reference = "متفق عليه: أخرجه البخاري في صحيحه، كتاب الأدب، باب من بُسط له في الرزق بصلة الرحم، رقم (٥٩٨٦)؛ ومسلم في صحيحه، كتاب البر والصلة والآداب، رقم (٢٥٥٧).",
      rewardAr = "سعة الرزق والبركة في العمر ودوام الذكر الطيب ومحبة الأهل",
      rewardEn = "Increase in sustenance, prolonged lifespan, and family affection",
      howToApplyAr = "تواصل مع أعمامك وعماتك وأخوالك وخالاتك وأقاربك بالزيارة والاتصال والصلة.",
      howToApplyEn = "Visit and call aunts, uncles, cousins, and relatives regularly."
    )
  )
}
