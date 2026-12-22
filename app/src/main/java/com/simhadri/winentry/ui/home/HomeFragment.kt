package com.simhadri.winentry.ui.home

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import android.content.Context
import android.content.res.ColorStateList
import androidx.activity.addCallback
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.simhadri.winentry.MainActivity
import com.simhadri.winentry.R
import com.simhadri.winentry.data.AppDatabase
import com.simhadri.winentry.sync.SyncCoordinator
import com.simhadri.winentry.databinding.FragmentHomeBinding
import com.simhadri.winentry.ui.auth.ErrorLogger
import com.simhadri.winentry.BuildConfig
import com.simhadri.winentry.ui.update.AppUpdateManager
import com.simhadri.winentry.utils.AppStrings
import com.simhadri.winentry.utils.HouseAds
import com.simhadri.winentry.utils.LangPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val onboardingViewModel: OnboardingViewModel by viewModels()

    private val updateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        // Forced update: dismissing the Play screen re-prompts instead of letting the user continue.
        if (result.resultCode != android.app.Activity.RESULT_OK && BuildConfig.FORCE_UPDATE) {
            updateCheckDoneThisSession = false
            checkForAppUpdate()
        }
    }

    companion object {
        // In-process cache — survives fragment recreation, cleared only when the
        // URL changes (different account) or the process is killed.
        private var cachedPhotoUrl: String? = null
        private var cachedPhotoBitmap: android.graphics.Bitmap? = null

        // Reset on process death — ensures update check fires once per cold start.
        private var updateCheckDoneThisSession = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.scrollView) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(bottom = bars.bottom, left = bars.left, right = bars.right)
            insets
        }

        setupSyncButtons()
        setupModuleCards()
        loadBusinessInfo()
        setupBackPressGuard()
        showTestDataHintIfNeeded()
        setupOnboardingCard()
        renderHouseAd = HouseAds.bind(binding.houseAd, viewLifecycleOwner) {
            setHouseAdVisible(false)
            val lang = LangPrefs.get(requireContext())
            Snackbar.make(binding.root, AppStrings.houseAdHidden.get(lang), Snackbar.LENGTH_LONG)
                .setAction(AppStrings.houseAdUndo.get(lang)) {
                    HouseAds.showOnHomeAgain(requireContext())
                    setHouseAdVisible(true)
                }
                .show()
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // GETTING STARTED CARD
    // ═══════════════════════════════════════════════════════════════

    private fun setupOnboardingCard() {
        binding.cardGettingStarted.setOnClickListener {
            OnboardingDialogFragment().show(childFragmentManager, "onboarding")
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                onboardingViewModel.state.collect { state ->
                    renderOnboardingState(state)
                }
            }
        }
    }

    private fun renderOnboardingState(state: OnboardingState) {
        if (_binding == null) return
        binding.cardGettingStarted.visibility =
            if (state.shouldShow) View.VISIBLE else View.GONE
        if (state.requiredDone && !state.isDismissed) {
            onboardingViewModel.dismissCard()
            Snackbar.make(
                binding.root,
                "Trial setup complete — you're all set!",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // IN-APP UPDATE CHECK
    // ═══════════════════════════════════════════════════════════════

    private fun checkForAppUpdate() {
        viewLifecycleOwner.lifecycleScope.launch {
            val updater = AppUpdateManager(requireActivity())
            if (updateCheckDoneThisSession) {
                updater.resumeInProgressUpdate(updateLauncher)
            } else {
                updateCheckDoneThisSession = true
                updater.checkForUpdates(updateLauncher)
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // TEST DATA HINT — shown once when no daily stock data exists
    // ═══════════════════════════════════════════════════════════════

    private fun showTestDataHintIfNeeded() {
        val ctx = context ?: return
        val prefs = ctx.getSharedPreferences("inventory_prefs", android.content.Context.MODE_PRIVATE)
        if (prefs.getBoolean("test_data_hint_shown", false)) return
        val db = AppDatabase.getInstance(ctx)
        viewLifecycleOwner.lifecycleScope.launch {
            val hasData = withContext(Dispatchers.IO) {
                db.dailyStockDao().getEarliestCommittedDate() != null
            }
            if (!hasData) {
                if (_binding == null) return@launch
                prefs.edit().putBoolean("test_data_hint_shown", true).apply()
                Snackbar.make(
                    binding.root,
                    "No stock data found. Load sample data: Settings → Help & Support → Import Test Data",
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // SYNC BUTTONS - In Home screen header
    // ═══════════════════════════════════════════════════════════════

    private fun setupSyncButtons() {
        binding.btnSync.setOnClickListener {
            (activity as? MainActivity)?.performSyncPublic()
        }

        binding.btnMenu.setOnClickListener { view ->
            showSyncMenu(view)
        }
    }

    private fun showSyncMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        popup.menuInflater.inflate(R.menu.main_menu, popup.menu)

        // Remove the toolbar sync action — we have a dedicated sync button
        popup.menu.removeItem(R.id.action_sync)

        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            popup.menu.findItem(R.id.action_sign_in)?.isVisible = false
            popup.menu.findItem(R.id.action_account)?.apply {
                isVisible = true
                title = user.email ?: "My Account"
            }
            popup.menu.findItem(R.id.action_sign_out)?.isVisible = true
        } else {
            popup.menu.findItem(R.id.action_sign_in)?.isVisible = true
            popup.menu.findItem(R.id.action_account)?.isVisible = false
            popup.menu.findItem(R.id.action_sign_out)?.isVisible = false
        }

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_sign_in -> {
                    (activity as? MainActivity)?.signInToGooglePublic()
                    true
                }
                R.id.action_account -> {
                    (activity as? MainActivity)?.showAccountInfoPublic()
                    true
                }
                R.id.action_sign_out -> {
                    (activity as? MainActivity)?.showSignOutConfirmationPublic()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun setupModuleCards() {
        binding.cardDailyStock.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_dailyStock)
        }
        binding.cardPurchases.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_purchases)
        }
        binding.cardReports.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_reports)
        }
        binding.cardProducts.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_products)
        }
        binding.cardSettings.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_settings)
        }
    }

    private fun setupBackPressGuard() {
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Exit App")
                .setMessage("Are you sure you want to exit?")
                .setPositiveButton("Exit") { _, _ ->
                    requireActivity().finishAffinity()
                }
                .setNegativeButton("Cancel", null)
                .setCancelable(true)
                .show()
        }
    }

    private var renderHouseAd: (() -> Unit)? = null

    private fun setHouseAdVisible(visible: Boolean) {
        if (_binding == null) return
        val v = if (visible) View.VISIBLE else View.GONE
        binding.textHouseAdSection.visibility = v
        binding.houseAd.root.visibility = v
    }

    override fun onResume() {
        super.onResume()
        applyLanguage()
        loadBusinessInfo()
        refreshProfileButton()
        refreshSyncStatus()
        onboardingViewModel.refresh()
        checkForAppUpdate()
        setHouseAdVisible(!HouseAds.isHiddenOnHome(requireContext()))
        renderHouseAd?.invoke()
    }

    private fun applyLanguage() {
        val lang = LangPrefs.get(requireContext())
        val te = lang == AppStrings.Lang.TE
        val titleSp = if (te) 19f else 17f
        val descSp  = if (te) 11f else 13f

        binding.textWelcome.text              = AppStrings.homeWelcome.get(lang)
        // Always English plus the second language (Telugu by default, Hindi when chosen).
        val second = if (lang == AppStrings.Lang.HI) AppStrings.Lang.HI else AppStrings.Lang.TE
        binding.textGettingStartedTitle.text  = "Getting Started  ·  " + AppStrings.onboardingCardTitle.get(second)
        binding.textGettingStartedDesc.text   = "Tap to complete setup  ·  " + AppStrings.gettingStartedTap.get(second)
        binding.textDailyStockTitle.text      = AppStrings.homeDailyStockTitle.get(lang)
        binding.textDailyStockDesc.text       = AppStrings.homeDailyStockDesc.get(lang)
        binding.textPurchasesTitle.text       = AppStrings.homePurchasesTitle.get(lang)
        binding.textPurchasesDesc.text        = AppStrings.homePurchasesDesc.get(lang)
        binding.textReportsTitle.text         = AppStrings.homeReportsTitle.get(lang)
        binding.textReportsDesc.text          = AppStrings.homeReportsDesc.get(lang)
        binding.textProductsTitle.text        = AppStrings.homeProductsTitle.get(lang)
        binding.textProductsDesc.text         = AppStrings.homeProductsDesc.get(lang)
        binding.textSettingsTitle.text        = AppStrings.homeSettingsTitle.get(lang)
        binding.textSettingsDesc.text         = AppStrings.homeSettingsDesc.get(lang)
        binding.textHouseAdSection.text       = AppStrings.houseAdSection.get(lang)

        for (v in listOf(binding.textDailyStockTitle, binding.textPurchasesTitle,
                         binding.textReportsTitle, binding.textProductsTitle, binding.textSettingsTitle))
            v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, titleSp)
        for (v in listOf(binding.textDailyStockDesc, binding.textPurchasesDesc,
                         binding.textReportsDesc, binding.textProductsDesc, binding.textSettingsDesc))
            v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, descSp)
    }

    /**
     * Check for any SYNC_ERROR rows or logged errors and update the sync
     * button appearance accordingly.
     * Called on resume AND by MainActivity after each manual sync completes.
     */
    fun refreshSyncStatus() {
        if (_binding == null) return
        lifecycleScope.launch {
            val syncReady = SyncCoordinator(requireContext()).isUserSheetReady()
            if (!syncReady) {
                if (_binding == null) return@launch
                binding.btnSync.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.status_warning)
                )
                binding.btnSync.contentDescription =
                    "Cloud backup not configured — tap for setup options"
                return@launch
            }

            val db = AppDatabase.getInstance(requireContext())
            val errorCount = withContext(Dispatchers.IO) {
                db.purchaseDao().getSyncErrorCount() +
                db.dailyStockDao().getSyncErrorCount() +
                db.dayReconciliationDao().getSyncErrorCount()
            }
            val hasLoggedErrors = ErrorLogger.hasErrors(requireContext())

            if (_binding == null) return@launch
            if (errorCount > 0 || hasLoggedErrors) {
                binding.btnSync.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.status_error)
                )
                binding.btnSync.contentDescription =
                    "$errorCount record(s) failed to sync — tap to retry"
            } else {
                binding.btnSync.imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), android.R.color.white)
                )
                binding.btnSync.contentDescription = "Sync with cloud"
            }
        }
    }

    private fun refreshProfileButton() {
        val rawPhotoUrl = FirebaseAuth.getInstance().currentUser?.photoUrl?.toString()
        if (rawPhotoUrl == null) {
            resetToPersonIcon()
            return
        }
        // btnMenu is a 36dp circular icon — fetching/decoding whatever full resolution
        // Google happens to serve wastes network and memory for a thumbnail this small.
        val targetPx = (36 * resources.displayMetrics.density * 2).toInt().coerceAtLeast(96)
        val photoUrl = sizedPhotoUrl(rawPhotoUrl, targetPx)
        if (photoUrl == cachedPhotoUrl && cachedPhotoBitmap != null) {
            binding.btnMenu.setPadding(0, 0, 0, 0)
            binding.btnMenu.setImageBitmap(cachedPhotoBitmap)
            return
        }
        lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                try {
                    val conn = URL(photoUrl).openConnection() as HttpURLConnection
                    conn.doInput = true
                    conn.connect()
                    decodeSampledBitmap(conn.inputStream.readBytes(), targetPx)
                } catch (_: Exception) {
                    null
                }
            }
            if (isAdded) {
                if (bitmap != null) {
                    cachedPhotoUrl = photoUrl
                    cachedPhotoBitmap = bitmap
                    binding.btnMenu.setPadding(0, 0, 0, 0)
                    binding.btnMenu.setImageBitmap(bitmap)
                } else {
                    resetToPersonIcon()
                }
            }
        }
    }

    /** Google's photo CDN honours a "=sNN-c" size suffix, returning an already-downsampled
     *  image instead of full resolution — far cheaper than downsampling on-device. */
    private fun sizedPhotoUrl(url: String, targetPx: Int): String {
        if (!url.contains("googleusercontent.com")) return url
        return url.substringBefore("=s") + "=s$targetPx-c"
    }

    /** Safety-net downsample in case the CDN size hint above didn't take effect. RGB_565
     *  (no alpha channel) halves decoded memory versus the default ARGB_8888 — fine for a
     *  JPEG profile photo with no transparency. */
    private fun decodeSampledBitmap(bytes: ByteArray, targetPx: Int): android.graphics.Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= targetPx && bounds.outHeight / (sampleSize * 2) >= targetPx) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun resetToPersonIcon() {
        val p = (6 * resources.displayMetrics.density + 0.5f).toInt()
        binding.btnMenu.setPadding(p, p, p, p)
        binding.btnMenu.setImageResource(R.drawable.ic_person)
    }

    private fun loadBusinessInfo() {
        val prefs = requireContext().getSharedPreferences(
            "business_info", Context.MODE_PRIVATE
        )
        val bizName  = prefs.getString("business_name", "").orEmpty()
        val location = prefs.getString("location", "").orEmpty()

        if (bizName.isNotEmpty()) {
            binding.textBusinessName.text = bizName
            binding.textBusinessName.visibility = View.VISIBLE
        } else {
            binding.textBusinessName.visibility = View.GONE
        }

        if (location.isNotEmpty()) {
            binding.textBusinessLocation.text = location
            binding.textBusinessLocation.visibility = View.VISIBLE
        } else {
            binding.textBusinessLocation.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
