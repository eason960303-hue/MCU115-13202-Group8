package com.example.food

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.food.data.local.entity.UserEntity
import com.example.food.databinding.ActivityMainBinding
import com.example.food.service.AppUsageTrackerService
import com.example.food.ui.detail.CartFragment
import com.example.food.ui.home.HomeFragment
import com.example.food.ui.order.OrderHistoryFragment
import com.example.food.ui.profile.ProfileFragment

class MainActivity : AppCompatActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private lateinit var binding: ActivityMainBinding
    var currentUser: UserEntity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        setupBottomNavigation()
        requestNotificationPermissionIfNeeded()

        // 暫時略過登入，直接進入首頁；登入流程仍保留以便之後恢復。
        if (savedInstanceState == null) {
            binding.bottomNavigation.visibility = View.VISIBLE
            binding.bottomNavigation.selectedItemId = R.id.nav_home
            navigateToFragment(HomeFragment(), addToBackStack = false)
        }
    }

    override fun onStart() {
        super.onStart()
        val pageName = supportFragmentManager.findFragmentById(R.id.fragment_container)
            ?.javaClass?.simpleName ?: "AppStart"
        AppUsageTrackerService.startTracking(this, pageName)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onStop() {
        AppUsageTrackerService.stopTracking(this)
        super.onStop()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    navigateToFragment(HomeFragment(), addToBackStack = false)
                    true
                }
                R.id.nav_cart -> {
                    navigateToFragment(CartFragment(), addToBackStack = false)
                    true
                }
                R.id.nav_orders -> {
                    navigateToFragment(OrderHistoryFragment(), addToBackStack = false)
                    true
                }
                R.id.nav_profile -> {
                    navigateToFragment(ProfileFragment(), addToBackStack = false)
                    true
                }
                else -> false
            }
        }
    }

    fun onUserLoggedIn(user: UserEntity) {
        currentUser = user
        binding.bottomNavigation.visibility = View.VISIBLE
        binding.bottomNavigation.selectedItemId = R.id.nav_home
    }

    fun logout() {
        currentUser = null
        binding.bottomNavigation.visibility = View.GONE
    }

    fun navigateToFragment(fragment: Fragment, addToBackStack: Boolean = true) {
        AppUsageTrackerService.startTracking(this, fragment.javaClass.simpleName)

        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)

        if (addToBackStack) {
            transaction.addToBackStack(null)
        }
        transaction.commit()
    }

    fun getCartNavView(): View {
        return binding.bottomNavigation.findViewById(R.id.nav_cart)
    }

    fun getAnimatedCartDot(): View {
        return binding.animatedCartDot
    }
}