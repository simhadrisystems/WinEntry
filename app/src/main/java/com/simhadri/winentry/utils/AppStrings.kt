package com.simhadri.winentry.utils

/**
 * Central translation table. A missing `te` or `hi` falls back to English.
 * To correct a translation, edit its `te = "..."` or `hi = "..."` value here.
 */
object AppStrings {

    enum class Lang(val displayName: String) {
        EN("English"),
        TE("తెలుగు"),
        HI("हिन्दी"),
    }

    data class L(
        val en: String,
        val te: String = en,
        val hi: String = en,
    ) {
        fun get(lang: Lang): String = when (lang) {
            Lang.EN -> en
            Lang.TE -> te
            Lang.HI -> hi
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // HOME SCREEN
    // ─────────────────────────────────────────────────────────────────

    val homeWelcome = L(
        en = "Select a module to begin",
        te = "ఒక విభాగాన్ని ఎంచుకొని ప్రారంభించు",
        hi = "शुरू करने के लिए एक मॉड्यूल चुनें"
    )
    val homeDailyStockTitle = L(
        en = "Daily Closing Stock Entry",
        te = "రోజువారీ ముగింపు స్టాక్ నమోదు",
        hi = "दैनिक क्लोज़िंग स्टॉक एंट्री"
    )
    val homeDailyStockDesc = L(
        en = "Enter Closing Balance, log purchases, commit sales & expenses",
        te = "ముగింపు నిల్వలు నమోదు · కొనుగోళ్లు ప్రాంభ నిల్వల చేర్పు · అమ్మకం, జమ, ఖర్చుల నిర్ధారణ",
        hi = "क्लोज़िंग बैलेंस दर्ज करें · खरीद जोड़ें · बिक्री और खर्च पक्का करें"
    )
    val homePurchasesTitle = L(
        en = "Purchases",
        te = "కొనుగోళ్లు",
        hi = "खरीद"
    )
    val homePurchasesDesc = L(
        en = "Log supplier invoices — box quantities and unit prices per brand",
        te = "కొనుగోళ్ల వివరాలు (పెట్టెల, విడి సరకుల సంఖ్య, ధర), సరఫరాదారు,రవాణా అనుమతి వివరము",
        hi = "सप्लायर बिल — हर ब्रांड की पेटियाँ, खुला माल और दाम"
    )
    val homeReportsTitle = L(
        en = "Reports",
        te = "రిపోర్టులు / నివేదికలు",
        hi = "रिपोर्ट"
    )
    val homeReportsDesc = L(
        en = "Daily Stock sheets, Monthly summaries and Excel exports",
        te = "రోజువారీ స్టాక్ షీట్లు, నెలవారీ సారాంశం మరియు Excel కు మార్పు",
        hi = "दैनिक स्टॉक शीट, मासिक सारांश और Excel निर्यात"
    )
    val homeProductsTitle = L(
        en = "Items/ Products",
        te = "సరకులు / ఉత్పత్తులు",
        hi = "सामान / उत्पाद"
    )
    val homeProductsDesc = L(
        en = "Display order, opening stock setup and master data",
        te = "సరకులు పట్టీ కనిపించే క్రమం,  ప్రారంభ నిల్వల ఏర్పాటు, సరకుల మాస్టర్ డేటా",
        hi = "दिखने का क्रम, शुरुआती स्टॉक और मास्टर डेटा"
    )
    val homeSettingsTitle = L(
        en = "Settings",
        te = "సెట్టింగులు/ ఎంపికలు",
        hi = "सेटिंग्स"
    )
    val homeSettingsDesc = L(
        en = "Business info, sync settings and support",
        te = "వ్యాపార వివరములు, సింక్ సెట్టింగులు మరియు మద్దతు",
        hi = "व्यवसाय की जानकारी, सिंक सेटिंग्स और सहायता"
    )

    // ─────────────────────────────────────────────────────────────────
    // IN-HOUSE PROMO CARD (own apps only — see HouseAds.kt)
    // ─────────────────────────────────────────────────────────────────

    val houseAdSection = L(en = "Explore other apps from Simhadri Systems", te = "సింహాద్రి సిస్టమ్స్ వారి ఇతర యాప్‌లు చూడండి", hi = "सिम्हाद्री सिस्टम्स के दूसरे ऐप देखें")
    val houseAdClose = L(en = "Hide for 7 days", te = "7 రోజులు కనిపించకు", hi = "7 दिन के लिए छिपाएँ")
    val houseAdHidden = L(
        en = "Hidden for 7 days. It stays in Settings.",
        te = "7 రోజుల వరకు కనిపించదు. సెట్టింగులలో చూడవచ్చు.",
        hi = "7 दिन के लिए छिपा दिया। सेटिंग्स में दिखता रहेगा।"
    )
    val houseAdUndo = L(en = "Undo", te = "రద్దు", hi = "वापस लें")
    val houseAdSudokuHeadline = L(en = "eSudoku - Classic Sudoku")
    val houseAdSudokuBody = L(
        en = "Free offline puzzles, 6 difficulty levels, 500-level Journey, daily challenges.",
        te = "ఉచిత ఆఫ్‌లైన్ పజిల్స్, 6 కఠినత్వ స్థాయిలు, 500 స్థాయిల జర్నీ, రోజువారీ సవాళ్లు.",
        hi = "मुफ़्त ऑफ़लाइन पहेलियाँ, 6 कठिनाई स्तर, 500 स्तर की यात्रा, रोज़ की चुनौतियाँ।"
    )
    val houseAdSudokuCta = L(en = "Play", te = "ఆడండి", hi = "खेलें")
    val houseAdExpenseHeadline = L(en = "Expense Tracker - Daily Sales")
    val houseAdExpenseBody = L(
        en = "Record daily expenses and sales, cash reconciliation, reports and backups.",
        te = "రోజువారీ ఖర్చులు, అమ్మకాలు, నగదు సరిపోల్చు, నివేదికలు మరియు బ్యాకప్‌లు.",
        hi = "रोज़ के खर्च और बिक्री, नकद मिलान, रिपोर्ट और बैकअप।"
    )
    val houseAdExpenseCta = L(en = "Learn more", te = "మరింత తెలుసుకోండి", hi = "और जानें")
    val houseAdCalcHeadline = L(en = "Win eCalc - Counter Calculator")
    val houseAdCalcBody = L(
        en = "Counter calculator easy for billing and daily totals.",
        te = "కౌంటర్ కాలిక్యులేటర్ - సులభ బిల్లింగ్ మరియు రోజువారీ లెక్కలకు.",
        hi = "काउंटर कैलकुलेटर — बिलिंग और रोज़ के जोड़ के लिए आसान।"
    )
    val houseAdInstallCta = L(en = "Install", te = "ఇన్‌స్టాల్", hi = "इंस्टॉल करें")

    // ─────────────────────────────────────────────────────────────────
    // ONBOARDING DIALOG
    // ─────────────────────────────────────────────────────────────────

    val onboardingCardTitle = L(
        en = "Getting Started",
        te = "ప్రారంభం",
        hi = "शुरुआत"
    )
    val onboardingCardDesc = L(
        en = "Tap to complete setup before using the app",
        te = "వాడేముందు  యాప్ ను  సిద్ధం చేయడానికి నొక్కండి",
        hi = "ऐप इस्तेमाल करने से पहले सेटअप पूरा करने के लिए टैप करें"
    )
    val onboardingTitle = L(
        en = "Getting Started with WinEntry",
        te = "విన్‌ఎంట్రీ ప్రాంభించేందుకు",
        hi = "विनएंट्री की शुरुआत"
    )
    val onboardingWelcome = L(
        en = "Welcome to WinEntry App",
        te = "విన్‌ఎంట్రీ యాప్‌కు స్వాగతం",
        hi = "विनएंट्री ऐप में आपका स्वागत है"
    )
    val onboardingDesc = L(
        en = "Before you begin daily transactions, set up your Products and Opening Balance data.\n\n" +
             "For a quick start, import the Product Master List from the cloud — you can customize it later to match your business needs.\n\n" +
             "You may also import sample Opening Stock and Transaction data to explore app features and practice using the app.",
        te = "రోజువారీ లావాదేవీలను ప్రారంభించే ముందు, ప్రోడక్ట్స్ మరియు ప్రారంభ నిల్వ డేటాను నింపాలి.\n\n" +
             "త్వరగా ప్రారంభించేందుకు, క్లౌడ్ నుండి ప్రొడక్ట్ మాస్టర్ జాబితాను దిగుమతి చేసుకోవచ్చు — తర్వాత మీ వ్యాపార అవసరాలకు అనుగుణంగా మార్చుకోవచ్చు.\n\n" +
             "యాప్ ఫీచర్లను తెలుసుకోవడానికి మరియు అభ్యాసం చేయడానికి నమూనా ఓపెనింగ్ స్టాక్ మరియు ట్రాన్సాక్షన్ డేటాను కూడా దిగుమతి చేసుకోవచ్చు.",
        hi = "रोज़ का लेन-देन शुरू करने से पहले अपने उत्पाद और शुरुआती बैलेंस का डेटा भरें।\n\n" +
             "जल्दी शुरू करने के लिए क्लाउड से प्रोडक्ट मास्टर सूची आयात करें — बाद में इसे अपने व्यवसाय के अनुसार बदल सकते हैं।\n\n" +
             "ऐप की सुविधाएँ समझने और अभ्यास के लिए नमूना शुरुआती स्टॉक और लेन-देन डेटा भी आयात कर सकते हैं।"
    )
    val gettingStartedTap = L(
        en = "Tap to complete setup",
        te = "సెటప్ పూర్తి చేయడానికి నొక్కండి",
        hi = "सेटअप पूरा करने के लिए टैप करें"
    )
    val onboardingChecklist = L(
        en = "Setup Checklist",
        te = "సెటప్ చెక్‌లిస్ట్",
        hi = "सेटअप चेकलिस्ट"
    )
    val onboardingStep1 = L(
        en = "Set Up Business Information",
        te = "వ్యాపార వివరాలు నమోదు",
        hi = "व्यवसाय की जानकारी भरें"
    )
    val onboardingStep2 = L(
        en = "Import Product List",
        te = "ప్రొడక్ట్ జాబితా దిగుమతి",
        hi = "उत्पाद सूची आयात करें"
    )
    val onboardingStep3 = L(
        en = "Import Sample / Test Data (Optional)",
        te = "నమూనా డేటా దిగుమతి (ఐచ్ఛికం)",
        hi = "नमूना / टेस्ट डेटा आयात करें (वैकल्पिक)"
    )
    val onboardingStep4 = L(
        en = "Setup Opening Stock (manual)",
        te = "ఓపెనింగ్ స్టాక్ సెటప్ (స్వయంగా)",
        hi = "शुरुआती स्टॉक सेटअप (हाथ से)"
    )
    val onboardingUserGuideNote = L(
        en = "Read the User Guide for a better understanding of the app.",
        te = "యాప్‌ను బాగా అర్థం చేసుకోవడానికి వినియోగదారు గైడ్ చదవండి.",
        hi = "ऐप को अच्छी तरह समझने के लिए यूज़र गाइड पढ़ें।"
    )
    val onboardingUserGuideBtn = L(
        en = "Open Guide",
        te = "గైడ్ తెరవు",
        hi = "गाइड खोलें"
    )

    // ─────────────────────────────────────────────────────────────────
    // SETTINGS SCREEN
    // ─────────────────────────────────────────────────────────────────

    val settingsToolbarTitle = L(
        en = "Settings",
        te = "సెట్టింగులు / ఎంపికలు",
        hi = "सेटिंग्स"
    )
    val settingsSectionLanguage = L(
        en = "LANGUAGE",
        te = "భాష",
        hi = "भाषा"
    )
    // Same in every language, so anyone can find the language setting.
    val settingsLanguageTitle = L(
        en = "App Language · యాప్ భాష · ऐप की भाषा",
        te = "App Language · యాప్ భాష · ऐप की भाषा",
        hi = "App Language · యాప్ భాష · ऐप की भाषा"
    )
    val settingsLanguageDesc = L(
        en = "English / తెలుగు / हिन्दी display",
        te = "English / తెలుగు / हिन्दी లో కనిపించు",
        hi = "English / తెలుగు / हिन्दी में दिखाएँ"
    )
    val settingsSectionBusiness = L(
        en = "BUSINESS",
        te = "వ్యాపారం",
        hi = "व्यवसाय"
    )
    val settingsBusinessInfoTitle = L(
        en = "Business Info",
        te = "వ్యాపార వివరములు",
        hi = "व्यवसाय की जानकारी"
    )
    val settingsBusinessInfoDesc = L(
        en = "Business name, address and tax details for reports",
        te = "వ్యాపారం పేరు, చిరునామా, పన్ను వివరాలు, మొదలైనవి",
        hi = "रिपोर्ट के लिए व्यवसाय का नाम, पता और टैक्स विवरण"
    )
    val settingsSectionSync = L(
        en = "SYNC",
        te = "సింక్/సమకాలీకరణ",
        hi = "सिंक"
    )
    val settingsSyncTitle = L(
        en = "Sync Settings",
        te = "సింక్ సెట్టింగులు",
        hi = "सिंक सेटिंग्स"
    )
    val settingsSyncDesc = L(
        en = "Auto-sync enable and last sync status",
        te = "తనకుతాను సింక్ చేసే అనుమతి, చివరిగా సింక్ అయిన సమయం",
        hi = "ऑटो-सिंक चालू करें और पिछले सिंक की स्थिति"
    )
    val settingsDriveBackupActiveTitle = L(
        en = "Drive Backup Active",
        te = "డ్రైవ్ బ్యాకప్ సక్రియంగా ఉంది",
        hi = "ड्राइव बैकअप चालू है"
    )
    val settingsDriveBackupActiveDesc = L(
        en = "Syncing to admin-managed workspace",
        te = "నిర్వాహకుని వర్క్‌స్పేస్‌కు సమకాలీకరిస్తోంది",
        hi = "एडमिन के वर्कस्पेस में सिंक हो रहा है"
    )
    val settingsDriveBackupPendingTitle = L(
        en = "Drive Backup Pending",
        te = "డ్రైవ్ బ్యాకప్ పెండింగ్‌లో ఉంది",
        hi = "ड्राइव बैकअप बाकी है"
    )
    val settingsDriveBackupPendingDesc = L(
        en = "Awaiting admin setup — tap to send reminder",
        te = "నిర్వాహకుని సెటప్ కోసం వేచి ఉంది — రిమైండర్ పంపడానికి నొక్కండి",
        hi = "एडमिन के सेटअप का इंतज़ार — याद दिलाने के लिए टैप करें"
    )
    val settingsDriveBackupRequestTitle = L(
        en = "Request Drive Backup",
        te = "డ్రైవ్ బ్యాకప్ అభ్యర్థించు",
        hi = "ड्राइव बैकअप का अनुरोध करें"
    )
    val settingsDriveBackupRequestDesc = L(
        en = "Tap to request cloud backup from admin",
        te = "నిర్వాహకునిచే క్లౌడ్ బ్యాకప్ కోసం నొక్కండి",
        hi = "एडमिन से क्लाउड बैकअप माँगने के लिए टैप करें"
    )

    val settingsSectionSupport = L(
        en = "SUPPORT",
        te = "మద్దతు",
        hi = "सहायता"
    )
    val settingsHelpSupportTitle = L(
        en = "Help & Support",
        te = "సహాయం & మద్దతు",
        hi = "मदद और सहायता"
    )
    val settingsHelpSupportDesc = L(
        en = "Report issues, ask for help or request features",
        te = "సమస్యలు నివేదన, సహాయం కోరు, కొత్త సదుపాయాల కోసం అడగు",
        hi = "समस्या बताएँ, मदद माँगें या नई सुविधा का अनुरोध करें"
    )

    // ─────────────────────────────────────────────────────────────────
    // PRODUCTS MENU SCREEN
    // ─────────────────────────────────────────────────────────────────

    val productsMenuToolbarTitle = L(
        en = "Items / Products",
        te = "సరకులు / ఉత్పత్తులు",
        hi = "सामान / उत्पाद"
    )
    val productsMenuSectionDisplay = L(
        en = "DISPLAY",
        te = "చూపు క్రమం",
        hi = "दिखावट"
    )
    val productsMenuOrderTitle = L(
        en = "Product Display Order",
        te = "సరకుల పట్టీ క్రమం",
        hi = "उत्पाद दिखने का क्रम"
    )
    val productsMenuOrderDesc = L(
        en = "Set the order products appear in Daily Stock",
        te = "రోజువారీ స్టాక్‌లో సరకులు కనిపించే క్రమాన్ని నిర్ణయించు",
        hi = "दैनिक स्टॉक में उत्पाद किस क्रम में दिखें, तय करें"
    )
    val productsMenuSectionStock = L(
        en = "STOCK SETUP",
        te = "నిల్వ ఏర్పాటు",
        hi = "स्टॉक सेटअप"
    )
    val productsMenuStockTitle = L(
        en = "Opening Stock Setup",
        te = "ప్రారంభ నిల్వల ఏర్పాటు",
        hi = "शुरुआती स्टॉक सेटअप"
    )
    val productsMenuStockDesc = L(
        en = "Set initial stock quantities for a new period",
        te = "కొత్త కాలానికి ప్రారంభ నిల్వ రాశులు నిర్ణయించు",
        hi = "नई अवधि के लिए शुरुआती स्टॉक मात्रा तय करें"
    )
    val productsMenuSectionMaster = L(
        en = "MASTER DATA",
        te = "మాస్టర్ డేటా",
        hi = "मास्टर डेटा"
    )
    val productsMenuMasterTitle = L(
        en = "Product Master Data",
        te = "సరకుల మాస్టర్ డేటా",
        hi = "उत्पाद मास्टर डेटा"
    )
    val productsMenuMasterDesc = L(
        en = "Product codes, sizes and pricing",
        te = "సరకుల కోడ్‌లు, సైజులు మరియు ధరలు",
        hi = "उत्पाद कोड, साइज़ और दाम"
    )
    val productListToolbarTitle = L(
        en = "Product Master Data",
        te = "సరకుల మాస్టర్ డేటా",
        hi = "उत्पाद मास्टर डेटा"
    )
    val purchasesToolbarTitle = L(
        en = "Purchases",
        te = "కొనుగోళ్లు",
        hi = "खरीद"
    )
    val purchasesSelectMode = L(
        en = "Select Purchases",
        te = "కొనుగోళ్లు ఎంచుకోండి",
        hi = "खरीद चुनें"
    )
    val productsMenuSectionCloud = L(
        en = "CLOUD UPDATE",
        te = "క్లౌడ్ నవీకరణ",
        hi = "क्लाउड अपडेट"
    )
    val productsMenuDownloadTitle = L(
        en = "Download Standard Product List",
        te = "స్టాండర్డ్ సరకుల జాబితా డౌన్‌లోడ్",
        hi = "स्टैंडर्ड उत्पाद सूची डाउनलोड करें"
    )
    val productsMenuDownloadDesc = L(
        en = "Import admin's standard product list as a starting point",
        te = "అడ్మిన్ స్టాండర్డ్ జాబితాను ప్రారంభ బిందువుగా దిగుమతి చేయండి",
        hi = "शुरुआत के लिए एडमिन की स्टैंडर्ड उत्पाद सूची आयात करें"
    )

    // ─────────────────────────────────────────────────────────────────
    // REPORTS SCREEN
    // ─────────────────────────────────────────────────────────────────

    val reportsToolbarTitle = L(
        en = "Reports",
        te = "రిపోర్టులు/నివేదికలు",
        hi = "रिपोर्ट"
    )
    val reportsSectionDaily = L(
        en = "DAILY REPORTS",
        te = "రోజువారీ నివేదికలు",
        hi = "दैनिक रिपोर्ट"
    )
    val reportsDailySheetTitle = L(
        en = "Daily Stock Sheet",
        te = "రోజువారీ స్టాక్ షీట్",
        hi = "दैनिक स्टॉक शीट"
    )
    val reportsDailySheetDesc = L(
        en = "OB · PQ · SQ · CB for all products on a date",
        te = "తేదీ ప్రకారము, సరకుల ప్రారంభ OB · కొనుగోలు PQ · అమ్మకం SQ · ముగింపు CB రాశి వివరము",
        hi = "एक तारीख पर सभी उत्पादों के OB · PQ · SQ · CB"
    )
    val reportsMonthlySaleTitle = L(
        en = "Monthly Sale Data",
        te = "నెలవారీ అమ్మకాల వివరము",
        hi = "मासिक बिक्री डेटा"
    )
    val reportsMonthlySaleDesc = L(
        en = "Day-end totals · UPI receipts · Expenses · Cash deposit",
        te = "రోజుచివర్న వచ్చిన మొత్తం వివరాలు · UPI బ్యాంకు ద్వారా · ఖర్చులు · నగదు జమ",
        hi = "दिन के अंत का जोड़ · UPI प्राप्ति · खर्च · नकद जमा"
    )
    val reportsQuickSaleTitle = L(
        en = "Quick Sale Check",
        te = "శీఘ్ర అమ్మకాల తనిఖీ",
        hi = "त्वरित बिक्री जाँच"
    )
    val reportsQuickSaleDesc = L(
        en = "Scratchpad OB · PQ · CB — not linked to saved data",
        te = "తాత్కాలిక OB · PQ · CB లెక్క — భద్రపరచిన డేటాతో సంబంధం లేదు",
        hi = "कच्चा हिसाब OB · PQ · CB — सहेजे गए डेटा से नहीं जुड़ा"
    )
    val reportsClosingBalancesTitle = L(
        en = "Closing Balances",
        te = "ముగింపు నిల్వలు CB",
        hi = "क्लोज़िंग बैलेंस CB"
    )
    val reportsClosingBalancesDesc = L(
        en = "End-of-day stock balance by product and size",
        te = "రోజుచివర్న మిగిలిన నిల్వ వివరము, బ్రాండ్/ సైజు వారీ వర్గీకరణ",
        hi = "दिन के अंत का स्टॉक, उत्पाद और साइज़ के अनुसार"
    )
    val reportsBrandWiseTitle = L(
        en = "Daily Brand Wise A/c",
        te = "రోజువారీ బ్రాండ్ వారీ వర్గీకరణ లెక్క",
        hi = "दैनिक ब्रांड-वार खाता"
    )
    val reportsBrandWiseDesc = L(
        en = "Form R2 — all brands, grouped by type",
        te = "ఫారం R2 — అన్ని బ్రాండ్ల అమ్మకాలు రకాల వారీగా వర్గీకరణ",
        hi = "फ़ॉर्म R2 — सभी ब्रांड, प्रकार के अनुसार"
    )
    val reportsSaleSummaryTitle = L(
        en = "Daily Sale Summary",
        te = "రోజువారీ అమ్మకాల సారాంశం",
        hi = "दैनिक बिक्री सारांश"
    )
    val reportsSaleSummaryDesc = L(
        en = "OB · Receipts · CB · Sale for IML / Beer / RTD",
        te = "IML / బీర్ / RTD — ప్రారంభ నిల్వ · వచ్చిన సరుకు · ముగింపు నిల్వ · అమ్మకం",
        hi = "IML / बीयर / RTD के लिए OB · प्राप्ति · CB · बिक्री"
    )
    val reportsSectionPeriod = L(
        en = "PERIOD REPORTS",
        te = "కాల వ్యవధి నివేదికలు",
        hi = "अवधि रिपोर्ट"
    )
    val reportsPurchaseReportTitle = L(
        en = "Purchase Report",
        te = "కొనుగోలు నివేదిక",
        hi = "खरीद रिपोर्ट"
    )
    val reportsPurchaseReportDesc = L(
        en = "Purchases by product with daily breakdown for a period",
        te = "కాల వ్యవధిలో సరకుల వారీగా కొనుగోళ్ల వివరము",
        hi = "अवधि में उत्पाद-वार खरीद, रोज़ के ब्योरे के साथ"
    )
    val reportsSectionMonthly = L(
        en = "MONTHLY REPORTS",
        te = "నెలవారీ రిపోర్టులు/నివేదికలు",
        hi = "मासिक रिपोर्ट"
    )
    val reportsMonthlyPurchasesTitle = L(
        en = "Monthly Stock Purchases",
        te = "నెలవారీ స్టాక్ కొనుగోళ్ల వివరం",
        hi = "मासिक स्टॉक खरीद"
    )
    val reportsMonthlyPurchasesDesc = L(
        en = "Purchase totals by product per month",
        te = "నెలవారీ బ్రాండ్ వారీగా కొనుగోలు వివరము",
        hi = "हर महीने उत्पाद-वार खरीद का जोड़"
    )
    val reportsViewButton = L(
        en = "View Report",
        te = "రిపోర్టు చూడండి",
        hi = "रिपोर्ट देखें"
    )
    val reportsBrowseMonthsButton = L(
        en = "Browse Months",
        te = "నెలలు చూడండి",
        hi = "महीने देखें"
    )
    val reportsSalesMarginTitle = L(
        en = "Sales & Profit Margin",
        te = "అమ్మకాలు & లాభం వివరము",
        hi = "बिक्री और मुनाफ़ा"
    )
    val reportsSalesMarginDesc = L(
        en = "Sale qty · Sale price · Buy price · Margin % for a period",
        te = "కాల వ్యవధిలో అమ్మకాలు · అమ్మకపు ధర · కొనుగోలు ధర · లాభం శాతం",
        hi = "अवधि में बिक्री मात्रा · बिक्री दाम · खरीद दाम · मुनाफ़ा %"
    )
    val settingsSizeNamesTitle = L(
        en = "Bottle Size Names",
        te = "బాటిల్ సైజు పేర్లు",
        hi = "बोतल साइज़ के नाम"
    )
    val settingsSizeNamesDesc = L(
        en = "Shown as",
        te = "ఇలా కనిపిస్తాయి",
        hi = "ऐसे दिखते हैं"
    )
    val sizeNamesPresets = L(
        en = "Tap a set to use it:",
        te = "ఒక సెట్‌ను ఎంచుకోండి:",
        hi = "इस्तेमाल के लिए एक सेट चुनें:"
    )
    val sizeNamesOwn = L(
        en = "Or type your own names:",
        te = "లేదా మీ సొంత పేర్లు టైప్ చేయండి:",
        hi = "या अपने नाम लिखें:"
    )
    val sizeNamesNote = L(
        en = "Used on screens, reports and printouts on this phone. Excel files keep QQ, PP, NN and DD.",
        te = "ఈ ఫోన్‌లోని స్క్రీన్‌లు, రిపోర్టులు, ప్రింట్‌లలో కనిపిస్తాయి. Excel ఫైళ్లలో QQ, PP, NN, DD అలాగే ఉంటాయి.",
        hi = "इस फ़ोन की स्क्रीन, रिपोर्ट और प्रिंट में दिखते हैं। Excel फ़ाइलों में QQ, PP, NN और DD ही रहते हैं।"
    )
    val sizeNamesDuplicate = L(
        en = "Each size needs a different name.",
        te = "ప్రతి సైజుకు వేరే పేరు ఉండాలి.",
        hi = "हर साइज़ का नाम अलग होना चाहिए।"
    )
    val addLitreSizes = L(
        en = "Add 1000 / 500 / 250 ml",
        te = "1000 / 500 / 250 ml చేర్చు",
        hi = "1000 / 500 / 250 ml जोड़ें"
    )
    val addLitreNote = L(
        en = "Leave a size blank if this brand does not sell it.",
        te = "ఈ బ్రాండ్‌లో లేని సైజును ఖాళీగా వదిలేయండి.",
        hi = "जो साइज़ यह ब्रांड नहीं बेचता, उसे खाली छोड़ दें।"
    )
    val addLitreNeedsPrice = L(
        en = "Enter the sale price of at least one size.",
        te = "కనీసం ఒక సైజు అమ్మకం ధర ఇవ్వండి.",
        hi = "कम से कम एक साइज़ का बिक्री दाम भरें।"
    )
    val reportsShowRates = L(
        en = "Show sale rates",
        te = "అమ్మకం ధరలు చూపించు",
        hi = "बिक्री दर दिखाएँ"
    )
    val reportsIncludeZero = L(
        en = "Include products with zero activity",
        te = "అమ్మకాలు లేని సరకులను కూడా చేర్చు",
        hi = "बिना लेन-देन वाले उत्पाद भी शामिल करें"
    )
    val reportsBusinessInfoNote = L(
        en = "Business name and owner details from Settings \u2192 Business Info appear as report headers on all reports.",
        te = "Settings \u2192 Business Info లో నమోదు చేసిన వ్యాపారం పేరు మరియు యజమాని వివరాలు అన్ని రిపోర్టులలో శీర్షికగా కనిపిస్తాయి.",
        hi = "Settings → Business Info में भरा व्यवसाय का नाम और मालिक का विवरण सभी रिपोर्ट के शीर्षक में दिखता है।"
    )
    val businessInfoGuidanceNote = L(
        en = "Details saved here appear as the business header on all reports and on the Home screen.",
        te = "ఇక్కడ నమోదు చేసిన వివరాలు అన్ని రిపోర్టులలో మరియు హోమ్ స్క్రీన్‌లో వ్యాపారం శీర్షికగా కనిపిస్తాయి.",
        hi = "यहाँ सहेजी जानकारी सभी रिपोर्ट और होम स्क्रीन पर व्यवसाय के शीर्षक के रूप में दिखती है।"
    )
    val onboardingActionSetUp = L(en = "Set Up", te = "సెటప్", hi = "सेटअप")
    val onboardingActionDownload = L(en = "Download", te = "దిగుమతి", hi = "डाउनलोड")
    val onboardingActionLoad = L(en = "Load", te = "లోడ్", hi = "लोड")
    val onboardingActionEnter = L(en = "Enter", te = "ఎంటర్", hi = "भरें")
    val settingsThemeTitle = L(en = "Light / Dark Theme", te = "లైట్ / డార్క్ థీమ్", hi = "लाइट / डार्क थीम")
    val themeSystem = L(en = "Same as phone", te = "ఫోన్ సెట్టింగ్ ప్రకారం", hi = "फ़ोन की सेटिंग जैसा")
    val themeLight = L(en = "Light", te = "లైట్", hi = "लाइट")
    val themeDark = L(en = "Dark", te = "డార్క్", hi = "डार्क")

    // ─────────────────────────────────────────────────────────────────
    // DAILY STOCK SCREEN
    // ─────────────────────────────────────────────────────────────────

    val dailyCbEntryHint = L(
        en = "Tap to edit Closing Balances",
        te = "ముగింపు నిల్వలు నమోదు చేయడానికి ఇక్కడ నొక్కండి",
        hi = "क्लोज़िंग बैलेंस भरने के लिए यहाँ दबाएँ"
    )
    val dailyZeroStockHidden = L(
        en = "{n} products with no stock are hidden. Tap to show.",
        te = "నిల్వ లేని {n} సరకులు దాచబడ్డాయి. చూపించడానికి నొక్కండి.",
        hi = "बिना स्टॉक वाले {n} उत्पाद छिपे हैं। दिखाने के लिए दबाएँ।"
    )
    val dailyZeroStockShown = L(
        en = "{n} products have no stock. Tap to hide them from this list.",
        te = "{n} సరకులకు నిల్వ లేదు. ఈ జాబితాలో దాచడానికి నొక్కండి.",
        hi = "{n} उत्पादों का स्टॉक नहीं है। इस सूची से छिपाने के लिए दबाएँ।"
    )
    val dailyReconAutoSaved = L(
        en = "Day-end values saved",
        te = "రోజు ముగింపు వివరాలు సేవ్ అయ్యాయి",
        hi = "दिन के अंत का विवरण सेव हो गया"
    )
    val deactivateBlockedTitle = L(
        en = "Cannot Deactivate",
        te = "నిష్క్రియం చేయలేరు",
        hi = "निष्क्रिय नहीं कर सकते"
    )
    val deactivateBlockedMessage = L(
        en = "\"{name}\" has past stock entries. Deactivating it would remove it from past reports.\n\n" +
            "To shorten the Daily Stock list, open Daily Stock and choose \u22ee \u2192 Hide Products With No Stock.",
        te = "\"{name}\" కు గత స్టాక్ నమోదులు ఉన్నాయి. నిష్క్రియం చేస్తే గత రిపోర్టులలో ఇది కనిపించదు.\n\n" +
            "Daily Stock జాబితాను తగ్గించడానికి, అక్కడ \u22ee \u2192 Hide Products With No Stock ఎంచుకోండి.",
        hi = "\"{name}\" की पुरानी स्टॉक एंट्री हैं। निष्क्रिय करने पर यह पुरानी रिपोर्ट में नहीं दिखेगा।\n\n" +
            "Daily Stock की सूची छोटी करने के लिए, वहाँ \u22ee \u2192 Hide Products With No Stock चुनें।"
    )
    val dailyEditProductTitle = L(
        en = "Edit this product?",
        te = "ఈ సరకును మార్చాలా?",
        hi = "यह उत्पाद बदलें?"
    )
    val dailyEditProductMessage = L(
        en = "{name}\n\nChanges to its name or prices are saved in the Product Master and apply across the app.",
        te = "{name}\n\nపేరు లేదా ధరల మార్పులు Product Master లో సేవ్ అవుతాయి, యాప్ అంతటా వర్తిస్తాయి.",
        hi = "{name}\n\nनाम या दाम के बदलाव Product Master में सेव होते हैं और पूरे ऐप में लागू होते हैं।"
    )
    val dailyEditProductYes = L(en = "Edit", te = "మార్చు", hi = "बदलें")
    val dailyEditProductNo = L(en = "Cancel", te = "రద్దు", hi = "रद्द करें")
    val dailySuggestHideTitle = L(
        en = "Shorten this list?",
        te = "ఈ జాబితాను తగ్గించాలా?",
        hi = "यह सूची छोटी करें?"
    )
    val dailySuggestHideMessage = L(
        en = "{n} products have no stock. Hide them from Daily Stock?\n\n" +
            "They stay active and in all reports, and show again when you purchase them. " +
            "You can show them any time from \u22ee or the end of the list.",
        te = "{n} సరకులకు నిల్వ లేదు. వాటిని Daily Stock జాబితాలో దాచాలా?\n\n" +
            "అవి యాక్టివ్‌గానే ఉంటాయి, అన్ని రిపోర్టులలో ఉంటాయి, కొనుగోలు చేసినప్పుడు మళ్లీ కనిపిస్తాయి. " +
            "\u22ee మెనూ లేదా జాబితా చివర నుండి ఎప్పుడైనా చూపించవచ్చు.",
        hi = "{n} उत्पादों का स्टॉक नहीं है। उन्हें Daily Stock की सूची से छिपाएँ?\n\n" +
            "वे सक्रिय रहेंगे और सभी रिपोर्ट में रहेंगे, और खरीदने पर फिर दिखेंगे। " +
            "\u22ee मेनू या सूची के अंत से उन्हें कभी भी दिखा सकते हैं।"
    )
    val dailySuggestHideYes = L(en = "Hide them", te = "దాచు", hi = "छिपाएँ")
    val dailySuggestHideNo = L(en = "Not now", te = "ఇప్పుడు వద్దు", hi = "अभी नहीं")
}
