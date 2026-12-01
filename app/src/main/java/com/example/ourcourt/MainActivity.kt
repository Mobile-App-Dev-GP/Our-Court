package com.example.ourcourt

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.FirebaseApp
import org.maplibre.android.MapLibre

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            MapLibre.getInstance(this.applicationContext)
        } catch (_: Exception) {}

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        try {
            val app = FirebaseApp.getInstance()
            Log.d("FirebaseInit", "Firebase initialized successfully: ${app.name}")
        } catch (e: Exception) {
            Log.e("FirebaseInit", "Firebase init check: ${e.message}")
        }

        HitListDataStore.init(this)
        CommunityDataStore.init(this)
        ReviewDataStore.init(this)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        bottomNav = findViewById(R.id.bottom_navigation)

        if (savedInstanceState == null) {
            loadFragment(DiscoverFragment())
        }

        bottomNav.setOnItemSelectedListener { item ->
            supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(DiscoverFragment())
                    true
                }
                R.id.nav_community -> {
                    loadFragment(PartnersFragment())
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            val currentFrag = supportFragmentManager.findFragmentById(R.id.fragment_container)
            if (currentFrag is ProfileFragment || currentFrag is SettingsFragment) {
                bottomNav.menu.findItem(R.id.nav_profile).isChecked = true
            } else if (currentFrag is DiscoverFragment || currentFrag is CourtDetailsFragment) {
                bottomNav.menu.findItem(R.id.nav_home).isChecked = true
            } else if (currentFrag is PartnersFragment) {
                bottomNav.menu.findItem(R.id.nav_community).isChecked = true
            }
        }
    }

    fun selectTab(itemId: Int) {
        if (::bottomNav.isInitialized) {
            bottomNav.selectedItemId = itemId
        }
    }

    fun openHitList() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, HitListFragment())
            .addToBackStack("HitList")
            .commit()
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}
