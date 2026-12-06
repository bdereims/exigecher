package com.b2r1s.exigecher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var favoritesManager: FavoritesManager

    private lateinit var rootView: View
    private lateinit var layoutHomeScreen: View
    private lateinit var layoutAppBrowser: View
    private lateinit var layoutBrowserHeader: View
    private lateinit var etSearchApp: EditText
    private lateinit var btnCloseBrowser: ImageButton
    private lateinit var rvAppBrowser: RecyclerView
    private lateinit var tvEmptyBrowser: TextView

    private lateinit var appAdapter: AppAdapter
    private var allApps: List<AppInfo> = emptyList()

    private val favoriteViews = mutableListOf<View>()

    private val requestRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        if (!isDefaultLauncher()) {
            Toast.makeText(this, R.string.set_as_default_launcher_message, Toast.LENGTH_SHORT).show()
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupWindow()
        setContentView(R.layout.activity_main)

        appRepository = AppRepository(this)
        favoritesManager = FavoritesManager(this)

        initViews()
        setupAppBrowser()
        setupBackHandling()
        registerPackageReceiver()

        loadApps()
        checkAndPromptDefaultLauncher()
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(packageReceiver)
    }

    private fun setupWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView)
            .hide(WindowInsetsCompat.Type.statusBars())
    }

    private fun initViews() {
        rootView = findViewById(R.id.rootView)
        layoutHomeScreen = findViewById(R.id.layoutHomeScreen)
        layoutAppBrowser = findViewById(R.id.layoutAppBrowser)
        layoutBrowserHeader = findViewById(R.id.layoutBrowserHeader)
        etSearchApp = findViewById(R.id.etSearchApp)
        btnCloseBrowser = findViewById(R.id.btnCloseBrowser)
        rvAppBrowser = findViewById(R.id.rvAppBrowser)
        tvEmptyBrowser = findViewById(R.id.tvEmptyBrowser)

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            layoutHomeScreen.setPadding(
                systemBars.left + 16,
                systemBars.top + 32,
                systemBars.right + 16,
                systemBars.bottom + 32
            )
            layoutBrowserHeader.setPadding(
                systemBars.left + 16,
                systemBars.top + 16,
                systemBars.right + 16,
                12
            )
            rvAppBrowser.setPadding(
                systemBars.left + 8,
                8,
                systemBars.right + 8,
                systemBars.bottom + 16
            )
            insets
        }

        favoriteViews.add(findViewById(R.id.slot0))
        favoriteViews.add(findViewById(R.id.slot1))
        favoriteViews.add(findViewById(R.id.slot2))
        favoriteViews.add(findViewById(R.id.slot3))

        // 5th slot: App Browser / App Drawer Icon
        val slot5 = findViewById<View>(R.id.slot4AppBrowser)
        val imgIcon5 = slot5.findViewById<ImageView>(R.id.imgFavIcon)
        val tvLabel5 = slot5.findViewById<TextView>(R.id.tvFavLabel)
        imgIcon5.setImageResource(R.drawable.ic_apps_grid)
        tvLabel5.setText(R.string.apps)
        slot5.setOnClickListener { openAppBrowser() }

        btnCloseBrowser.setOnClickListener { closeAppBrowser() }

        etSearchApp.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupAppBrowser() {
        appAdapter = AppAdapter(
            onItemClick = { app ->
                launchApp(app)
            },
            onItemLongClick = { app ->
                promptUninstallApp(app)
            }
        )

        // Requirement: Row of 5 icons in the App Browser
        rvAppBrowser.layoutManager = GridLayoutManager(this, 5)
        rvAppBrowser.adapter = appAdapter
    }

    private fun setupBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (layoutAppBrowser.visibility == View.VISIBLE) {
                    closeAppBrowser()
                } else {
                    // Stay on home screen
                }
            }
        })
    }

    private fun registerPackageReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(packageReceiver, filter)
        }
    }

    private fun loadApps() {
        lifecycleScope.launch(Dispatchers.IO) {
            val apps = appRepository.getInstalledApps()
            favoritesManager.initializeDefaultsIfFirstRun(apps)

            withContext(Dispatchers.Main) {
                allApps = apps
                appAdapter.submitList(apps)
                updateEmptyState(apps.isEmpty())
                renderFavorites()
            }
        }
    }

    private fun renderFavorites() {
        for (i in 0 until 4) {
            val slotView = favoriteViews[i]
            val imgIcon = slotView.findViewById<ImageView>(R.id.imgFavIcon)
            val tvLabel = slotView.findViewById<TextView>(R.id.tvFavLabel)

            val favPair = favoritesManager.getFavorite(i)
            val assignedApp = if (favPair != null) {
                allApps.firstOrNull {
                    it.packageName == favPair.first && it.activityName == favPair.second
                } ?: run {
                    val icon = appRepository.getAppIcon(favPair.first, favPair.second)
                    if (icon != null) {
                        AppInfo(favPair.first, favPair.first, favPair.second, icon)
                    } else null
                }
            } else null

            if (assignedApp != null) {
                tvLabel.text = assignedApp.label
                if (assignedApp.icon != null) {
                    imgIcon.setImageDrawable(assignedApp.icon)
                } else {
                    imgIcon.setImageResource(android.R.drawable.sym_def_app_icon)
                }

                slotView.setOnClickListener {
                    launchApp(assignedApp)
                }
            } else {
                imgIcon.setImageResource(R.drawable.ic_add_slot)
                tvLabel.text = "Slot ${i + 1}"

                slotView.setOnClickListener {
                    showAppPickerDialog(i)
                }
            }

            // Requirement: Long click allows selecting installed app for slot
            slotView.setOnLongClickListener {
                showAppPickerDialog(i)
                true
            }
        }
    }

    private fun showAppPickerDialog(slotIndex: Int) {
        if (allApps.isEmpty()) return

        val dialogView = layoutInflater.inflate(R.layout.dialog_app_picker, null)
        val rvPicker = dialogView.findViewById<RecyclerView>(R.id.rvPickerApps)
        val etPickerSearch = dialogView.findViewById<EditText>(R.id.etPickerSearch)

        val dialog = MaterialAlertDialogBuilder(this)
            .setView(dialogView)
            .create()

        val pickerAdapter = AppAdapter(
            onItemClick = { selectedApp ->
                favoritesManager.setFavorite(slotIndex, selectedApp.packageName, selectedApp.activityName)
                renderFavorites()
                dialog.dismiss()
            },
            onItemLongClick = {},
            itemLayoutResId = R.layout.item_app_picker
        )

        rvPicker.layoutManager = GridLayoutManager(this, 4)
        val spacing = (12 * resources.displayMetrics.density).toInt()
        rvPicker.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: android.graphics.Rect,
                view: View,
                parent: RecyclerView,
                state: RecyclerView.State
            ) {
                outRect.set(spacing / 2, spacing / 2, spacing / 2, spacing / 2)
            }
        })
        rvPicker.adapter = pickerAdapter
        pickerAdapter.submitList(allApps)
        etPickerSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString().orEmpty()
                val filteredApps = if (query.isBlank()) {
                    allApps
                } else {
                    allApps.filter {
                        it.label.contains(query, ignoreCase = true) ||
                                it.packageName.contains(query, ignoreCase = true)
                    }
                }
                pickerAdapter.submitList(filteredApps)
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        dialog.show()
        val density = resources.displayMetrics.density
        val maxGridHeight = resources.displayMetrics.heightPixels - (180 * density).toInt()
        rvPicker.layoutParams = rvPicker.layoutParams.apply {
            height = minOf((960 * density).toInt(), maxGridHeight.coerceAtLeast(0))
        }
        val horizontalMargin = (32 * density).toInt()
        dialog.window?.setLayout(
            resources.displayMetrics.widthPixels - horizontalMargin,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun filterApps(query: String) {
        val filtered = if (query.isBlank()) {
            allApps
        } else {
            allApps.filter {
                it.label.contains(query, ignoreCase = true) ||
                        it.packageName.contains(query, ignoreCase = true)
            }
        }
        appAdapter.submitList(filtered)
        updateEmptyState(filtered.isEmpty())
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        tvEmptyBrowser.visibility = if (isEmpty) View.VISIBLE else View.GONE
    }

    private fun openAppBrowser() {
        etSearchApp.setText("")
        layoutAppBrowser.visibility = View.VISIBLE
        etSearchApp.requestFocus()
    }

    private fun closeAppBrowser() {
        layoutAppBrowser.visibility = View.GONE
    }

    private fun launchApp(app: AppInfo) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(app.packageName)
            if (intent != null) {
                startActivity(intent)
            } else {
                val explicitIntent = Intent().apply {
                    setClassName(app.packageName, app.activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(explicitIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Could not launch ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun promptUninstallApp(app: AppInfo) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.uninstall)
            .setMessage(getString(R.string.uninstall_app_prompt, app.label))
            .setPositiveButton(R.string.uninstall) { _, _ ->
                val intent = Intent(Intent.ACTION_DELETE).apply {
                    data = Uri.parse("package:${app.packageName}")
                }
                startActivity(intent)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun checkAndPromptDefaultLauncher() {
        if (isDefaultLauncher()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                requestRoleLauncher.launch(intent)
                return
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.set_as_default_launcher_title)
            .setMessage(R.string.set_as_default_launcher_message)
            .setPositiveButton(R.string.set_default) { _, _ ->
                try {
                    val intent = Intent(Settings.ACTION_HOME_SETTINGS)
                    startActivity(intent)
                } catch (e: Exception) {
                    val intent = Intent(Settings.ACTION_SETTINGS)
                    startActivity(intent)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == packageName
    }
}
