package com.simhadri.winentry.utils

/**
 * Central translation table.
 *
 * To add a new language (e.g. Hindi):
 *   1. Add  `val hi: String = en`  to the L data class
 *   2. Add  `Lang.HI -> hi`        to L.get()
 *   3. Add  `HI("हिन्दी")`         to the Lang enum
 *   4. Fill in the `hi` values for each entry below
 *
 * To correct a translation: just edit the relevant `te = "..."` value here.
 */
object AppStrings {

    enum class Lang(val displayName: String) {
        EN("English"),
        TE("తెలుగు"),
        // HI("हिन्दी"),   ← add next language here
    }

    data class L(
        val en: String,
        val te: String = en,
        // val hi: String = en,   ← add next language here
    ) {
        fun get(lang: Lang): String = when (lang) {
            Lang.EN -> en
            Lang.TE -> te
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // HOME SCREEN
    // ─────────────────────────────────────────────────────────────────

    val homeWelcome = L(
        en = "Select a module to begin",
        te = "ఒక విభాగాన్ని ఎంచుకొని ప్రారంభించు"
    )
    val homeDailyStockTitle = L(
        en = "Daily Closing Stock Entry",
        te = "రోజువారీ ముగింపు స్టాక్ నమోదు"
    )
    val homeDailyStockDesc = L(
        en = "Enter Closing Balance, log purchases, commit sales & expenses",
        te = "ముగింపు నిల్వలు నమోదు · కొనుగోళ్లు ప్రాంభ నిల్వల చేర్పు · అమ్మకం, జమ, ఖర్చుల నిర్ధారణ"
    )
    val homePurchasesTitle = L(
        en = "Purchases",
        te = "కొనుగోళ్లు"
    )
    val homePurchasesDesc = L(
        en = "Log supplier invoices — box quantities and unit prices per brand",
        te = "కొనుగోళ్ల వివరాలు (పెట్టెల, విడి సరకుల సంఖ్య, ధర), సరఫరాదారు,రవాణా అనుమతి వివరము"
    )
    val homeReportsTitle = L(
        en = "Reports",
        te = "రిపోర్టులు / నివేదికలు"
    )
    val homeReportsDesc = L(
        en = "Daily Stock sheets, Monthly summaries and Excel exports",
        te = "రోజువారీ స్టాక్ షీట్లు, నెలవారీ సారాంశం మరియు Excel కు మార్పు"
    )
    val homeProductsTitle = L(
        en = "Items/ Products",
        te = "సరకులు / ఉత్పత్తులు"
    )
    val homeProductsDesc = L(
        en = "Display order, opening stock setup and master data",
        te = "సరకులు పట్టీ కనిపించే క్రమం,  ప్రారంభ నిల్వల ఏర్పాటు, సరకుల మాస్టర్ డేటా"
    )
    val homeSettingsTitle = L(
        en = "Settings",
        te = "సెట్టింగులు/ ఎంపికలు"
    )
    val homeSettingsDesc = L(
        en = "Business info, sync settings and support",
        te = "వ్యాపార వివరములు, సింక్ సెట్టింగులు మరియు మద్దతు"
    )

    // ─────────────────────────────────────────────────────────────────
    // IN-HOUSE PROMO CARD (own apps only — see HouseAds.kt)
    // ─────────────────────────────────────────────────────────────────

    val houseAdSection = L(en = "Explore other apps from Simhadri Systems", te = "సింహాద్రి సిస్టమ్స్ వారి ఇతర యాప్‌లు చూడండి")
    val houseAdClose = L(en = "Hide for 7 days", te = "7 రోజులు కనిపించకు")
    val houseAdHidden = L(
        en = "Hidden for 7 days. It stays in Settings.",
        te = "7 రోజుల వరకు కనిపించదు. సెట్టింగులలో చూడవచ్చు."
    )
    val houseAdUndo = L(en = "Undo", te = "రద్దు")
    val houseAdSudokuHeadline = L(en = "eSudoku - Classic Sudoku")
    val houseAdSudokuBody = L(
        en = "Free offline puzzles, 6 difficulty levels, 500-level Journey, daily challenges.",
        te = "ఉచిత ఆఫ్‌లైన్ పజిల్స్, 6 కఠినత్వ స్థాయిలు, 500 స్థాయిల జర్నీ, రోజువారీ సవాళ్లు."
    )
    val houseAdSudokuCta = L(en = "Play", te = "ఆడండి")
    val houseAdExpenseHeadline = L(en = "Expense Tracker - Daily Sales")
    val houseAdExpenseBody = L(
        en = "Record daily expenses and sales, cash reconciliation, reports and backups.",
        te = "రోజువారీ ఖర్చులు, అమ్మకాలు, నగదు సరిపోల్చు, నివేదికలు మరియు బ్యాకప్‌లు."
    )
    val houseAdExpenseCta = L(en = "Learn more", te = "మరింత తెలుసుకోండి")
    val houseAdCalcHeadline = L(en = "Win eCalc - Counter Calculator")
    val houseAdCalcBody = L(
        en = "Counter calculator easy for billing and daily totals.",
        te = "కౌంటర్ కాలిక్యులేటర్ - సులభ బిల్లింగ్ మరియు రోజువారీ లెక్కలకు."
    )
    val houseAdInstallCta = L(en = "Install", te = "ఇన్‌స్టాల్")

    // ─────────────────────────────────────────────────────────────────
    // ONBOARDING DIALOG
    // ─────────────────────────────────────────────────────────────────

    val onboardingCardTitle = L(
        en = "Getting Started",
        te = "ప్రారంభం"
    )
    val onboardingCardDesc = L(
        en = "Tap to complete setup before using the app",
        te = "వాడేముందు  యాప్ ను  సిద్ధం చేయడానికి నొక్కండి"
    )
    val onboardingTitle = L(
        en = "Getting Started with WinEntry",
        te = "విన్‌ఎంట్రీ ప్రాంభించేందుకు"
    )
    val onboardingWelcome = L(
        en = "Welcome to WinEntry App",
        te = "విన్‌ఎంట్రీ యాప్‌కు స్వాగతం"
    )
    val onboardingDesc = L(
        en = "Before you begin daily transactions, set up your Products and Opening Balance data.\n\n" +
             "For a quick start, import the Product Master List from the cloud — you can customize it later to match your business needs.\n\n" +
             "You may also import sample Opening Stock and Transaction data to explore app features and practice using the app.",
        te = "రోజువారీ లావాదేవీలను ప్రారంభించే ముందు, ప్రోడక్ట్స్ మరియు ప్రారంభ నిల్వ డేటాను నింపాలి.\n\n" +
             "త్వరగా ప్రారంభించేందుకు, క్లౌడ్ నుండి ప్రొడక్ట్ మాస్టర్ జాబితాను దిగుమతి చేసుకోవచ్చు — తర్వాత మీ వ్యాపార అవసరాలకు అనుగుణంగా మార్చుకోవచ్చు.\n\n" +
             "యాప్ ఫీచర్లను తెలుసుకోవడానికి మరియు అభ్యాసం చేయడానికి నమూనా ఓపెనింగ్ స్టాక్ మరియు ట్రాన్సాక్షన్ డేటాను కూడా దిగుమతి చేసుకోవచ్చు."
    )
    val onboardingChecklist = L(
        en = "Setup Checklist",
        te = "సెటప్ చెక్‌లిస్ట్"
    )
    val onboardingStep1 = L(
        en = "Set Up Business Information",
        te = "వ్యాపార వివరాలు నమోదు"
    )
    val onboardingStep2 = L(
        en = "Import Product List",
        te = "ప్రొడక్ట్ జాబితా దిగుమతి"
    )
    val onboardingStep3 = L(
        en = "Import Sample / Test Data (Optional)",
        te = "నమూనా డేటా దిగుమతి (ఐచ్ఛికం)"
    )
    val onboardingStep4 = L(
        en = "Setup Opening Stock (manual)",
        te = "ఓపెనింగ్ స్టాక్ సెటప్ (స్వయంగా)"
    )
    val onboardingUserGuideNote = L(
        en = "Read the User Guide for a better understanding of the app.",
        te = "యాప్‌ను బాగా అర్థం చేసుకోవడానికి వినియోగదారు గైడ్ చదవండి."
    )
    val onboardingUserGuideBtn = L(
        en = "Open Guide",
        te = "గైడ్ తెరవు"
    )

    // ─────────────────────────────────────────────────────────────────
    // SETTINGS SCREEN
    // ─────────────────────────────────────────────────────────────────

    val settingsToolbarTitle = L(
        en = "Settings",
        te = "సెట్టింగులు / ఎంపికలు"
    )
    val settingsSectionLanguage = L(
        en = "LANGUAGE",
        te = "భాష"
    )
    val settingsLanguageTitle = L(
        en = "App Language యాప్ భాష",
        te = "యాప్-భాష App Language"
    )
    val settingsLanguageDesc = L(
        en = "English / తెలుగు display",
        te = "English / తెలుగులో కనిపించు"
    )
    val settingsSectionBusiness = L(
        en = "BUSINESS",
        te = "వ్యాపారం"
    )
    val settingsBusinessInfoTitle = L(
        en = "Business Info",
        te = "వ్యాపార వివరములు"
    )
    val settingsBusinessInfoDesc = L(
        en = "Business name, address and tax details for reports",
        te = "వ్యాపారం పేరు, చిరునామా, పన్ను వివరాలు, మొదలైనవి"
    )
    val settingsSectionSync = L(
        en = "SYNC",
        te = "సింక్/సమకాలీకరణ"
    )
    val settingsSyncTitle = L(
        en = "Sync Settings",
        te = "సింక్ సెట్టింగులు"
    )
    val settingsSyncDesc = L(
        en = "Auto-sync enable and last sync status",
        te = "తనకుతాను సింక్ చేసే అనుమతి, చివరిగా సింక్ అయిన సమయం"
    )
    val settingsDriveBackupActiveTitle = L(
        en = "Drive Backup Active",
        te = "డ్రైవ్ బ్యాకప్ సక్రియంగా ఉంది"
    )
    val settingsDriveBackupActiveDesc = L(
        en = "Syncing to admin-managed workspace",
        te = "నిర్వాహకుని వర్క్‌స్పేస్‌కు సమకాలీకరిస్తోంది"
    )
    val settingsDriveBackupPendingTitle = L(
        en = "Drive Backup Pending",
        te = "డ్రైవ్ బ్యాకప్ పెండింగ్‌లో ఉంది"
    )
    val settingsDriveBackupPendingDesc = L(
        en = "Awaiting admin setup — tap to send reminder",
        te = "నిర్వాహకుని సెటప్ కోసం వేచి ఉంది — రిమైండర్ పంపడానికి నొక్కండి"
    )
    val settingsDriveBackupRequestTitle = L(
        en = "Request Drive Backup",
        te = "డ్రైవ్ బ్యాకప్ అభ్యర్థించు"
    )
    val settingsDriveBackupRequestDesc = L(
        en = "Tap to request cloud backup from admin",
        te = "నిర్వాహకునిచే క్లౌడ్ బ్యాకప్ కోసం నొక్కండి"
    )

    val settingsSectionSupport = L(
        en = "SUPPORT",
        te = "మద్దతు"
    )
    val settingsHelpSupportTitle = L(
        en = "Help & Support",
        te = "సహాయం & మద్దతు"
    )
    val settingsHelpSupportDesc = L(
        en = "Report issues, ask for help or request features",
        te = "సమస్యలు నివేదన, సహాయం కోరు, కొత్త సదుపాయాల కోసం అడగు"
    )

    // ─────────────────────────────────────────────────────────────────
    // PRODUCTS MENU SCREEN
    // ─────────────────────────────────────────────────────────────────

    val productsMenuToolbarTitle = L(
        en = "Items / Products",
        te = "సరకులు / ఉత్పత్తులు"
    )
    val productsMenuSectionDisplay = L(
        en = "DISPLAY",
        te = "చూపు క్రమం"
    )
    val productsMenuOrderTitle = L(
        en = "Product Display Order",
        te = "సరకుల పట్టీ క్రమం"
    )
    val productsMenuOrderDesc = L(
        en = "Set the order products appear in Daily Stock",
        te = "రోజువారీ స్టాక్‌లో సరకులు కనిపించే క్రమాన్ని నిర్ణయించు"
    )
    val productsMenuSectionStock = L(
        en = "STOCK SETUP",
        te = "నిల్వ ఏర్పాటు"
    )
    val productsMenuStockTitle = L(
        en = "Opening Stock Setup",
        te = "ప్రారంభ నిల్వల ఏర్పాటు"
    )
    val productsMenuStockDesc = L(
        en = "Set initial stock quantities for a new period",
        te = "కొత్త కాలానికి ప్రారంభ నిల్వ రాశులు నిర్ణయించు"
    )
    val productsMenuSectionMaster = L(
        en = "MASTER DATA",
        te = "మాస్టర్ డేటా"
    )
    val productsMenuMasterTitle = L(
        en = "Product Master Data",
        te = "సరకుల మాస్టర్ డేటా"
    )
    val productsMenuMasterDesc = L(
        en = "Product codes, sizes and pricing",
        te = "సరకుల కోడ్‌లు, సైజులు మరియు ధరలు"
    )
    val productListToolbarTitle = L(
        en = "Product Master Data",
        te = "సరకుల మాస్టర్ డేటా"
    )
    val purchasesToolbarTitle = L(
        en = "Purchases",
        te = "కొనుగోళ్లు"
    )
    val purchasesSelectMode = L(
        en = "Select Purchases",
        te = "కొనుగోళ్లు ఎంచుకోండి"
    )
    val productsMenuSectionCloud = L(
        en = "CLOUD UPDATE",
        te = "క్లౌడ్ నవీకరణ"
    )
    val productsMenuDownloadTitle = L(
        en = "Download Standard Product List",
        te = "స్టాండర్డ్ సరకుల జాబితా డౌన్‌లోడ్"
    )
    val productsMenuDownloadDesc = L(
        en = "Import admin's standard product list as a starting point",
        te = "అడ్మిన్ స్టాండర్డ్ జాబితాను ప్రారంభ బిందువుగా దిగుమతి చేయండి"
    )

    // ─────────────────────────────────────────────────────────────────
    // REPORTS SCREEN
    // ─────────────────────────────────────────────────────────────────

    val reportsToolbarTitle = L(
        en = "Reports",
        te = "రిపోర్టులు/నివేదికలు"
    )
    val reportsSectionDaily = L(
        en = "DAILY REPORTS",
        te = "రోజువారీ నివేదికలు"
    )
    val reportsDailySheetTitle = L(
        en = "Daily Stock Sheet",
        te = "రోజువారీ స్టాక్ షీట్"
    )
    val reportsDailySheetDesc = L(
        en = "OB · PQ · SQ · CB for all products on a date",
        te = "తేదీ ప్రకారము, సరకుల ప్రారంభ OB · కొనుగోలు PQ · అమ్మకం SQ · ముగింపు CB రాశి వివరము"
    )
    val reportsMonthlySaleTitle = L(
        en = "Monthly Sale Data",
        te = "నెలవారీ అమ్మకాల వివరము"
    )
    val reportsMonthlySaleDesc = L(
        en = "Day-end totals · UPI receipts · Expenses · Cash deposit",
        te = "రోజుచివర్న వచ్చిన మొత్తం వివరాలు · UPI బ్యాంకు ద్వారా · ఖర్చులు · నగదు జమ"
    )
    val reportsQuickSaleTitle = L(
        en = "Quick Sale Check",
        te = "శీఘ్ర అమ్మకాల తనిఖీ"
    )
    val reportsQuickSaleDesc = L(
        en = "Scratchpad OB · PQ · CB — not linked to saved data",
        te = "తాత్కాలిక OB · PQ · CB లెక్క — భద్రపరచిన డేటాతో సంబంధం లేదు"
    )
    val reportsClosingBalancesTitle = L(
        en = "Closing Balances",
        te = "ముగింపు నిల్వలు CB"
    )
    val reportsClosingBalancesDesc = L(
        en = "End-of-day stock balance by product and size",
        te = "రోజుచివర్న మిగిలిన నిల్వ వివరము, బ్రాండ్/ సైజు వారీ వర్గీకరణ"
    )
    val reportsBrandWiseTitle = L(
        en = "Daily Brand Wise A/c",
        te = "రోజువారీ బ్రాండ్ వారీ వర్గీకరణ లెక్క"
    )
    val reportsBrandWiseDesc = L(
        en = "Form R2 — all brands, grouped by type",
        te = "ఫారం R2 — అన్ని బ్రాండ్ల అమ్మకాలు రకాల వారీగా వర్గీకరణ"
    )
    val reportsSaleSummaryTitle = L(
        en = "Daily Sale Summary",
        te = "రోజువారీ అమ్మకాల సారాంశం"
    )
    val reportsSaleSummaryDesc = L(
        en = "OB · Receipts · CB · Sale for IML / Beer / RTD",
        te = "IML / బీర్ / RTD — ప్రారంభ నిల్వ · వచ్చిన సరుకు · ముగింపు నిల్వ · అమ్మకం"
    )
    val reportsSectionPeriod = L(
        en = "PERIOD REPORTS",
        te = "కాల వ్యవధి నివేదికలు"
    )
    val reportsPurchaseReportTitle = L(
        en = "Purchase Report",
        te = "కొనుగోలు నివేదిక"
    )
    val reportsPurchaseReportDesc = L(
        en = "Purchases by product with daily breakdown for a period",
        te = "కాల వ్యవధిలో సరకుల వారీగా కొనుగోళ్ల వివరము"
    )
    val reportsSectionMonthly = L(
        en = "MONTHLY REPORTS",
        te = "నెలవారీ రిపోర్టులు/నివేదికలు"
    )
    val reportsMonthlyPurchasesTitle = L(
        en = "Monthly Stock Purchases",
        te = "నెలవారీ స్టాక్ కొనుగోళ్ల వివరం"
    )
    val reportsMonthlyPurchasesDesc = L(
        en = "Purchase totals by product per month",
        te = "నెలవారీ బ్రాండ్ వారీగా కొనుగోలు వివరము"
    )
    val reportsViewButton = L(
        en = "View Report",
        te = "రిపోర్టు చూడండి"
    )
    val reportsBrowseMonthsButton = L(
        en = "Browse Months",
        te = "నెలలు చూడండి"
    )
    val reportsSalesMarginTitle = L(
        en = "Sales & Profit Margin",
        te = "అమ్మకాలు & లాభం వివరము"
    )
    val reportsSalesMarginDesc = L(
        en = "Sale qty · Sale price · Buy price · Margin % for a period",
        te = "కాల వ్యవధిలో అమ్మకాలు · అమ్మకపు ధర · కొనుగోలు ధర · లాభం శాతం"
    )
    val settingsSizeNamesTitle = L(
        en = "Bottle Size Names",
        te = "బాటిల్ సైజు పేర్లు"
    )
    val settingsSizeNamesDesc = L(
        en = "Shown as",
        te = "ఇలా కనిపిస్తాయి"
    )
    val sizeNamesPresets = L(
        en = "Tap a set to use it:",
        te = "ఒక సెట్‌ను ఎంచుకోండి:"
    )
    val sizeNamesOwn = L(
        en = "Or type your own names:",
        te = "లేదా మీ సొంత పేర్లు టైప్ చేయండి:"
    )
    val sizeNamesNote = L(
        en = "Used on screens, reports and printouts on this phone. Excel files keep QQ, PP, NN and DD.",
        te = "ఈ ఫోన్‌లోని స్క్రీన్‌లు, రిపోర్టులు, ప్రింట్‌లలో కనిపిస్తాయి. Excel ఫైళ్లలో QQ, PP, NN, DD అలాగే ఉంటాయి."
    )
    val sizeNamesDuplicate = L(
        en = "Each size needs a different name.",
        te = "ప్రతి సైజుకు వేరే పేరు ఉండాలి."
    )
    val addLitreSizes = L(
        en = "Add 1000 / 500 / 250 ml",
        te = "1000 / 500 / 250 ml చేర్చు"
    )
    val addLitreNote = L(
        en = "Leave a size blank if this brand does not sell it.",
        te = "ఈ బ్రాండ్‌లో లేని సైజును ఖాళీగా వదిలేయండి."
    )
    val addLitreNeedsPrice = L(
        en = "Enter the sale price of at least one size.",
        te = "కనీసం ఒక సైజు అమ్మకం ధర ఇవ్వండి."
    )
    val reportsShowRates = L(
        en = "Show sale rates",
        te = "అమ్మకం ధరలు చూపించు"
    )
    val reportsIncludeZero = L(
        en = "Include products with zero activity",
        te = "అమ్మకాలు లేని సరకులను కూడా చేర్చు"
    )
    val reportsBusinessInfoNote = L(
        en = "Business name and owner details from Settings \u2192 Business Info appear as report headers on all reports.",
        te = "Settings \u2192 Business Info లో నమోదు చేసిన వ్యాపారం పేరు మరియు యజమాని వివరాలు అన్ని రిపోర్టులలో శీర్షికగా కనిపిస్తాయి."
    )
    val businessInfoGuidanceNote = L(
        en = "Details saved here appear as the business header on all reports and on the Home screen.",
        te = "ఇక్కడ నమోదు చేసిన వివరాలు అన్ని రిపోర్టులలో మరియు హోమ్ స్క్రీన్‌లో వ్యాపారం శీర్షికగా కనిపిస్తాయి."
    )
}
